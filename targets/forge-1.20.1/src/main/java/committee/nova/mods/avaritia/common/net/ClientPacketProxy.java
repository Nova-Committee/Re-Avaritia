package committee.nova.mods.avaritia.common.net;

import net.minecraft.nbt.CompoundTag;

import java.util.function.Consumer;

/** Client-assigned packet sinks. Dedicated server keeps the no-op defaults. */
public final class ClientPacketProxy {
    public static Consumer<S2CInfinityRingOpenPack> infinityRingOpen = packet -> {
    };
    public static Consumer<S2CInfinityRingSpawnPack> infinityRingSpawn = packet -> {
    };
    public static Consumer<S2CUpdateDimensionsPack> updateDimensions = packet -> {
    };
    public static Consumer<S2CNeutronRingOpenPack> neutronRingOpen = packet -> {
    };
    public static Consumer<S2CNeutronRingPreviewPack> neutronRingPreview = packet -> {
    };

    public static Consumer<CompoundTag> screenData = tag -> {};

    private ClientPacketProxy() {
    }
}
