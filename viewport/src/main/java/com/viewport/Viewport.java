package com.viewport;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Viewport - a client-side comfort mod for Minecraft.
 *
 * <p>The mod is intentionally client only: it never registers blocks, items,
 * payloads or server side behaviour, so a vanilla server can host a player
 * using it.</p>
 */
@Mod(Viewport.MODID)
public final class Viewport {

    public static final String MODID = "viewport";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Viewport(IEventBus modBus, ModContainer container) {
        if (FMLEnvironment.dist.isClient()) {
            com.viewport.client.ViewportClient.init(modBus, container);
        }
    }
}
