package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.core.io.ItemStorageProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class TierCraftTransfer {
    private TierCraftTransfer() {}

    /** Null indicates an absent capability. A present handler owns the whole face. */
    static @Nullable ItemStack insert(ServerLevel level, BlockPos pos, Direction face, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof ItemStorageProvider provider) {
            var handler = provider.getItemHandler(face);
            if (handler == null) return stack;
            for (int slot = 0; slot < handler.getSlots() && !stack.isEmpty(); slot++) {
                stack = handler.insertItem(slot, stack, false);
            }
            return stack;
        }
        return FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1")
                ? TransferApi.insert(level, pos, face, stack) : null;
    }

    // Loader-only installations do not link the optional transfer API.
    private static final class TransferApi {
        static @Nullable ItemStack insert(ServerLevel level, BlockPos pos, Direction face, ItemStack stack) {
            var storage = ItemStorage.SIDED.find(level, pos, face);
            if (storage == null) return null;
            if (Transaction.getLifecycle() != Transaction.Lifecycle.NONE) return stack;
            try (var tx = Transaction.openOuter()) {
                long moved = storage.insert(ItemVariant.of(stack), stack.getCount(), tx);
                if (moved <= 0 || moved > stack.getCount()) return stack;
                tx.commit();
                return stack.copyWithCount(stack.getCount() - (int) moved);
            }
        }
    }
}
