package committee.nova.mods.avaritia.core.io;

import committee.nova.mods.avaritia.common.tile.CompressorInput;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

public record CompressorSidedItemHandler(NeutronCompressorTile tile, Direction side, CompressorInput input)
        implements IItemHandler, CompressorInputPort {
    private int target(int slot) {
        if (tile.isRemoved() || slot < 0) return -1;
        if (side == null) return slot < 2 ? slot : -1;
        int[] slots = tile.getSlotsForFace(side);
        return slot < slots.length ? slots[slot] : -1;
    }

    @Override public int getSlots() {
        return tile.isRemoved() ? 0 : side == null ? 2 : tile.getSlotsForFace(side).length;
    }

    @Override public ItemStack getStackInSlot(int slot) {
        int index = target(slot);
        return index < 0 ? ItemStack.EMPTY : tile.getInventory().getStackInSlot(index);
    }

    @Override public int insertInput(int slot, ItemStack key, long amount, boolean simulate) {
        return target(slot) == 1 ? input.insert(key, amount, simulate) : 0;
    }

    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return target(slot) == 1 ? input.insertStack(stack, simulate) : stack;
    }

    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return target(slot) == 0 ? tile.getInventory().extractItem(0, amount, simulate) : ItemStack.EMPTY;
    }

    @Override public int getSlotLimit(int slot) {
        return switch (target(slot)) {
            case 1 -> input.limit();
            case 0 -> tile.getInventory().getSlotLimit(0);
            default -> 0;
        };
    }

    @Override public boolean isItemValid(int slot, ItemStack stack) {
        return target(slot) == 1 && tile.canInsertItem(stack);
    }
}
