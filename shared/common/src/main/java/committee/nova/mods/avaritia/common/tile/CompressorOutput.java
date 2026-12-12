package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiPredicate;

/** Slot zero accepts a whole production cycle or leaves both the slot and the material credit intact. */
final class CompressorOutput {
    private CompressorOutput() {}

    static boolean tryInsert(ItemStackWrapper inventory, ItemStack base, int multiplier,
                             BiPredicate<ItemStack, ItemStack> sameType) {
        if (base.isEmpty()) return false;
        ItemStack current = inventory.getStackInSlot(0);
        if (!current.isEmpty() && !sameType.test(base, current)) return false;

        int total = mergedCount(base.getCount(), multiplier, current.getCount(),
                base.getMaxStackSize(), inventory.getSlotLimit(0));
        if (total == 0 || !current.isEmpty() && total > current.getMaxStackSize()) return false;
        inventory.setStackInSlot(0, (current.isEmpty() ? base : current).copyWithCount(total));
        return true;
    }

    /** Zero means blocked. Only the multiplier bonus can be capped, never an invalid base or a partial batch. */
    static int mergedCount(int base, int multiplier, int current, int itemLimit, int slotLimit) {
        int limit = Math.min(itemLimit, slotLimit);
        if (base <= 0 || base > limit || multiplier <= 0 || current < 0) return 0;
        long batch = Math.min((long) base * multiplier, limit);
        long total = current + batch;
        return total <= limit ? (int) total : 0;
    }
}
