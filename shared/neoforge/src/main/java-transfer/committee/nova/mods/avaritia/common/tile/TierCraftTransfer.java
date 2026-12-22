package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

final class TierCraftTransfer {
    private TierCraftTransfer() {}

    /** Null indicates an absent capability. A present handler owns the whole face. */
    static @Nullable ItemStack insert(ServerLevel level, BlockPos pos, Direction face, ItemStack stack) {
        var handler = level.getCapability(Capabilities.Item.BLOCK, pos, face);
        if (handler == null) return null;
        if (Transaction.getLifecycle() != Transaction.Lifecycle.NONE) return stack;
        try (var tx = Transaction.openRoot()) {
            int moved = handler.insert(ItemResource.of(stack), stack.getCount(), tx);
            if (moved <= 0 || moved > stack.getCount()) return stack;
            tx.commit();
            return stack.copyWithCount(stack.getCount() - moved);
        }
    }
}
