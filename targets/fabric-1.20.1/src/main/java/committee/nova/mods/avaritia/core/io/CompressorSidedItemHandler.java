package committee.nova.mods.avaritia.core.io;

import committee.nova.mods.avaritia.api.common.wrapper.ItemHandler;
import committee.nova.mods.avaritia.core.io.SideConfiguration.SideMode;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Exposes the compressor slots assigned to one face, in input-then-output order. */
public final class CompressorSidedItemHandler implements ItemHandler {
    private static final int[] INPUT = {1};
    private static final int[] OUTPUT = {0};
    private static final int[] MIXED = {1, 0};
    private static final int[] CLOSED = {};

    private final ItemHandler inventory;
    private final Supplier<SideMode> mode;

    public CompressorSidedItemHandler(ItemHandler inventory, Supplier<SideMode> mode) {
        this.inventory = inventory;
        this.mode = mode;
    }

    private static int[] slots(SideMode mode) {
        if (mode.isMixed()) return MIXED;
        if (mode.canInput()) return INPUT;
        if (mode.canOutput()) return OUTPUT;
        return CLOSED;
    }

    public static int[] inventorySlots(SideMode mode) {
        return slots(mode).clone();
    }

    public static int handlerSlot(SideMode mode, int inventorySlot) {
        int[] slots = slots(mode);
        for (int index = 0; index < slots.length; index++) {
            if (slots[index] == inventorySlot) return index;
        }
        return -1;
    }

    private int inventorySlot(int slot) {
        int[] slots = slots(mode.get());
        return slot >= 0 && slot < slots.length ? slots[slot] : -1;
    }

    @Override
    public int getSlots() {
        return slots(mode.get()).length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        int target = inventorySlot(slot);
        return target >= 0 ? inventory.getStackInSlot(target) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return inventorySlot(slot) == 1 ? inventory.insertItem(1, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return inventorySlot(slot) == 0 ? inventory.extractItem(0, amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        int target = inventorySlot(slot);
        return target >= 0 ? inventory.getSlotLimit(target) : 0;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return inventorySlot(slot) == 1 && inventory.isItemValid(1, stack);
    }
}
