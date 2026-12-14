package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Set;

/**
 * @author cnlimiter
 */
public class ServerChestHandler extends ChestHandler {
    private final StorageViewers<String> viewers = new StorageViewers<>(this::sendUpdate);
    private boolean dirtyForSave;
    private boolean removed = false;

    public ServerChestHandler() {}

    public ServerChestHandler(CompoundTag dat) {
        initialize(dat);
    }

    @Override
    public void onItemChanged(String itemId, boolean listChanged) {
        super.onItemChanged(itemId, listChanged);
        dirtyForSave = true;
        viewers.changed(itemId);
    }

    public void initialize(CompoundTag dat) {
        storageItems.clear();
        componentDataCache.clear();
        nbtDataCache.clear();

        if (!(dat.get("items") instanceof CompoundTag items)) {
            throw new IllegalArgumentException("Missing or malformed infinity chest items");
        }
        for (String id : items.keySet()) {
            long count = items.getLongOr(id, 0L);
            if (!(items.get(id) instanceof LongTag) || count <= 0) {
                throw new IllegalArgumentException("Invalid infinity chest count for " + id);
            }
            if (StorageUtils.getItem(id) == Items.AIR) {
                throw new IllegalArgumentException("Unknown infinity chest item " + id);
            }
            storageItems.put(id, count);
        }
        for (String field : List.of("components", "nbtData")) {
            if (!dat.contains(field)) continue;
            if (!(dat.get(field) instanceof CompoundTag entries)) {
                throw new IllegalArgumentException("Malformed infinity chest " + field);
            }
            for (String id : entries.keySet()) {
                if (!storageItems.containsKey(id) || id.indexOf('#') < 0 || componentDataCache.containsKey(id)
                        || !(entries.get(id) instanceof CompoundTag data)) {
                    throw new IllegalArgumentException("Invalid or conflicting " + field + " for " + id);
                }
                if (field.equals("components")) componentDataCache.put(id, data);
                else nbtDataCache.put(id, data);
            }
        }
        updateItemKeys(true);
    }

    public void addListener(ServerPlayer player, AbstractContainerMenu menu) {
        if (!removed && viewers.add(player, menu)) {
            NetworkHandler.CHANNEL.sendTo(player, new S2CInfinityChestStatePack(ChannelState.FULL, buildData()));
        }
    }

    public void removeListener(ServerPlayer player, AbstractContainerMenu menu) {
        viewers.remove(player, menu);
    }

    public StorageViewers.ManualUpdate manualUpdate() {
        return viewers.manualUpdate();
    }

    private void sendUpdate(List<ServerPlayer> recipients, Set<String> changes) {
        CompoundTag tag = new CompoundTag();
        CompoundTag items = new CompoundTag();
        CompoundTag nbtData = new CompoundTag();
        CompoundTag components = new CompoundTag();
        for (String id : changes) {
            long amount = storageItems.getOrDefault(id, 0L);
            items.putLong(id, amount);
            if (amount == 0L) continue;
            CompoundTag snapshot = componentDataCache.get(id);
            if (snapshot != null) {
                components.put(id, snapshot);
                continue;
            }
            if (nbtDataCache.get(id) instanceof CompoundTag data) nbtData.put(id, data);
        }
        tag.put("items", items);
        tag.put("nbtData", nbtData);
        tag.put("components", components);
        var packet = new S2CInfinityChestStatePack(ChannelState.COMMON, tag);
        recipients.forEach(player -> NetworkHandler.CHANNEL.sendTo(player, packet));
    }

    boolean isDirtyForSave() {
        return dirtyForSave;
    }

    void markCreated() {
        dirtyForSave = true;
    }

    void markSaved() {
        dirtyForSave = false;
    }

    public CompoundTag buildData() {
        CompoundTag items = new CompoundTag();
        CompoundTag components = new CompoundTag();
        CompoundTag nbtData = new CompoundTag();

        storageItems.forEach((itemId, count) -> {
            items.putLong(itemId, count);

            // 写入完整组件快照（如果是带组件物品）
            CompoundTag snapshot = componentDataCache.get(itemId);
            if (snapshot != null) {
                components.put(itemId, snapshot);
            } else if (nbtDataCache.get(itemId) instanceof CompoundTag compoundTag) {
                // 旧版 CUSTOM_DATA 条目（保持旧格式，避免兼容数据丢失）
                nbtData.put(itemId, compoundTag);
            }
        });

        CompoundTag data = new CompoundTag();
        data.put("items", items);
        data.put("components", components);
        data.put("nbtData", nbtData);
        return data;
    }

    public boolean isRemoved() {
        return removed;
    }

    public void setRemoved() {
        viewers.clear();
        this.removed = true;
    }
}
