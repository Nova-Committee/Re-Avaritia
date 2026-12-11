package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.util.StorageItemKeys;
import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import committee.nova.mods.avaritia.api.common.wrapper.ItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * @author cnlimiter
 */
public abstract class ChestHandler implements ItemHandler {
    public final HashMap<String, Long> storageItems = new HashMap<>();
    // 缓存NBT数据，键为NBT物品ID，值为NBT标签
    protected final Map<String, Tag> nbtDataCache = new HashMap<>();
    private final StorageItemKeys<CompoundTag> canonicalKeys = new StorageItemKeys<>();
    private String[] itemKeys;

    public ChestHandler() {}

    public abstract boolean isRemoved();

    public ItemStack getItemTemplate(String itemId, int count) {
        ItemStack stack = new ItemStack(StorageUtils.getItem(itemId), count);
        if (nbtDataCache.get(itemId) instanceof CompoundTag tag) stack.setTag(tag.copy());
        return stack;
    }

    public void onItemChanged(String itemId, boolean listChanged) {
        if (listChanged) itemKeys = null;
    }

    public void updateItemKeys() {
        itemKeys = null;
        canonicalKeys.clear();
        nbtDataCache.keySet().retainAll(storageItems.keySet());
        storageItems.forEach((id, count) -> {
            canonicalKeys.changeAmount(id, 0L, count);
            if (id.indexOf('#') >= 0) {
                if (nbtDataCache.get(id) instanceof CompoundTag tag) {
                    canonicalKeys.add(id, StorageUtils.getItem(id), tag);
                }
            }
        });
    }

    protected void setStoredAmount(String id, long amount) {
        long before = storageItems.getOrDefault(id, 0L);
        if (amount == 0L) {
            storageItems.remove(id);
            canonicalKeys.remove(id);
        } else {
            storageItems.put(id, amount);
        }
        canonicalKeys.changeAmount(id, before, amount);
        if (before == 0L || amount == 0L) itemKeys = null;
    }

    private String storageKey(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || tag.isEmpty()) return StorageUtils.getItemId(stack);
        String stored = canonicalKeys.find(stack.getItem(), tag);
        return stored == null ? StorageUtils.getNbtItemId(stack) : stored;
    }

    private String itemKeyInSlot(int slot) {
        int index = slot - 27;
        if (index < 0 || index >= storageItems.size()) return null;
        if (itemKeys == null) itemKeys = storageItems.keySet().toArray(String[]::new);
        return itemKeys[index];
    }

    public boolean hasItem(String item) {
        return storageItems.containsKey(item);
    }

    public int getItemAmount(String item) {
        return (int) Long.min(Integer.MAX_VALUE, storageItems.getOrDefault(item, 0L));
    }

    public long getRealItemAmount(String item) {
        return storageItems.getOrDefault(item, 0L);
    }

    public int getStorageAmount(Item item) {
        return canonicalKeys.amount(StorageUtils.getItemId(item));
    }

    private void cacheVariant(String id, ItemStack stack) {
        CompoundTag tag = stack.getTag().copy();
        nbtDataCache.put(id, tag);
        canonicalKeys.add(id, stack.getItem(), tag);
    }

    public int canStorageAmount(ItemStack itemStack) {
        String itemId = storageKey(itemStack);
        long a = storageItems.getOrDefault(itemId, 0L);
        if (a == 0L) {
            return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - a);
    }

    public boolean canStorageItem(String item) {
        if (storageItems.containsKey(item)) {
            return storageItems.get(item) < Long.MAX_VALUE;
        } else return true;
    }

    public int canStorageItemAmount(String item) {
        long a = storageItems.getOrDefault(item, 0L);
        if (a == 0L) {
           return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - a);
    }

    /**
     * @param itemStack 会被修改，塞不进去会有余，
     * @return 存进去的量
     */
    public int addItem(ItemStack itemStack) {
        if (itemStack.isEmpty()) return 0;
        String itemId = storageKey(itemStack);
        int count = itemStack.getCount();

        // 如果是新的NBT物品，保存NBT数据
        if (itemStack.hasTag() && !nbtDataCache.containsKey(itemId)) {
            cacheVariant(itemId, itemStack);
        }

        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (remainingSpaces >= itemStack.getCount()) {
                setStoredAmount(itemId, storageCount + itemStack.getCount());
                itemStack.setCount(0);
                onItemChanged(itemId, false);
                return count;
            } else {
                setStoredAmount(itemId, Long.MAX_VALUE);
                itemStack.setCount(itemStack.getCount() - (int) remainingSpaces);
                if (remainingSpaces > 0) onItemChanged(itemId, false);
                return (int) remainingSpaces;
            }
        } else {
            setStoredAmount(itemId, (long) itemStack.getCount());
            itemStack.setCount(0);
            onItemChanged(itemId, true);
            return count;
        }
    }

    /**
     * @return 成功进入的
     */
    public long addItem(String itemId, long count) {
        if (itemId.equals("minecraft:air") || count <= 0) return 0L;
        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (remainingSpaces >= count) {
                setStoredAmount(itemId, storageCount + count);
                onItemChanged(itemId, false);
                return count;
            } else {
                setStoredAmount(itemId, Long.MAX_VALUE);
                if (remainingSpaces > 0) onItemChanged(itemId, false);
                return remainingSpaces;
            }
        } else {
            setStoredAmount(itemId, count);
            onItemChanged(itemId, true);
            return count;
        }
    }

    /**
     * 填充物品叠堆，不限制数量。
     *
     * @param itemStack 要填充的物品
     * @param count     要填充的数量，负数为扣除。
     */
    public void fillItemStack(ItemStack itemStack, int count) {
        if (itemStack.isEmpty() || count == 0) return;
        String itemId = storageKey(itemStack);

        // 如果是新的NBT物品，保存NBT数据
        if (itemStack.hasTag() && !nbtDataCache.containsKey(itemId) && count < 0) {
            cacheVariant(itemId, itemStack);
        }

        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (count >= storageCount) {
                setStoredAmount(itemId, 0L);
                if (nbtDataCache.containsKey(itemId)) {
                    nbtDataCache.remove(itemId);
                }
                itemStack.setCount(itemStack.getCount() + (int) storageCount);
                onItemChanged(itemId, true);
            } else if (remainingSpaces < -(long) count) {
                setStoredAmount(itemId, Long.MAX_VALUE);
                itemStack.setCount(itemStack.getCount() - (int) remainingSpaces);
                if (remainingSpaces > 0) onItemChanged(itemId, false);
            } else {
                setStoredAmount(itemId, storageCount - count);
                itemStack.setCount(itemStack.getCount() + count);
                onItemChanged(itemId, false);
            }
        } else {
            if (count < 0) {
                setStoredAmount(itemId, -(long) count);
                itemStack.setCount(itemStack.getCount() + count);
                onItemChanged(itemId, true);
            }
        }
    }

    /**
     * 获取物品，但不限制数量。
     */
    public ItemStack takeItem(String itemId, int count) {
        if (!storageItems.containsKey(itemId) || itemId.equals("minecraft:air") || count == 0) return ItemStack.EMPTY;
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            setStoredAmount(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            setStoredAmount(itemId, 0L);
            count = (int) storageCount;
            onItemChanged(itemId, true);
        }
        ItemStack result = new ItemStack(StorageUtils.getItem(itemId), count);

        // 如果有NBT数据，恢复它
        if (nbtDataCache.containsKey(itemId)) {
            Tag nbtData = nbtDataCache.get(itemId);
            if (nbtData instanceof CompoundTag compoundTag) {
                result.setTag(compoundTag.copy());
            }
            if (!storageItems.containsKey(itemId)) nbtDataCache.remove(itemId);
        }

        return result;
    }

    /**
     * 获取物品，数量限制在叠堆最大值。
     */
    public ItemStack saveTakeItem(String itemId, int count) {
        if (!storageItems.containsKey(itemId) || itemId.equals("minecraft:air") || count == 0) return ItemStack.EMPTY;
        ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemId), 1);
        count = Integer.min(count, itemStack.getMaxStackSize());
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            setStoredAmount(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            setStoredAmount(itemId, 0L);
            count = (int) storageCount;
            onItemChanged(itemId, true);
        }
        itemStack.setCount(count);

        // 如果有NBT数据，恢复它
        if (nbtDataCache.containsKey(itemId)) {
            Tag nbtData = nbtDataCache.get(itemId);
            if (nbtData instanceof CompoundTag compoundTag) {
                itemStack.setTag(compoundTag.copy());
            }
            if (!storageItems.containsKey(itemId)) nbtDataCache.remove(itemId);
        }

        return itemStack;
    }

    public ItemStack saveTakeItem(String itemId, boolean half) {
        if (!storageItems.containsKey(itemId)) return ItemStack.EMPTY;
        ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemId), 1);
        int count = half ? (itemStack.getMaxStackSize() + 1) / 2 : itemStack.getMaxStackSize();
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            setStoredAmount(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            setStoredAmount(itemId, 0L);
            count = (int) storageCount;
            onItemChanged(itemId, true);
        }
        itemStack.setCount(count);

        // 如果有NBT数据，恢复它
        if (nbtDataCache.containsKey(itemId)) {
            Tag nbtData = nbtDataCache.get(itemId);
            if (nbtData instanceof CompoundTag compoundTag) {
                itemStack.setTag(compoundTag.copy());
            }
            if (!storageItems.containsKey(itemId)) nbtDataCache.remove(itemId);
        }

        return itemStack;
    }

    public void removeItem(ItemStack itemStack) {
        if (itemStack.isEmpty()) return;
        String itemId = storageKey(itemStack);
        if (!storageItems.containsKey(itemId)) return;
        long storageCount = storageItems.get(itemId);
        if (itemStack.getCount() < storageCount) {
            setStoredAmount(itemId, storageCount - itemStack.getCount());
            onItemChanged(itemId, false);
        } else {
            setStoredAmount(itemId, 0L);
            if (nbtDataCache.containsKey(itemId)) {
                nbtDataCache.remove(itemId);
            }
            onItemChanged(itemId, true);
        }
    }

    public void removeItem(String itemId, long count) {
        if (count <= 0 || !storageItems.containsKey(itemId)) return;
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            setStoredAmount(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            setStoredAmount(itemId, 0L);
            if (nbtDataCache.containsKey(itemId)) {
                nbtDataCache.remove(itemId);
            }
            onItemChanged(itemId, true);
        }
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
        String key = itemKeyInSlot(slot);
        if (key == null) return ItemStack.EMPTY;
        long count = storageItems.getOrDefault(key, 0L);
        if (count <= 0) return ItemStack.EMPTY;
        ItemStack stack = getItemTemplate(key, (int) Math.min(Integer.MAX_VALUE, count));
        return stack;
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return stack;
        String itemId = storageKey(stack);
        ItemStack remainingStack = ItemStack.EMPTY;

        // 如果是新的NBT物品，保存NBT数据
        if (!simulate && stack.hasTag() && !nbtDataCache.containsKey(itemId)) {
            cacheVariant(itemId, stack);
        }

        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (remainingSpaces >= stack.getCount()) {
                if (!simulate) setStoredAmount(itemId, storageCount + stack.getCount());
            } else {
                if (!simulate) setStoredAmount(itemId, Long.MAX_VALUE);
                remainingStack = stack.copy();
                remainingStack.setCount(stack.getCount() - (int) remainingSpaces);
            }
            if (!simulate && remainingSpaces > 0) onItemChanged(itemId, false);
        } else {
            if (!simulate) {
                setStoredAmount(itemId, (long) stack.getCount());
                onItemChanged(itemId, true);
            }
        }
        return remainingStack;
    }


    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        String itemId = itemKeyInSlot(slot);
        if (itemId == null || amount <= 0) return ItemStack.EMPTY;
        if (!storageItems.containsKey(itemId)) return ItemStack.EMPTY;
        ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemId), 1);
        if (nbtDataCache.get(itemId) instanceof CompoundTag itemTag) itemStack.setTag(itemTag.copy());
        int count = Math.min(itemStack.getMaxStackSize(), amount);
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            if (!simulate) {
                setStoredAmount(itemId, storageCount - count);
                onItemChanged(itemId, false);
            }
        } else {
            if (!simulate) {
                setStoredAmount(itemId, 0L);
                if (nbtDataCache.containsKey(itemId)) {
                    nbtDataCache.remove(itemId);
                }
                onItemChanged(itemId, true);
            }
            count = (int) storageCount;
        }
        itemStack.setCount(count);


        return itemStack;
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
