package committee.nova.mods.avaritia;

import committee.nova.mods.avaritia.init.compat.trinkets.TrinketsIntegration;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.init.registry.ModRegistries;
import net.fabricmc.api.ModInitializer;

/** Loader-only common bootstrap; gameplay and lifecycle callbacks are native mixins. */
public final class Avaritia implements ModInitializer {
    @Override
    public void onInitialize() {
        ModConfig.register();
        ModRegistries.initialize();
        NetworkHandler.init();
        TrinketsIntegration.initialize();
    }
}
