package committee.nova.mods.avaritia.client;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Transfers a single prepared image from a reload worker to the texture manager. */
final class ModeWheelPending<T> {
    private final Consumer<T> release;
    private long generation;
    private boolean closed;
    private T ready;

    ModeWheelPending(Consumer<T> release) { this.release = release; }

    T prepare(Supplier<T> worker) {
        long ticket = advance();
        T result = worker.get();
        synchronized (this) {
            if (!closed && ticket == generation) ready = result;
            else release.accept(result);
        }
        return result;
    }

    synchronized boolean claim(T result) {
        if (ready == null || result != ready) return false;
        ready = null;
        return true;
    }

    synchronized void discard() {
        closed = true;
        advance();
    }

    private synchronized long advance() {
        if (ready != null) {
            release.accept(ready);
            ready = null;
        }
        return ++generation;
    }
}
