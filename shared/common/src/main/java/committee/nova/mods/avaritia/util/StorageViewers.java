package committee.nova.mods.avaritia.util;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

/** Live menu subscriptions for one server-owned storage object. Accessed on the server thread. */
public final class StorageViewers<K> {
    private static final int AUTOMATION_INTERVAL = 4;
    private static final Map<MinecraftServer, Set<StorageViewers<?>>> ACTIVE = new IdentityHashMap<>();

    private final Map<ServerPlayer, AbstractContainerMenu> menus = new HashMap<>();
    private final Set<K> automatic = new LinkedHashSet<>();
    private final Set<K> manual = new LinkedHashSet<>();
    private final BiConsumer<List<ServerPlayer>, Set<K>> send;
    private final IntSupplier requestedInterval;
    private final ManualUpdate finishManual = this::finishManual;
    private MinecraftServer server;
    private int manualDepth;

    public StorageViewers(BiConsumer<List<ServerPlayer>, Set<K>> send) {
        this(send, () -> AUTOMATION_INTERVAL);
    }

    public StorageViewers(BiConsumer<List<ServerPlayer>, Set<K>> send, IntSupplier requestedInterval) {
        this.send = send;
        this.requestedInterval = requestedInterval;
    }

    boolean isAutomaticUpdateDue(int tick) {
        return tick % Math.max(AUTOMATION_INTERVAL, requestedInterval.getAsInt()) == 0;
    }

    public boolean add(ServerPlayer player, AbstractContainerMenu menu) {
        if (menus.isEmpty()) {
            server = player.level().getServer();
            ACTIVE.computeIfAbsent(server, ignored -> new HashSet<>()).add(this);
        }
        return menus.put(player, menu) != menu;
    }

    public void remove(ServerPlayer player, AbstractContainerMenu menu) {
        if (menus.remove(player, menu) && menus.isEmpty()) clear();
    }

    public boolean hasViewers() {
        return !menus.isEmpty();
    }

    public void changed(K key) {
        if (hasViewers()) (manualDepth == 0 ? automatic : manual).add(key);
    }

    public ManualUpdate manualUpdate() {
        manualDepth++;
        return finishManual;
    }

    private void finishManual() {
        if (--manualDepth != 0 || manual.isEmpty()) return;
        prune();
        // Incremental packets carry authoritative totals. A key sent here no longer needs an automation update.
        automatic.removeAll(manual);
        flush(manual);
    }

    private void flush(Set<K> changes) {
        if (!changes.isEmpty() && hasViewers()) send.accept(List.copyOf(menus.keySet()), changes);
        changes.clear();
    }

    public void clear() {
        if (server != null) {
            Set<StorageViewers<?>> active = ACTIVE.get(server);
            if (active != null && active.remove(this) && active.isEmpty()) ACTIVE.remove(server);
            server = null;
        }
        menus.clear();
        automatic.clear();
        manual.clear();
    }

    private void prune() {
        if (server == null) return;
        menus.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            return player.containerMenu != entry.getValue()
                    || server.getPlayerList().getPlayer(player.getUUID()) != player;
        });
        if (menus.isEmpty()) clear();
    }

    public static void tick(MinecraftServer server) {
        Set<StorageViewers<?>> active = ACTIVE.get(server);
        if (active == null) return;
        int tick = server.getTickCount();
        List<StorageViewers<?>> due = null;
        for (StorageViewers<?> viewers : active) {
            if (!viewers.isAutomaticUpdateDue(tick)) continue;
            if (due == null) due = new ArrayList<>();
            due.add(viewers);
        }
        if (due == null) return;
        // Pruning or sending can remove a viewer from ACTIVE.
        for (StorageViewers<?> viewers : due) {
            viewers.prune();
            viewers.flushAutomatic();
        }
    }

    private void flushAutomatic() {
        flush(automatic);
    }

    public static void disconnect(MinecraftServer server, ServerPlayer player) {
        Set<StorageViewers<?>> active = ACTIVE.get(server);
        if (active == null) return;
        for (StorageViewers<?> viewers : List.copyOf(active)) {
            if (viewers.menus.remove(player) != null && viewers.menus.isEmpty()) viewers.clear();
        }
    }

    public static void stop(MinecraftServer server) {
        Set<StorageViewers<?>> active = ACTIVE.remove(server);
        if (active != null) active.forEach(StorageViewers::clear);
    }

    @FunctionalInterface
    public interface ManualUpdate extends AutoCloseable {
        @Override
        void close();
    }
}
