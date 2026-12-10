package committee.nova.mods.avaritia.util;

import java.util.concurrent.atomic.AtomicLong;

public final class CompressorRecipeEpoch {
    private static final AtomicLong SERVER = new AtomicLong();
    private static final AtomicLong CLIENT = new AtomicLong();

    private CompressorRecipeEpoch() {
    }

    public static long current(boolean clientSide) {
        return (clientSide ? CLIENT : SERVER).get();
    }

    public static void serverReloaded() {
        SERVER.incrementAndGet();
    }

    public static void clientReloaded() {
        CLIENT.incrementAndGet();
    }
}
