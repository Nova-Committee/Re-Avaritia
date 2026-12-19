package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.api.common.wrapper.ItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla hoppers mutate the container's actual stack. Gate slot selection before they merge. */
abstract class TierCraftAutomation extends TierCraftBase {
    TierCraftAutomation(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    // Keep the optional transfer API out of class signatures on loader-only 1.20.1 installations.
    Object transferStorage;

    @Override public ItemHandler inventoryHandler() { return isRemoved() ? null : getInventory(); }

    @Override public ItemHandler getItemHandler(Direction side) { return isRemoved() ? null : external; }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (!feed.live()) return false;
        if (!feed.enabled()) return getInventory().isItemValid(slot, stack);
        if (stack.isEmpty() || feed.room(slot, stack) < stack.getCount()) return false;
        if (getInventory().getStackInSlot(slot).isEmpty()) return true;
        for (int i = 0; i < feed.slots(); i++) {
            if (getInventory().getStackInSlot(i).isEmpty() && feed.capacity(i, stack) > 0) return false;
        }
        return true;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack) && !stack.isEmpty()
                && getInventory().insertItem(slot, stack, true).getCount() < stack.getCount();
    }

    private final ItemHandler external = new ItemHandler() {
        @Override public int getSlots() { return feed.slots(); }
        @Override public ItemStack getStackInSlot(int slot) {
            return feed.live() ? getInventory().getStackInSlot(slot).copy() : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) { return getInventory().getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (!feed.live()) return false;
            return feed.enabled() ? slot == 0 && feed.accepts(stack) : getInventory().isItemValid(slot, stack);
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!feed.live()) return stack;
            if (feed.enabled()) return slot == 0 ? feed.offer(stack, simulate) : stack;
            return getInventory().insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return feed.live() ? getInventory().extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
    };
}
