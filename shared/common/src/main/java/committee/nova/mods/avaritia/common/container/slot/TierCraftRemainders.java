package committee.nova.mods.avaritia.common.container.slot;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

final class TierCraftRemainders {
    private TierCraftRemainders() {}

    /** Called after removing one input. Leave any excess for the player's inventory or a drop. */
    static ItemStack restore(Container grid, int index, ItemStack remainder) {
        if (remainder.isEmpty()) return ItemStack.EMPTY;
        var current = grid.getItem(index);
        if (!current.isEmpty() && !ItemStack.matches(current.copyWithCount(1), remainder.copyWithCount(1))) {
            return remainder;
        }
        int limit = Math.min(grid.getMaxStackSize(), remainder.getMaxStackSize());
        int count = Math.min(remainder.getCount(), Math.max(0, limit - current.getCount()));
        if (count > 0) grid.setItem(index, remainder.copyWithCount(current.getCount() + count));
        return remainder.copyWithCount(remainder.getCount() - count);
    }
}
