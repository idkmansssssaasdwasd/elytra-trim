package me.elytratrims;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

/** Loads the datapack bundled in this jar, before registries and recipes are frozen. */
public final class ElytraTrimsBootstrap implements PluginBootstrap {
    @Override
    public void bootstrap(BootstrapContext context) {
        context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY, event -> {
            try {
                event.registrar().discoverPack(getClass().getResource("/datapack").toURI(), "elytratrims");
            } catch (Exception e) {
                throw new RuntimeException("Could not load the Elytra Trims datapack", e);
            }
        });
    }
}
