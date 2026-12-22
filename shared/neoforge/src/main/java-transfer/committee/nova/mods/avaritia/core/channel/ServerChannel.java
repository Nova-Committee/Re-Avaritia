package committee.nova.mods.avaritia.core.channel;

import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Server-owned channel with persistence and viewer synchronization hooks. */
public class ServerChannel extends Channel {
    private static final int SYNC_PAGE_SIZE = 512;
    private enum Metadata { CHANNEL }
    private final StorageViewers<Object> viewers = new StorageViewers<>(this::sendUpdate);
    private Runnable dirtyCallback = () -> { };
    private final String generation;
    private boolean removed;

    public ServerChannel() {
        generation = "";
    }

    public ServerChannel(Data data, String generation) {
        super(data);
        this.generation = generation;
    }

    ServerChannel(StoredChannel stored) {
        super(stored.data(), stored.extraEnergies());
        this.generation = stored.generation();
    }

    public String generation() {
        return generation;
    }

    void attachDirtyCallback(Runnable callback) {
        dirtyCallback = callback == null ? () -> { } : callback;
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

    public void setRemoved() {
        removed = true;
        viewers.clear();
    }

    @Override
    public boolean isRemoved() {
        return removed;
    }

    @Override
    protected void onStorageCommitted(Snapshot originalState) {
        if (removed) return;
        dirtyCallback.run();
        if (!viewers.hasViewers()) return;
        collectChangedKeys(originalState, viewers::changed);
        if (originalState.energy() != energyAmount()) viewers.changed(Metadata.CHANNEL);
    }

    @Override
    //? if 26.1.2 {
    /*protected void onDirectResourceChange(Object resource) {
        dirtyCallback.run();
        viewers.changed(resource);
    }

    @Override
    *///?}
    protected void onMetadataChanged() {
        if (removed) return;
        dirtyCallback.run();
        viewers.changed(Metadata.CHANNEL);
    }

    private void sendUpdate(List<ServerPlayer> recipients, Set<Object> changes) {
        recipients.forEach(player -> {
            if (player.containerMenu instanceof TesseractMenu menu) menu.refreshStorage(this);
        });
        List<ItemEntry> changedItems = new ArrayList<>();
        List<FluidEntry> changedFluids = new ArrayList<>();
        for (Object change : changes) {
            if (change instanceof ItemResource item) changedItems.add(new ItemEntry(item, itemAmount(item)));
            if (change instanceof FluidResource fluid) changedFluids.add(new FluidEntry(fluid, fluidAmount(fluid)));
        }
        if (changedItems.size() + changedFluids.size() > SYNC_PAGE_SIZE) {
            sendFullToListeners(recipients);
        } else {
            var packet = S2CChannelStatePack.delta(new Data(getName(), changedItems, changedFluids, energyAmount()));
            recipients.forEach(player -> PacketDistributor.sendToPlayer(player, packet));
        }
    }

    private void sendFullToListeners(List<ServerPlayer> recipients) {
        Data snapshot = data();
        recipients.forEach(player -> sendFull(player, snapshot));
    }

    private void sendFull(ServerPlayer player) {
        sendFull(player, data());
    }

    private void sendFull(ServerPlayer player, Data snapshot) {
        List<ItemEntry> items = snapshot.items();
        List<FluidEntry> fluids = snapshot.fluids();
        int itemIndex = 0;
        int fluidIndex = 0;
        boolean first = true;
        while (itemIndex < items.size() || fluidIndex < fluids.size() || first) {
            List<ItemEntry> itemPage = new ArrayList<>();
            List<FluidEntry> fluidPage = new ArrayList<>();
            int remaining = SYNC_PAGE_SIZE;
            while (itemIndex < items.size() && remaining-- > 0) itemPage.add(items.get(itemIndex++));
            while (fluidIndex < fluids.size() && remaining-- > 0) fluidPage.add(fluids.get(fluidIndex++));
            PacketDistributor.sendToPlayer(player, new S2CChannelStatePack(
                    first ? committee.nova.mods.avaritia.common.net.channel.ChannelState.FULL_START
                            : committee.nova.mods.avaritia.common.net.channel.ChannelState.FULL_PAGE,
                    new Data(snapshot.name(), itemPage, fluidPage, snapshot.energy())));
            first = false;
        }
        PacketDistributor.sendToPlayer(player, new S2CChannelStatePack(
                committee.nova.mods.avaritia.common.net.channel.ChannelState.FULL_END,
                new Data(snapshot.name(), List.of(), List.of(), snapshot.energy())));
    }

}
