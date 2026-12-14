package committee.nova.mods.avaritia.core.io;

import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.chest.ServerChestManager;
import committee.nova.mods.avaritia.core.name.NameCacheManager;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class StorageLifecycle {
    private static MinecraftServer server;
    private StorageLifecycle() {}
    public static MinecraftServer getServer() { return server; }
    public static void start(MinecraftServer value) {
        server = value;
        try {
            NameCacheManager.onServerLoad(value);
            ServerChannelManager.onServerLoad(value);
            ServerChestManager.onServerLoad(value);
        } catch (RuntimeException | Error failure) {
            // A failed constructor must not be retried by shutdown or a late save callback.
            discard(value);
            throw failure;
        }
    }
    public static void tick(MinecraftServer value) {
        if (server != value) return;
        StorageViewers.tick(value);
    }
    public static void save(MinecraftServer value) {
        if (server != value) return;
        NameCacheManager.getInstance().onLevelSave(value);
        ServerChannelManager.getInstance().onLevelSave(value);
        ServerChestManager.getInstance().onLevelSave(value);
    }
    public static void stop(MinecraftServer value) {
        if (server != value) return;
        try {
            save(value);
        } finally {
            discard(value);
        }
    }
    private static void discard(MinecraftServer value) {
        server = null;
        ServerChestManager.discard(value);
        ServerChannelManager.discard(value);
        NameCacheManager.discard(value);
        StorageViewers.stop(value);
    }
    public static void disconnect(ServerPlayer player) {
        if (server != null) ServerChannelManager.getInstance().disconnect(player);
    }

    public static void join(ServerPlayer player) { if (server != null) NameCacheManager.getInstance().onPlayerJoin(player); }
}
