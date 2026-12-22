package committee.nova.mods.avaritia.core.chest;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Transient reservations. Only the next world's scan may retry a failed source. */
final class PendingChestImports {
    private final Map<UUID, Set<UUID>> failed = new HashMap<>();
    private final Set<UUID> unreadableOwners = new HashSet<>();
    private boolean unreadableRoot;
    private ServerChestHandler unavailable;

    void reserve(UUID owner, UUID channel) {
        failed.computeIfAbsent(owner, ignored -> new HashSet<>()).add(channel);
    }

    void reserveOwner(UUID owner) {
        unreadableOwners.add(owner);
    }

    void reserveAll() {
        unreadableRoot = true;
    }

    boolean blocksCreation(UUID owner, UUID channel) {
        return unreadableRoot || unreadableOwners.contains(owner)
                || failed.getOrDefault(owner, Set.of()).contains(channel);
    }

    boolean isEmpty() {
        return !unreadableRoot && unreadableOwners.isEmpty() && failed.isEmpty();
    }

    /** Never attach this handle to the stored channels or to a dirty callback. */
    ServerChestHandler unavailable() {
        if (unavailable == null) {
            unavailable = new ServerChestHandler() {
                @Override
                public int size() {
                    return 0;
                }
            };
            unavailable.setRemoved();
        }
        return unavailable;
    }
}
