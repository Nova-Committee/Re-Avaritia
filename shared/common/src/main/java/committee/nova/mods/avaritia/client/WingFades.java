package committee.nova.mods.avaritia.client;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Predicate;

/** Only client ticks advance the wings. All render passes sample the same two endpoints. */
final class WingFades<T> {
    private static final int DURATION = 6;
    // A newly tracked entity can reuse both the previous entity's ID and its UUID.
    private final Map<T, Fade> active = new IdentityHashMap<>();
    private Object world;
    private long lastTick;

    void tick(Object world, long tick, Iterable<? extends T> players, Predicate<T> equipped, Predicate<T> flying) {
        if (this.world != world) {
            active.clear();
            this.world = world;
        } else if (tick == lastTick) {
            return;
        }
        lastTick = tick;
        for (T player : players) {
            if (!equipped.test(player)) continue;
            boolean visible = flying.test(player);
            Fade fade = active.get(player);
            if (fade == null) {
                if (!visible) continue;
                fade = new Fade();
                active.put(player, fade);
            }
            fade.seen = tick;
            fade.previous = fade.current;
            fade.current = visible ? Math.min(DURATION, fade.current + 1) : Math.max(0, fade.current - 1);
        }
        // Losing equipment or tracking cancels a fade immediately. Keep the last 1 -> 0 interval.
        active.values().removeIf(fade -> fade.seen != tick || (fade.previous == 0 && fade.current == 0));
    }

    float alpha(T player, float partialTick) {
        Fade fade = active.get(player);
        if (fade == null) return 0.0F;
        float fraction = Math.max(0.0F, Math.min(1.0F, partialTick));
        return (fade.previous + (fade.current - fade.previous) * fraction) / DURATION;
    }

    private static final class Fade {
        long seen;
        int previous;
        int current;
    }
}
