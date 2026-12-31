# viewport

A client-side comfort mod for Minecraft 1.21.1 on NeoForge 21.1.x.

`viewport` is an experiment in reducing motion sickness and eye strain in first-person Minecraft.
Its flagship idea is a **fixed window + black surround + head-coupled motion parallax**:

- the game is shown inside a visionOS-like window that never moves;
- everything outside the window is dark and motionless (a stationary frame of reference);
- inside the window the world is rendered with an off-axis projection that follows the viewer's
  real head position, so the display behaves like a window into the scene;
- an eye-comfort layer (warmth / brightness / rest prompts) and a conservative comfort layer
  (peripheral occlusion, vanilla motion hygiene) complete the picture.

See [docs/DESIGN.md](docs/DESIGN.md) for the full design, the evidence behind it, and the open questions.

## Status

**Scaffold / design phase.** The repository currently contains the NeoForge 1.21.1 Gradle scaffold,
a client-only mod entry point, and this design. The head tracking, window projection, window overlay
and comfort features are not implemented yet.

## Requirements

- Minecraft 1.21.1 with NeoForge 21.1.x (developed against `neoforge 21.1.119`)
- Java 21
- A webcam for head tracking (the mod stays usable without one)

`gradle.properties` pins `org.gradle.java.home` to the development machine's JDK; change it to
your own JDK 21 path if it differs.

## Build

```powershell
./gradlew build        # compile + jar
./gradlew runClient    # development client
```

## Layout

```
src/main/java/com/viewport/
  Viewport.java            mod entry point (client only)
  client/ViewportClient.java  client bootstrap (skeleton)
src/main/resources/        mod metadata, pack metadata
docs/DESIGN.md             design notes and evidence
```
