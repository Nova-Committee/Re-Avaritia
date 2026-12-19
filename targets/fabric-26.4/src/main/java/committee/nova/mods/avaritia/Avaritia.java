package committee.nova.mods.avaritia;

import committee.nova.mods.avaritia.init.compat.trinkets.TrinketsIntegration;
import committee.nova.mods.avaritia.common.tile.TierCraftFeedStorage;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.handler.NeutronWolfArmorHandler;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.init.registry.ModRegistries;
import committee.nova.mods.avaritia.util.BlockEntityUpdates;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.animal.wolf.Wolf;

/** Loader-only common bootstrap; gameplay and lifecycle callbacks are native mixins. */
public final class Avaritia implements ModInitializer {
    @Override
    public void onInitialize() {
        ModConfig.register();
        ModRegistries.initialize();
        NetworkHandler.init();
        TierCraftFeedStorage.register();
        TrinketsIntegration.initialize();
        ServerTickEvents.END_SERVER_TICK.register(BlockEntityUpdates::flush);
        ServerLifecycleEvents.SERVER_STOPPING.register(BlockEntityUpdates::clear);
        ServerLevelEvents.UNLOAD.register((server, world) -> BlockEntityUpdates.clear(world));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Wolf wolf) NeutronWolfArmorHandler.syncHealthBonus(wolf);
        });
    }
}
