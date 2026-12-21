package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.chest.ServerChestManager;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Releases server-bound storage listeners and selector state after shutdown. */
@EventBusSubscriber(modid = Const.MOD_ID)
public final class PersistentStorageLifecycleHandler {
    private PersistentStorageLifecycleHandler() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        StorageViewers.stop(event.getServer());
        ServerChannelManager.release(event.getServer());
        ServerChestManager.release(event.getServer());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        StorageViewers.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StorageViewers.disconnect(player.level().getServer(), player);
            var manager = ServerChannelManager.getInstance();
            if (manager != null) manager.closeSelector(player);
        }
    }
}
