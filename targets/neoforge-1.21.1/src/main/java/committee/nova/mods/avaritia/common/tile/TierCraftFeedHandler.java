package committee.nova.mods.avaritia.common.tile;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

/** One insertion port, followed by read-only grid slots for blocking-mode suppliers. */
public final class TierCraftFeedHandler implements IItemHandler {
    private final TierCraftTile tile;
    private final TierCraftFeed feed;

    public TierCraftFeedHandler(TierCraftTile tile) {
        this.tile = tile;
        this.feed = tile.feed;
    }

    @Override public int getSlots() { return feed.slots() + 1; }

    @Override public @NotNull ItemStack getStackInSlot(int slot) {
        return slot > 0 && slot < getSlots() && feed.live() && feed.enabled()
                ? tile.getInventory().getStackInSlot(slot - 1).copy() : ItemStack.EMPTY;
    }

    @Override public int getSlotLimit(int slot) {
        return slot == 0 ? 64 : tile.getInventory().getSlotLimit(slot - 1);
    }

    @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return slot == 0 && feed.accepts(stack);
    }

    @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        return slot == 0 ? feed.offer(stack, simulate) : stack;
    }

    @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
}
