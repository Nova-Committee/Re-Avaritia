package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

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

        if (dat.contains("items")) {
            CompoundTag items = dat.getCompoundOrEmpty("items");
            items.keySet().forEach(itemId -> {
                long count = items.getLongOr(itemId, 0L);
                if (count > 0 && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(Identifier.parse(StorageUtils.getBaseItemId(itemId)))) {
                    storageItems.put(itemId, count);
                }
            });
        }

        // 加载完整组件快照（新格式）
        if (dat.contains("components")) {
            CompoundTag components = dat.getCompoundOrEmpty("components");
            components.keySet().forEach(itemId -> {
                if (components.get(itemId) instanceof CompoundTag snapshot) {
                    componentDataCache.put(itemId, snapshot);
                }
            });
        }

        // 加载旧版NBT数据（向后兼容旧存档，仅含 CUSTOM_DATA 的条目）
        if (dat.contains("nbtData")) {
            CompoundTag nbtData = dat.getCompoundOrEmpty("nbtData");
            nbtData.keySet().forEach(itemId -> {
                Tag nbtTag = nbtData.get(itemId);
                if (nbtTag instanceof CompoundTag compoundTag && !componentDataCache.containsKey(itemId)) {
                    nbtDataCache.put(itemId, compoundTag);
                }
            });
        }

        updateItemKeys();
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
