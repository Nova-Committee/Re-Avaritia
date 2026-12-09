package committee.nova.mods.avaritia.common.dimension;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-side permission enforcement for entry into a personal dimension. */
public final class InfinityRingAccess {
    // Pending entries hold only identifiers, so they cannot retain a stopped server.
    private static final Map<MinecraftServer, Map<UUID, ResourceKey<Level>>> pendingChecks = new WeakHashMap<>();

    private InfinityRingAccess() {
    }

    public static boolean canTravel(ServerPlayer player, ServerLevel destination) {
        return canTravel(player, destination.dimension());
    }

    public static boolean canTravel(ServerPlayer player, ResourceKey<Level> destination) {
        return player.level().dimension().equals(destination)
                || canEnter(player.level().getServer(), player.getUUID(), destination);
    }

    private static boolean canEnter(MinecraftServer server, UUID player, ResourceKey<Level> destination) {
        var owner = InfinityRingKeys.ownerOf(destination);
        if (owner.isEmpty()) {
            return true;
        }
        InfinityRingSettings settings = InfinityRingSavedData.get(server).settings(owner.get());
        return settings != null && settings.canEnter(player, owner.get());
    }

    public static void checkAfterArrival(ServerPlayer player) {
        checkAfterArrival(player, player.level().dimension());
    }

    public static void checkAfterArrival(ServerPlayer player, ResourceKey<Level> destination) {
        if (!InfinityRingKeys.isPersonal(destination)) {
            return;
        }
        synchronized (pendingChecks) {
            pendingChecks.computeIfAbsent(player.level().getServer(), server -> new HashMap<>())
                    .put(player.getUUID(), destination);
        }
    }

    /** Runs after the world's dimension transfer, login or respawn has finished registering the player. */
    public static void finishServerTick(MinecraftServer server) {
        Map<UUID, ResourceKey<Level>> checks;
        synchronized (pendingChecks) {
            checks = pendingChecks.remove(server);
        }
        if (checks == null) {
            return;
        }
        checks.forEach((id, dimension) -> {
            ServerLevel level = server.getLevel(dimension);
            if (level == null) {
                return;
            }
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player && !player.isRemoved()
                    && player.isAlive() && player.level() == level && !canEnter(server, id, dimension)) {
                InfinityRingDimensions.teleportReturn(player);
            }
        });
    }
}
