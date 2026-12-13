package committee.nova.mods.avaritia.core.channel;

import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2025/2/28 03:13
 * @Description:
 */
public class ServerChannel extends Channel {

    private final StorageViewers<Change> viewers = new StorageViewers<>(this::sendUpdate,
            () -> ModConfig.CHANNEL_FAST_UPDATE_RATE.get());
    private final String generation;
    private boolean dirtyForSave;
    private boolean removed = false;


    public ServerChannel() {
        generation = "";
    }

    public ServerChannel(String name) {
        super.setName(name);
        dirtyForSave = true;
        generation = UUID.randomUUID().toString();
    }

    public ServerChannel(CompoundTag dat) {
        initialize(dat);
        generation = dat.getStringOr("generation", "");
    }

    public String generation() {
        return generation;
    }

    CompoundTag saveData() {
        CompoundTag data = buildData();
        if (!generation.isEmpty()) data.putString("generation", generation);
        return data;
    }

    @Override
    public void onItemChanged(String itemId, boolean listChanged) {
        super.onItemChanged(itemId, listChanged);
        dirtyForSave = true;
        if (viewers.hasViewers()) viewers.changed(new Change(Kind.ITEM, itemId));
    }

    @Override
    public void onFluidChanged(String fluidId, boolean listChanged) {
        super.onFluidChanged(fluidId, listChanged);
        dirtyForSave = true;
        if (viewers.hasViewers()) viewers.changed(new Change(Kind.FLUID, fluidId));
    }

    @Override
    public void onEnergyChanged(String energyId, boolean listChanged) {
        dirtyForSave = true;
        if (viewers.hasViewers()) viewers.changed(new Change(Kind.ENERGY, energyId));
    }

    public void initialize(CompoundTag dat) {
        if (dat.contains("name")) super.setName(dat.getStringOr("name", ""));
        storageItems.clear();
        if (dat.contains("items")) {
            CompoundTag items = dat.getCompoundOrEmpty("items");
            items.keySet().forEach(itemId -> {
                long count = items.getLongOr(itemId, 0L);
                if (count > 0 && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(Identifier.parse(itemId))) {
                    storageItems.put(itemId, count);
                }
            });
            updateItemKeys();
        }
        storageFluids.clear();
        if (dat.contains("fluids")) {
            CompoundTag fluids = dat.getCompoundOrEmpty("fluids");
            fluids.keySet().forEach(fluidId -> {
                long count = fluids.getLongOr(fluidId, 0L);
                if (count > 0 && net.minecraft.core.registries.BuiltInRegistries.FLUID.containsKey(Identifier.parse(fluidId))) {
                    storageFluids.put(fluidId, count);
                }
            });
            updateFluidKeys();
        }
        storageEnergies.clear();
        if (dat.contains("energies")) {
            CompoundTag energies = dat.getCompoundOrEmpty("energies");
            energies.keySet().forEach(energy -> {
                long count = energies.getLongOr(energy, 0L);
                if (count > 0 && energy.equals("avaritia:forge_energy")) {
                    storageEnergies.put(energy, count);
                }
            });
        }
    }

    public void addListener(ServerPlayer player, AbstractContainerMenu menu) {
        if (!removed && viewers.add(player, menu)) {
            NetworkHandler.CHANNEL.sendTo(player, new S2CChannelStatePack(ChannelState.FULL, buildData()));
        }
    }

    public void removeListener(ServerPlayer player, AbstractContainerMenu menu) {
        viewers.remove(player, menu);
    }

    public StorageViewers.ManualUpdate manualUpdate() {
        return viewers.manualUpdate();
    }

    private void sendUpdate(List<ServerPlayer> recipients, Set<Change> changes) {
        CompoundTag tag = new CompoundTag();
        CompoundTag items = new CompoundTag();
        CompoundTag fluids = new CompoundTag();
        CompoundTag energies = new CompoundTag();
        for (Change change : changes) {
            String id = change.id();
            switch (change.kind()) {
                case ITEM -> items.putLong(id, storageItems.getOrDefault(id, 0L));
                case FLUID -> fluids.putLong(id, storageFluids.getOrDefault(id, 0L));
                case ENERGY -> energies.putLong(id, storageEnergies.getOrDefault(id, 0L));
                case NAME -> tag.putString("name", getName());
            }
        }
        tag.put("items", items);
        tag.put("fluids", fluids);
        tag.put("energies", energies);
        var packet = new S2CChannelStatePack(ChannelState.COMMON, tag);
        recipients.forEach(player -> NetworkHandler.CHANNEL.sendTo(player, packet));
    }

    boolean isDirtyForSave() {
        return dirtyForSave;
    }

    void markSaved() {
        dirtyForSave = false;
    }

    @Override
    public void setName(String channelName) {
        String previous = getName();
        super.setName(channelName);
        if (!getName().equals(previous)) {
            dirtyForSave = true;
            viewers.changed(new Change(Kind.NAME, ""));
        }
    }

    private enum Kind { ITEM, FLUID, ENERGY, NAME }

    private record Change(Kind kind, String id) {}

    public CompoundTag buildData() {
        CompoundTag items = new CompoundTag();
        storageItems.forEach(items::putLong);
        CompoundTag fluids = new CompoundTag();
        storageFluids.forEach(fluids::putLong);
        CompoundTag energies = new CompoundTag();
        storageEnergies.forEach(energies::putLong);
        CompoundTag data = new CompoundTag();
        data.putString("name", getName());
        data.put("items", items);
        data.put("fluids", fluids);
        data.put("energies", energies);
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
