package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

/** Keep the old grid indices and extraction. The extra slot accepts a complete, unassigned offer. */
abstract class TierCraftAutomation extends TierCraftBase {
    TierCraftAutomation(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    void feedModeChanged() {
        if (isRemoved()) return;
        var previous = capability;
        capability = LazyOptional.of(this::automationHandler);
        previous.invalidate();
    }

    @Override
    protected IItemHandler automationHandler() {
        return new IItemHandler() {
            @Override public int getSlots() { return feed.slots() + (feed.enabled() ? 1 : 0); }

            @Override public @NotNull ItemStack getStackInSlot(int slot) {
                return slot < feed.slots() && feed.live() ? getInventory().getStackInSlot(slot).copy() : ItemStack.EMPTY;
            }

            @Override public int getSlotLimit(int slot) {
                return slot == feed.slots() ? 64 : getInventory().getSlotLimit(slot);
            }

            @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                if (!feed.live()) return false;
                if (feed.enabled()) return slot == feed.slots() && feed.accepts(stack);
                return slot < feed.slots() && getInventory().isItemValid(slot, stack);
            }

            @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                if (!feed.live()) return stack;
                if (feed.enabled()) return slot == feed.slots() ? feed.offer(stack, simulate) : stack;
                return slot < feed.slots() ? getInventory().insertItem(slot, stack, simulate) : stack;
            }

            @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot >= feed.slots() || !feed.live()) return ItemStack.EMPTY;
                return getInventory().extractItem(slot, amount, simulate);
            }
        };
    }
}
