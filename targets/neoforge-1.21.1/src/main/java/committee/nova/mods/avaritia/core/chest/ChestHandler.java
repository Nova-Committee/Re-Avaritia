package committee.nova.mods.avaritia.core.chest;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

/**
 * @author cnlimiter
 */
public abstract class ChestHandler implements IItemHandler {
    public final HashMap<ItemSuper, Long> storageItems = new HashMap<>();
    private final HashMap<ItemSuper, ItemSuper> canonicalKeys = new HashMap<>();
    private ItemSuper[] indexedItems;

    public ChestHandler() {}

    public abstract boolean isRemoved();

    public void onItemChanged(ItemSuper item, boolean listChanged) {
        if (listChanged) indexedItems = null;
    }

    /** Rebuilds indexes after loading a complete file or applying a client snapshot. */
    public void updateItemKeys() {
        canonicalKeys.clear();
        storageItems.keySet().forEach(item -> canonicalKeys.put(item, item));
        indexedItems = null;
    }

    public boolean hasItem(ItemSuper item) {
        return storageItems.containsKey(item);
    }

    @Nullable
    public ItemSuper resolveStoredItem(ItemSuper requested) {
        return canonicalKeys.get(requested);
    }

    public int canStorageAmount(ItemStack stack) {
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - amount(ItemSuper.lookup(stack)));
    }

    public boolean canStorageItem(ItemStack stack) {
        return amount(ItemSuper.lookup(stack)) < Long.MAX_VALUE;
    }

    public void addItem(ItemStack stack) {
        stack.shrink((int) insertStack(stack, false));
    }

    public long addItem(ItemSuper item, long count) {
        if (item == null || item.isEmpty() || count <= 0) return 0L;
        ItemSuper canonical = resolveStoredItem(item);
        long before = amount(canonical);
        long inserted = Math.min(count, Long.MAX_VALUE - before);
        if (inserted > 0) store(canonical == null ? item : canonical, before, before + inserted);
        return inserted;
    }

    public void fillItemStack(ItemStack stack, int count) {
        if (stack.isEmpty() || count == 0) return;
        if (count < 0) {
            ItemSuper item = resolveStoredItem(ItemSuper.lookup(stack));
            if (item == null) item = ItemSuper.of(stack);
            stack.shrink((int) addItem(item, -(long) count));
        } else {
            stack.grow((int) extract(ItemSuper.lookup(stack), count, false));
        }
    }

    public ItemStack takeItem(ItemSuper item, int count) {
        if (item == null || item.isEmpty() || count <= 0) return ItemStack.EMPTY;
        int extracted = (int) extract(item, count, false);
        return extracted == 0 ? ItemStack.EMPTY : item.stackWithCount(extracted);
    }

    public ItemStack saveTakeItem(ItemSuper item, int count) {
        return item == null ? ItemStack.EMPTY : takeItem(item, Math.min(count, item.maxStackSize()));
    }

    public ItemStack saveTakeItem(ItemSuper item, boolean half) {
        if (item == null) return ItemStack.EMPTY;
        int maximum = item.maxStackSize();
        return takeItem(item, half ? (maximum + 1) / 2 : maximum);
    }

    public void removeItem(ItemStack stack) {
        if (!stack.isEmpty()) extract(ItemSuper.lookup(stack), stack.getCount(), false);
    }

    public void removeItem(ItemSuper item, long count) {
        if (item != null && count > 0) extract(item, count, false);
    }

    public boolean isEmpty() {
        return storageItems.isEmpty();
    }

    @Override
    public int getSlots() {
        return storageItems.size() + 54;
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        ItemSuper item = itemInSlot(slot);
        long count = amount(item);
        return count == 0 ? ItemStack.EMPTY : item.stackWithCount((int) Math.min(Integer.MAX_VALUE, count));
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        int inserted = (int) insertStack(stack, simulate);
        if (inserted == 0) return stack;
        return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemSuper item = itemInSlot(slot);
        if (item == null || amount <= 0) return ItemStack.EMPTY;
        int extracted = (int) extract(item, Math.min(item.maxStackSize(), amount), simulate);
        return extracted == 0 ? ItemStack.EMPTY : item.stackWithCount(extracted);
    }

    private long insertStack(ItemStack stack, boolean simulate) {
        return insertItem(stack, stack.getCount(), simulate);
    }

    /** Inserts a full component identity with the requested long quantity. */
    public long insertItem(ItemStack stack, long count, boolean simulate) {
        if (stack.isEmpty() || count <= 0 || isRemoved()) return 0L;
        ItemSuper item = resolveStoredItem(ItemSuper.lookup(stack));
        long before = amount(item);
        long inserted = Math.min(count, Long.MAX_VALUE - before);
        if (!simulate && inserted > 0) {
            if (item == null) item = ItemSuper.of(stack);
            store(item, before, before + inserted);
        }
        return inserted;
    }

    /** Extracts a component identity without constructing an output stack. */
    public long extractItem(ItemStack stack, long count, boolean simulate) {
        return stack.isEmpty() || count <= 0 || isRemoved() ? 0L : extract(ItemSuper.lookup(stack), count, simulate);
    }

    private long extract(ItemSuper requested, long count, boolean simulate) {
        ItemSuper item = resolveStoredItem(requested);
        long before = amount(item);
        long extracted = Math.min(count, before);
        if (!simulate && extracted > 0) store(item, before, before - extracted);
        return extracted;
    }

    private long amount(ItemSuper item) {
        return storageItems.getOrDefault(item, 0L);
    }

    private void store(ItemSuper item, long before, long amount) {
        if (amount == 0) {
            storageItems.remove(item);
            canonicalKeys.remove(item);
        } else {
            storageItems.put(item, amount);
            if (before == 0) canonicalKeys.put(item, item);
        }
        onItemChanged(item, before == 0 || amount == 0);
    }

    @Nullable
    private ItemSuper itemInSlot(int slot) {
        int index = slot - 27;
        if (index < 0 || index >= storageItems.size()) return null;
        if (indexedItems == null) indexedItems = storageItems.keySet().toArray(ItemSuper[]::new);
        return indexedItems[index];
    }

    @Override
    public int getSlotLimit(int slot) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return !stack.isEmpty();
    }

}
