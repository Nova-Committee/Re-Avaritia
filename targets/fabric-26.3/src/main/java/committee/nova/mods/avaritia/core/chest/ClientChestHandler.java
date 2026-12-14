package committee.nova.mods.avaritia.core.chest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;

/**
 * @author cnlimiter
 */
public class ClientChestHandler extends ChestHandler {
    @Nullable
    public InfinityChestContainer container;

    public ClientChestHandler() {
    }

    public void addListener(InfinityChestContainer container) {
        // A new chest may have received FULL before the previous screen is removed.
        if (this.container != null && this.container != container) this.container.clearView();
        this.container = container;
    }

    public void removeListener() {
        if (container != null) container.clearView();
        this.container = null;
        storageItems.clear();
        componentDataCache.clear();
        nbtDataCache.clear();
        updateItemKeys();
    }

    @Override
    public void onItemChanged(String itemId, boolean listChanged) {
        super.onItemChanged(itemId, listChanged);
        if (container != null) container.refreshContainer(listChanged);
    }

    public void update(CompoundTag tag) {
        if (container == null) return;
        CompoundTag items = tag.getCompoundOrEmpty("items");
        CompoundTag components = tag.getCompoundOrEmpty("components");
        CompoundTag nbtData = tag.getCompoundOrEmpty("nbtData");
        boolean rebuild = false;
        boolean countChanged = false;
        for (String key : items.keySet()) {
            long count = items.getLongOr(key, 0L);
            if (count <= 0L) {
                if (storageItems.containsKey(key)) {
                    setStoredAmount(key, 0L);
                    dropCaches(key);
                    rebuild = true;
                }
            } else if (getRealItemAmount(key) != count) {
                if (!storageItems.containsKey(key)) rebuild = true;
                setStoredAmount(key, count);
                countChanged = true;
            }
        }

        // A reused key can have a different snapshot at the same absolute count.
        for (String key : components.keySet()) {
            if (!storageItems.containsKey(key) || !(components.get(key) instanceof CompoundTag snapshot)) continue;
            if (!snapshot.equals(componentDataCache.put(key, snapshot))) rebuild = true;
            nbtDataCache.remove(key);
        }
        for (String key : nbtData.keySet()) {
            if (!storageItems.containsKey(key) || components.contains(key)
                    || !(nbtData.get(key) instanceof CompoundTag data)) continue;
            if (!data.equals(nbtDataCache.put(key, data))) rebuild = true;
            componentDataCache.remove(key);
        }
        if (rebuild) updateItemKeys();
        if (rebuild || countChanged) container.refreshContainer(rebuild);
    }

    public void fullUpdate(CompoundTag tag) {
        CompoundTag items = tag.getCompoundOrEmpty("items");
        CompoundTag components = tag.contains("components") ? tag.getCompoundOrEmpty("components") : null;
        CompoundTag nbtData = tag.contains("nbtData") ? tag.getCompoundOrEmpty("nbtData") : null;

        storageItems.clear();
        componentDataCache.clear();
        nbtDataCache.clear();

        items.keySet().forEach(itemId -> storageItems.put(itemId, items.getLongOr(itemId, 0L)));

        if (components != null) {
            components.keySet().forEach(itemId -> {
                if (components.get(itemId) instanceof CompoundTag snapshot) {
                    componentDataCache.put(itemId, snapshot);
                }
            });
        }

        if (nbtData != null) {
            nbtData.keySet().forEach(itemId -> {
                Tag nbtTag = nbtData.get(itemId);
                if (nbtTag instanceof CompoundTag) {
                    nbtDataCache.put(itemId, nbtTag);
                }
            });
        }

        updateItemKeys();
        if (container != null) {
            container.refreshContainer(true);
        }
    }

    @Override
    public boolean isRemoved() {
        return false;
    }
}
