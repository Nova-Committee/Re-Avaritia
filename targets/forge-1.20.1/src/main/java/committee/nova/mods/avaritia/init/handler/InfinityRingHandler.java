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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Environment rebind and access enforcement for Infinity Ring dimensions. */
@Mod.EventBusSubscriber(modid = Const.MOD_ID)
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
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            InfinityRingAccess.finishServerTick(event.getServer());
        }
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
        player.server.getAllLevels().forEach(level -> {
            ResourceKey<Level> key = level.dimension();
            if (InfinityRingKeys.isPersonal(key)) {
                DynamicDimensions.rebind(level);
                S2CUpdateDimensionsPack.addTo(player, key);
            }
        });
        InfinityRingAccess.checkAfterArrival(player);
    }
}
