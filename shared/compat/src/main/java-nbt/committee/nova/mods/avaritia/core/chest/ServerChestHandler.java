package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.StorageViewers;
//? if fabric {
import net.minecraft.core.registries.BuiltInRegistries;
//?}
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Items;
//? if forge {
/*import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
*///?}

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
        nbtDataCache.clear();

        if (dat.contains("items")) {
            CompoundTag items = dat.getCompound("items");
            for (String itemId : items.getAllKeys()) {
                long count = items.getLong(itemId);
                if (count <= 0) continue;
                ResourceLocation baseId = ResourceLocation.tryParse(StorageUtils.getBaseItemId(itemId));
                //? if forge {
                /*var item = baseId == null ? null : ForgeRegistries.ITEMS.getValue(baseId);
                *///?} else {
                var item = baseId == null ? null : BuiltInRegistries.ITEM.get(baseId);
                //?}
                if (item == null || item == Items.AIR) {
                    throw new IllegalArgumentException("Unknown infinity chest item " + itemId);
                }
                storageItems.put(itemId, count);
            }
        }

        // 加载NBT数据（如果有）
        if (dat.contains("nbtData")) {
            CompoundTag nbtData = dat.getCompound("nbtData");
            nbtData.getAllKeys().forEach(itemId -> {
                Tag nbtTag = nbtData.get(itemId);
                if (nbtTag instanceof CompoundTag compoundTag) {
                    nbtDataCache.put(itemId, compoundTag);
                }
            });
        }

        updateItemKeys();
    }

    public void addListener(ServerPlayer player, AbstractContainerMenu menu) {
        if (!removed && viewers.add(player, menu)) {
            //? if forge {
            /*NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CInfinityChestStatePack(ChannelState.FULL, buildData()));
            *///?} else {
            NetworkHandler.CHANNEL.sendTo(player, new S2CInfinityChestStatePack(ChannelState.FULL, buildData()));
            //?}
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
        for (String id : changes) {
            long amount = storageItems.getOrDefault(id, 0L);
            items.putLong(id, amount);
            if (amount == 0L) continue;
            if (nbtDataCache.get(id) instanceof CompoundTag data) nbtData.put(id, data);
        }
        tag.put("items", items);
        tag.put("nbtData", nbtData);
        var packet = new S2CInfinityChestStatePack(ChannelState.COMMON, tag);
        //? if forge {
        /*recipients.forEach(player -> NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet));
        *///?} else {
        recipients.forEach(player -> NetworkHandler.CHANNEL.sendTo(player, packet));
        //?}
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
        CompoundTag nbtData = new CompoundTag();

        storageItems.forEach((itemId, count) -> {
            items.putLong(itemId, count);

            // 发送NBT数据（如果是NBT物品）
            if (itemId.contains("#") && nbtDataCache.containsKey(itemId)) {
                Tag nbtTag = nbtDataCache.get(itemId);
                if (nbtTag instanceof CompoundTag compoundTag) {
                    nbtData.put(itemId, compoundTag);
                }
            }
        });

        CompoundTag data = new CompoundTag();
        data.put("items", items);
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
