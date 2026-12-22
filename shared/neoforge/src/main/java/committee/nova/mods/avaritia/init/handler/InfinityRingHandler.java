package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.dimension.DynamicDimensions;
import committee.nova.mods.avaritia.common.dimension.InfinityRingAccess;
import committee.nova.mods.avaritia.common.dimension.InfinityRingDimensions;
import committee.nova.mods.avaritia.common.dimension.InfinityRingKeys;
import committee.nova.mods.avaritia.common.net.S2CUpdateDimensionsPack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Environment rebind and access enforcement for Infinity Ring dimensions. */
@EventBusSubscriber(modid = Const.MOD_ID)
public final class InfinityRingHandler {
    private InfinityRingHandler() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        InfinityRingDimensions.restoreMissingLevels(event.getServer());
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !InfinityRingAccess.canTravel(player, event.getDimension())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            InfinityRingAccess.checkAfterArrival(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        InfinityRingAccess.finishServerTick(event.getServer());
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            InfinityRingAccess.checkAfterArrival(player, event.getLevel().dimension());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        //? if 1.21.1 {
        /*player.server.getAllLevels().forEach(level -> {
        *///?} else {
        player.level().getServer().getAllLevels().forEach(level -> {
        //?}
            ResourceKey<Level> key = level.dimension();
            if (InfinityRingKeys.isPersonal(key)) {
                DynamicDimensions.rebind(level);
                S2CUpdateDimensionsPack.addTo(player, key);
            }
        });
        InfinityRingAccess.checkAfterArrival(player);
    }
}
