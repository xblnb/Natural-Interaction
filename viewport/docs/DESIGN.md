# viewport — design notes

Status: design phase. Nothing in this document is implemented yet unless stated otherwise.

## 1. Goal

Build a Minecraft 1.21.1 (NeoForge) client mod that reduces **motion sickness** and **eye strain**
for ordinary monitor players.

The core concept, proposed by the project owner, is a **head-coupled relative reference frame inside
the screen**:

1. Render the game inside a visionOS-like window (rounded corners, dark surround);
2. Keep that window fixed on the physical screen — it never follows the head or the camera;
3. Inside the window, render the world with true **head-coupled motion parallax** (True3D
   "Window Mode" / fishtank VR): move your head and the perspective inside the window changes as if
   you were looking through a real window.

The dark surround limits motion to the central field of view and acts as a stationary frame of
reference. The head-coupled projection keeps the virtual world anchored in physical space and adds
correct depth cues. The combination is meant to be stronger for comfort than either alone.

## 2. References read during design

- **True3D "Window Mode"** (Daniel Habib, 2025):
  <https://digitalproduction.com/2025/10/02/your-screen-now-a-window-former-meta-engineer-revives-head-coupled-3d/>.
  Camera-based 6-DoF head tracking, per-frame reprojection, temporal smoothing, outlier rejection,
  on-device processing. Low latency is the make-or-break factor. Commercial video needs volumetric
  representations to fill newly revealed pixels; a real 3-D game engine does not.
- Apple visionOS HIG / WWDC23 comfort notes (in the parent workspace `papers/visionos/notes-comfort.md`):
  avoid motion at the edges of the field of view, provide a stationary frame of reference, avoid
  head-locked content, fade large transitions, avoid sustained oscillation near 0.2 Hz, let the eyes
  rest, prefer gradual brightness changes.
- Prior workspace code base (`Natural-Interaction` / `LEA`): an OpenSeeFace-based 6-DoF head pose
  solver, a head rig with neutral/deadzone/latch logic, camera-offset mixins and a projection
  principal-point hook. These are the raw material for the tracker and projection layers.
- ICAT '99 off-axis projection and the head-coupled-display literature (fishtank VR), plus the
  project owner's earlier "cinema/FT-VR" model notes.

## 3. Head tracking

Planned stack (ported from the existing LEA XR code into the standalone `viewport` mod):

- Webcam capture (Sarxos `webcam-capture`, reflection adapter).
- OpenSeeFace face detection + 66-landmark heat-map model through DJL / ONNX Runtime.
  Models are small (about 2.5 MB total) but ONNX Runtime makes the packaged jar large.
- Landmark → PnP → head pose (yaw/pitch/roll + translation in cm) with confidence and reprojection
  error; reject frames outside confidence/RMS thresholds.
- Rig layer: pivot estimation (eye/pivot offset from head origin), neutral calibration, deadband,
  clamping, adaptive smoothing (one-euro style) and short-horizon velocity prediction to compensate
  tracker/render latency.
- Tracker runs on its own thread; the render thread only reads an immutable latest-pose snapshot.

Measured facts from the prior workspace: the tracker already reaches `xr=ready` in-game on this
machine; YuNet face detection measured about 20 ms per frame. End-to-end latency still has to be
instrumented before tuning.

## 4. Window projection (true off-axis view)

Let the eyes be displaced from the neutral position by `(ex, ey, ez)` cm (right, up, toward the
screen), the visible window have physical size `W × H` cm at viewing distance `d` cm.

Recommended first implementation: a virtual camera that moves with the head plus an asymmetric
frustum ("lens shift"):

- move the virtual camera by `(ex, ey, ez)` — in Minecraft blocks, 1 block = 1 m, so divide by 100;
  clamp to a few centimetres so hugging walls does not clip the camera into blocks;
- shift the projection principal point by
  `sU = 2·ex / W`, `sV = 2·ey / H` (implemented as `m20 = −sU`, `m21 = −sV`);
- scale the projection for depth movement: `m00, m11 *= (d − ez) / d`;
- move the crosshair to the projected camera axis (NDC `(sU, sV)`) so the reticle and block picking
  stay consistent. Ray picking keeps using the camera axis; the reticle tells the truth.
- HUD and GUI are **not** projected; only the world layer is.

The math must be checked against a ray-traced reference ("project from the displaced eye through the
screen plane") in a headless self test — signs and units are easy to get wrong.

### Rejected/inferior variants

- The old `window warp` homography re-projects the rendered frame as a flat panel. It gives a 2-D
  pan/shift, not depth-correct parallax. Useful for a "screen inside the screen" effect, not for
  True3D-style parallax.
- Head → camera rotation (head-look) changes the game controls; target mode only couples head
  **position** to the projection. View rotation stays with the mouse.
- Do not let the window itself move with the head: a moving large object in view is exactly what the
  comfort guidance warns against, and it destroys the stationary reference. The window is fixed;
  only the projection of the world inside it is head-coupled.

## 5. Fixed window + dark surround

- A full-screen overlay masks everything outside a fixed rounded rectangle.
- The window is screen-fixed; no parallax, tilt, folding, or spring animation on the frame itself.
- Suggested default size: about 75–80 % of the screen; configurable width/height, corner radius,
  edge softness. Presets: Window (everyday), Cinema (smaller), Full (off).
- Surround colour: very dark warm grey rather than pure black, to avoid harsh contrast between a
  bright centre and a black frame; configurable.
- The border is free space for static UI: rest prompts, status, comfort controls (like visionOS
  ornaments). Nothing moving in the periphery.
- HUD (hotbar, bars, chat) should be uniformly scaled/centred into the window (GUI pose in the HUD
  render), while full-screen menus/inventory stay full-screen in the first version. Scaling the world
  down to fit ("virtual TV") is a later preset; the default keeps content scale and simply crops via
  the dark mask.
- The mask hides the black edges that off-axis projection could reveal — the window frame doubles as
  the edge-hiding solution for head parallax.

## 6. Comfort and eye-care layers (fallback + baseline)

- Fixed outer frame/vignette (already implied by the window).
- Optional motion-adaptive peripheral occlusion during fast camera rotation: fast attack
  (~0.12 s), slower release (~0.9 s), no periodic oscillation; avoid the ~0.2 Hz (3–7 s) band that
  the prior project measured as especially uncomfortable.
- Vanilla motion hygiene, individually toggleable and restored on disable: disable view bobbing,
  FOV effects, screen distortion (nausea/portal), optionally reduce particle effects.
- Warm colour temperature filter and brightness control (applied over the composited screen).
- 20-20-20-style rest reminder: static, gentle fade, shown in the border; configurable interval.
- No camera smoothing/lag, no world rotation, no head-sway added to the view.

## 7. Fallback and failure modes

- Tracking lost/invalid/low confidence → freeze parallax (latch) and fade to neutral; the fixed window
  and comfort layers keep working.
- Outliers rejected; prediction only for short latency compensation.
- Master switch and per-feature toggles; JSON config; keybinds; settings screen (in the border where
  practical).
- Guards against jitter: deadband, one-euro smoothing, clamping (e.g. ±3–5 cm), no visible camera
  clipping.

## 8. Main risks and open questions

- Latency: camera 30 Hz + inference + display can reach 60–100 ms; must instrument and tune with
  prediction. Bad latency is worse than no parallax.
- Reticle offset vs centred crosshair: recommended to draw the reticle at the projected camera-axis
  point; needs in-game validation.
- Window size vs readability / gameplay: small windows may hurt text reading; keep GUI scale
  independent and default to a large window.
- HUD scaling and full-screen menus need careful handling; first version keeps menus full-screen.
- Small-window surround contrast and dark adaptation (warm dark grey suggested).
- Single tracked viewer only (same as True3D); recordings/other viewers see a non-parallax image.
- Packaging: DJL + ONNX Runtime + webcam library makes a large jar; model licences should be checked.

## 9. Milestones

1. Port tracker (capture + detection + landmarks + pose + rig) and instrument latency/jitter.
2. Pure projection math + ray-traced self test.
3. Projection/camera/crosshair mixins and render-thread state; in-game smoke test.
4. Fixed rounded window mask + HUD scaling.
5. Comfort layer (adaptive occlusion, vanilla toggles) and eye-comfort layer.
6. Config, presets, keybinds, settings screen, diagnostics overlay.
7. Documentation, README, packaging check.
