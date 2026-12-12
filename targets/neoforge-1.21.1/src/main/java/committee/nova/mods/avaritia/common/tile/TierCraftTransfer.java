package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

final class TierCraftTransfer {
    private TierCraftTransfer() {}

    /** Null indicates an absent capability. A present handler owns the whole face. */
    static @Nullable ItemStack insert(ServerLevel level, BlockPos pos, Direction face, ItemStack stack) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, face);
        return handler == null ? null : ItemHandlerHelper.insertItem(handler, stack, false);
    }
}
