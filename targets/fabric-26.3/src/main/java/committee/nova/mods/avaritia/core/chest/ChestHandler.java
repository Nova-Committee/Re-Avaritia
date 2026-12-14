package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.util.StorageItemKeys;
import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import committee.nova.mods.avaritia.api.common.wrapper.ItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * @author cnlimiter
 */
public abstract class ChestHandler implements ItemHandler {
    public final HashMap<String, Long> storageItems = new HashMap<>();
    // 缓存完整物品快照（数量为1的ItemStack序列化标签），键为身份键
    protected final Map<String, CompoundTag> componentDataCache = new HashMap<>();
    // 旧版存档的 CUSTOM_DATA 缓存（向后兼容，仅用于无完整快照的旧条目）
    protected final Map<String, Tag> nbtDataCache = new HashMap<>();
    private final StorageItemKeys<DataComponentPatch> canonicalKeys = new StorageItemKeys<>();
    private String[] itemKeys;

    public ChestHandler() {}

    public abstract boolean isRemoved();

    // A variant without a snapshot must have legacy CUSTOM_DATA. Never downgrade a broken snapshot.
    private ItemStack decodeStack(String itemId) {
        CompoundTag snapshot = componentDataCache.get(itemId);
        if (snapshot != null) {
            if (snapshot.contains("tag") || snapshot.getCompoundOrEmpty("components").isEmpty()) {
                throw new IllegalArgumentException("Invalid component snapshot for " + itemId);
            }
            ItemStack stack = ItemStack.CODEC.parse(StorageUtils.registryOps(), snapshot)
                    .getOrThrow(message -> new IllegalArgumentException("Cannot decode " + itemId + ": " + message));
            if (stack.getCount() != 1 || stack.getComponentsPatch().isEmpty()
                    || !StorageUtils.getBaseItemId(itemId).equals(StorageUtils.getItemId(stack))) {
                throw new IllegalArgumentException("Snapshot identity mismatch for " + itemId + ": " + snapshot.get("id"));
            }
            return stack;
        }
        Tag legacy = nbtDataCache.get(itemId);
        if (itemId.indexOf('#') >= 0 && !(legacy instanceof CompoundTag)) {
            throw new IllegalArgumentException("Missing component snapshot or legacy nbtData for " + itemId);
        }
        ItemStack stack = new ItemStack(StorageUtils.getItem(itemId));
        if (legacy instanceof CompoundTag tag) stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag.copy()));
        return stack;
    }

    protected ItemStack buildStack(String itemId) {
        try {
            return decodeStack(itemId);
        } catch (IllegalArgumentException invalid) {
            return ItemStack.EMPTY;
        }
    }

    // Only the full item + component index may select an existing variant, including legacy aliases.
    private @Nullable String storedKey(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        return patch.isEmpty() ? StorageUtils.getItemId(stack) : canonicalKeys.find(stack.getItem(), patch);
    }

    private @Nullable String keyForInsert(ItemStack stack, boolean simulate) {
        String stored = storedKey(stack);
        if (stored != null) return stored;

        // A freshly computed hash may already belong to a different, perfectly decodable item.
        String candidate = StorageUtils.getNbtItemId(stack);
        if (storageItems.containsKey(candidate) || componentDataCache.containsKey(candidate)
                || nbtDataCache.containsKey(candidate)) return null;
        CompoundTag snapshot = StorageUtils.saveStackSnapshot(stack);
        if (snapshot == null || !ItemStack.isSameItemSameComponents(stack, StorageUtils.parseStack(snapshot))) return null;
        if (!simulate) {
            componentDataCache.put(candidate, snapshot);
            canonicalKeys.add(candidate, stack.getItem(), stack.getComponentsPatch());
        }
        return candidate;
    }

    protected void dropCaches(String itemId) {
        componentDataCache.remove(itemId);
        nbtDataCache.remove(itemId);
    }

    public ItemStack getItemTemplate(String itemId, int count) {
        ItemStack stack = buildStack(itemId);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        stack.setCount(count);
        return stack;
    }

    public void onItemChanged(String itemId, boolean listChanged) {
        if (listChanged) itemKeys = null;
    }

    public void updateItemKeys() {
        updateItemKeys(false);
    }

    protected final void updateItemKeys(boolean loading) {
        itemKeys = null;
        canonicalKeys.clear();
        nbtDataCache.keySet().retainAll(storageItems.keySet());
        componentDataCache.keySet().retainAll(storageItems.keySet());
        storageItems.forEach((id, count) -> {
            canonicalKeys.changeAmount(id, 0L, count);
            if (id.indexOf('#') >= 0) {
                // Validate once while constructing the server index, before the manager publishes the chest.
                ItemStack stack = loading ? decodeStack(id) : buildStack(id);
                if (!stack.isEmpty()) canonicalKeys.add(id, stack.getItem(), stack.getComponentsPatch());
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

    public int canStorageAmount(ItemStack itemStack) {
        if (itemStack.isEmpty()) return 0;
        String itemId = keyForInsert(itemStack, true);
        return itemId == null ? 0 : canStorageItemAmount(itemId);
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
        String itemId = keyForInsert(itemStack, false);
        if (itemId == null) return 0;
        int count = itemStack.getCount();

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
        if (itemId.indexOf('#') >= 0 && !storageItems.containsKey(itemId)) return 0L;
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
        String itemId = count < 0 ? keyForInsert(itemStack, false) : storedKey(itemStack);
        if (itemId == null) return;
        if (count > 0 && !ItemStack.isSameItemSameComponents(itemStack, buildStack(itemId))) return;

        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (count >= storageCount) {
                setStoredAmount(itemId, 0L);
                dropCaches(itemId);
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
        if (!storageItems.containsKey(itemId) || itemId.equals("minecraft:air") || count <= 0) return ItemStack.EMPTY;
        ItemStack result = buildStack(itemId);
        if (result.isEmpty()) return ItemStack.EMPTY;
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            setStoredAmount(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            setStoredAmount(itemId, 0L);
            count = (int) storageCount;
            onItemChanged(itemId, true);
        }
        result.setCount(count);
        if (!storageItems.containsKey(itemId)) dropCaches(itemId);

        return result;
    }

    /**
     * 获取物品，数量限制在叠堆最大值。
     */
    public ItemStack saveTakeItem(String itemId, int count) {
        if (!storageItems.containsKey(itemId) || itemId.equals("minecraft:air") || count <= 0) return ItemStack.EMPTY;
        ItemStack itemStack = buildStack(itemId);
        if (itemStack.isEmpty()) return ItemStack.EMPTY;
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

        if (!storageItems.containsKey(itemId)) dropCaches(itemId);

        return itemStack;
    }

    public ItemStack saveTakeItem(String itemId, boolean half) {
        if (!storageItems.containsKey(itemId)) return ItemStack.EMPTY;
        ItemStack itemStack = buildStack(itemId);
        if (itemStack.isEmpty()) return ItemStack.EMPTY;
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

        if (!storageItems.containsKey(itemId)) dropCaches(itemId);

        return itemStack;
    }

    public void removeItem(ItemStack itemStack) {
        if (itemStack.isEmpty()) return;
        String itemId = storedKey(itemStack);
        if (itemId == null || !storageItems.containsKey(itemId)) return;
        long storageCount = storageItems.get(itemId);
        if (itemStack.getCount() < storageCount) {
            setStoredAmount(itemId, storageCount - itemStack.getCount());
            onItemChanged(itemId, false);
        } else {
            setStoredAmount(itemId, 0L);
            dropCaches(itemId);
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
            dropCaches(itemId);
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
        String itemId = keyForInsert(stack, simulate);
        if (itemId == null) return stack;
        ItemStack remainingStack = ItemStack.EMPTY;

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
        ItemStack itemStack = buildStack(itemId);
        if (itemStack.isEmpty()) return ItemStack.EMPTY;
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
                dropCaches(itemId);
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
        return canStorageAmount(stack) > 0;
    }

}
