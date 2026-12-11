package committee.nova.mods.avaritia.util;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

public final class BlockEntityUpdates {
    private static final Map<ServerLevel, Set<BlockEntity>> PENDING = new IdentityHashMap<>();

    private BlockEntityUpdates() {
    }

    public static synchronized void enqueue(BlockEntity tile) {
        if (tile.getLevel() instanceof ServerLevel level && !tile.isRemoved()) {
            PENDING.computeIfAbsent(level, key -> Collections.newSetFromMap(new IdentityHashMap<>())).add(tile);
        }
    }

    public static void flush(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            Set<BlockEntity> tiles;
            synchronized (BlockEntityUpdates.class) {
                tiles = PENDING.remove(level);
            }
            if (tiles != null) {
                for (BlockEntity tile : tiles) send(level, tile);
            }
        }
    }

    private static void send(ServerLevel level, BlockEntity tile) {
        var pos = tile.getBlockPos();
        if (tile.isRemoved() || tile.getLevel() != level || !level.isLoaded(pos)
                || level.getBlockEntity(pos) != tile) return;

        Packet<?> packet = null;
        for (var player : level.players()) {
            double dx = player.getX() - pos.getX() - 0.5D;
            double dz = player.getZ() - pos.getZ() - 0.5D;
            if (dx * dx + dz * dz >= 4096.0D) continue;
            if (packet == null) {
                packet = tile.getUpdatePacket();
                if (packet == null) return;
            }
            player.connection.send(packet);
        }
    }

    public static synchronized void clear(ServerLevel level) {
        PENDING.remove(level);
    }

    public static synchronized void clear(MinecraftServer server) {
        PENDING.keySet().removeIf(level -> level.getServer() == server);
    }
}
