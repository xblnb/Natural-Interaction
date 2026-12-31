package com.viewport.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;

/** Client bootstrap.  Filled in once the runtime pieces exist. */
public final class ViewportClient {

    private ViewportClient() {
    }

    public static void init(IEventBus modBus, ModContainer container) {
        com.viewport.Viewport.LOGGER.info("[viewport] client bootstrap loaded");
    }
}
