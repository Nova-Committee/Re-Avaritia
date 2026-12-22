package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import committee.nova.mods.avaritia.util.StorageViewers;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** 服务端持久化无限箱通道。 */
public class ServerChestHandler extends ChestHandler {
    private Runnable dirtyCallback = () -> { };
    private final StorageViewers<ItemResource> viewers = new StorageViewers<>(this::sendUpdate);
    private boolean removed;

    public ServerChestHandler() {
    }

    public ServerChestHandler(Collection<StoredItem> storedItems) {
        super(storedItems);
    }

    void attachDirtyCallback(Runnable callback) {
        dirtyCallback = callback == null ? () -> { } : callback;
    }

    public void setRemoved() {
        removed = true;
        viewers.clear();
    }

    public void addListener(ServerPlayer player, AbstractContainerMenu menu) {
        if (!removed && viewers.add(player, menu)) sendFull(player);
    }

    public void removeListener(ServerPlayer player, AbstractContainerMenu menu) {
        viewers.remove(player, menu);
    }

    public StorageViewers.ManualUpdate manualUpdate() {
        return viewers.manualUpdate();
    }

    @Override
    public boolean isRemoved() {
        return removed;
    }

    @Override
    protected void onStorageCommitted(Snapshot originalState) {
        if (removed) return;
        dirtyCallback.run();
        if (viewers.hasViewers()) collectChangedKeys(originalState.items(), viewers::changed);
    }
    //? if 26.1.2 {
    /*@Override
    protected void onDirectItemChange(ItemResource resource) {
        dirtyCallback.run();
        viewers.changed(resource);
    }
    *///?}

    private void sendUpdate(List<ServerPlayer> recipients, Set<ItemResource> changes) {
        recipients.forEach(player -> {
            if (player.containerMenu instanceof InfinityChestMenu menu) menu.refreshStorage(this);
        });
        List<StoredItem> changed = new ArrayList<>();
        List<ItemResource> deleted = new ArrayList<>();
        for (ItemResource resource : changes) {
            long amount = amount(resource);
            if (amount == 0L) deleted.add(resource);
            else changed.add(new StoredItem(resource, amount));
            if (changed.size() + deleted.size() == S2CInfinityChestStatePacket.PAGE_SIZE) {
                sendDelta(recipients, changed, deleted);
                changed = new ArrayList<>();
                deleted = new ArrayList<>();
            }
        }
        if (!changed.isEmpty() || !deleted.isEmpty()) sendDelta(recipients, changed, deleted);
    }

    private void sendDelta(List<ServerPlayer> recipients, List<StoredItem> changed, List<ItemResource> deleted) {
        var packet = S2CInfinityChestStatePacket.incremental(changed, deleted);
        recipients.forEach(player -> PacketDistributor.sendToPlayer(player, packet));
    }

    private void sendFull(ServerPlayer player) {
        List<StoredItem> all = entries();
        List<List<StoredItem>> pages = ChestSyncPages.partition(all, S2CInfinityChestStatePacket.PAGE_SIZE);
        for (int index = 0; index < pages.size(); index++) {
            PacketDistributor.sendToPlayer(player, S2CInfinityChestStatePacket.fullPage(
                    pages.get(index), index == 0, index == pages.size() - 1));
        }
    }

    /** 保留独立文件读取接口，任何条目失败均不返回部分结果。 */
    public static Optional<List<StoredItem>> readLegacyData(MinecraftServer server, CompoundTag data) {
        try {
            return Optional.of(LegacyChestReader.read(server, data));
        } catch (RuntimeException cause) {
            Const.LOGGER.error("Cannot decode legacy infinity chest", cause);
            return Optional.empty();
        }
    }
}
