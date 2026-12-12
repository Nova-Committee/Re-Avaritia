package committee.nova.mods.avaritia.core.io;

import committee.nova.mods.avaritia.common.tile.CompressorInput;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Maps a compressor face to its input slot, output slot, or both.
 * The underlying inventory remains responsible for its own insertion/extraction rules.
 */
public final class CompressorSidedItemHandler implements IItemHandler, CompressorInputPort {
    private final CompressorInput input;
    private final IItemHandler inventory;
    private final Supplier<SideConfiguration.SideMode> mode;

    public CompressorSidedItemHandler(IItemHandler inventory, Supplier<SideConfiguration.SideMode> mode) {
        this(inventory, null, mode);
    }

    /** The unsided view preserves native inventory order (output 0, input 1). */
    public CompressorSidedItemHandler(IItemHandler inventory, CompressorInput input) {
        this(inventory, input, null);
    }

    public CompressorSidedItemHandler(IItemHandler inventory, CompressorInput input, Supplier<SideConfiguration.SideMode> mode) {
        this.input = input;
        this.inventory = inventory;
        this.mode = mode;
    }

    @Override
    public int getSlots() {
        if (mode == null) return 2;
        var currentMode = mode.get();
        return currentMode.isMixed() ? 2 : currentMode.canInput() || currentMode.canOutput() ? 1 : 0;
    }

    private int inventorySlot(int slot) {
        if (mode == null) return slot >= 0 && slot < 2 ? slot : -1;
        if (slot < 0 || slot >= getSlots()) {
            throw new IndexOutOfBoundsException("Invalid compressor face slot: " + slot);
        }
        var currentMode = mode.get();
        return currentMode.isMixed() ? (slot == 0 ? 1 : 0) : currentMode.canInput() ? 1 : 0;
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return inventory.getStackInSlot(inventorySlot(slot));
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (slot < 0 || slot >= getSlots() || inventorySlot(slot) != 1) return stack;
        return input == null ? inventory.insertItem(1, stack, simulate) : input.insertStack(stack, simulate);
    }

    @Override
    public int insertInput(int slot, ItemStack key, long amount, boolean simulate) {
        return input != null && slot >= 0 && slot < getSlots() && inventorySlot(slot) == 1
                ? input.insert(key, amount, simulate) : 0;
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        int targetSlot = inventorySlot(slot);
        return targetSlot == 0 && (mode == null || mode.get().canOutput())
                ? inventory.extractItem(targetSlot, amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        int target = inventorySlot(slot);
        return target == 1 && input != null ? input.limit() : inventory.getSlotLimit(target);
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        int targetSlot = inventorySlot(slot);
        return targetSlot == 1 && (mode == null || mode.get().canInput()) && inventory.isItemValid(targetSlot, stack);
    }
}
