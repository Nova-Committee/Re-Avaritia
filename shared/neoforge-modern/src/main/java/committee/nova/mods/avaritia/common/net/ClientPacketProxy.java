package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;

import java.util.function.BiFunction;
import java.util.function.Consumer;

/** Client-assigned packet sinks. Dedicated server keeps the no-op defaults. */
public final class ClientPacketProxy {
    public static Consumer<S2CNeutronRingOpenPack> neutronRingOpen = packet -> {
    };
    public static Consumer<S2CNeutronRingPreviewPack> neutronRingPreview = packet -> {
    };
    public static Consumer<S2CInfinityRingOpenPack> infinityRingOpen = packet -> {
    };
    public static Consumer<S2CInfinityRingSpawnPack> infinityRingSpawn = packet -> {
    };
    public static Consumer<S2CUpdateDimensionsPack> updateDimensions = packet -> {
    };

    public static Consumer<CompoundTag> screenData = tag -> {};
    public static BiFunction<CraftingInput, Level, ICompressorRecipe> compressorRecipe = (input, level) -> null;

    private ClientPacketProxy() {
    }
}
