package committee.nova.mods.avaritia.core.channel;

import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import net.minecraft.core.registries.BuiltInRegistries;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** A single server-owned Tesseract channel. */
public class ServerChannel extends Channel {
    private final StorageViewers<Change> viewers = new StorageViewers<>(this::sendUpdate,
            () -> ModConfig.CHANNEL_FAST_UPDATE_RATE.get());
    private final String generation;
    private boolean dirtyForSave;
    private boolean removed;
    private boolean loadComplete = true;

    public ServerChannel() {
        generation = "";
    }

    public ServerChannel(String name) {
        super.setName(name);
        dirtyForSave = true;
        generation = UUID.randomUUID().toString();
    }

    public ServerChannel(CompoundTag data) {
        initialize(data);
        generation = data.getString("generation");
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

    public final void initialize(CompoundTag data) {
        if (data.contains("name")) {
            super.setName(data.getString("name"));
        }
        loadComplete = true;
        storageItems.clear();
        loadComplete &= readEntries(data.getCompound("items"), storageItems, BuiltInRegistries.ITEM::containsKey);
        updateItemKeys();
        storageFluids.clear();
        loadComplete &= readEntries(data.getCompound("fluids"), storageFluids, BuiltInRegistries.FLUID::containsKey);
        updateFluidKeys();
        storageEnergies.clear();
        CompoundTag energies = data.getCompound("energies");
        energies.getAllKeys().forEach(id -> {
            long amount = energies.getLong(id);
            if (amount > 0) {
                storageEnergies.put(id, amount);
            }
        });
    }

    private static boolean readEntries(CompoundTag tag, java.util.Map<String, Long> target,
                                       java.util.function.Predicate<ResourceLocation> registryCheck) {
        boolean complete = true;
        for (String id : tag.getAllKeys()) {
            ResourceLocation location = ResourceLocation.tryParse(id);
            long amount = tag.getLong(id);
            if (amount <= 0) {
                continue;
            }
            if (location != null && registryCheck.test(location)) {
                target.put(id, amount);
            } else {
                complete = false;
            }
        }
        return complete;
    }

    public boolean isLoadComplete() {
        return loadComplete;
    }

    public void addListener(ServerPlayer player, AbstractContainerMenu menu) {
        if (!removed && viewers.add(player, menu)) {
            PacketDistributor.sendToPlayer(player, new S2CChannelStatePack(ChannelState.FULL, buildData()));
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
        recipients.forEach(player -> PacketDistributor.sendToPlayer(player, packet));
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
        CompoundTag data = new CompoundTag();
        data.putString("name", getName());
        data.put("items", writeEntries(storageItems));
        data.put("fluids", writeEntries(storageFluids));
        data.put("energies", writeEntries(storageEnergies));
        return data;
    }

    private static CompoundTag writeEntries(java.util.Map<String, Long> entries) {
        CompoundTag result = new CompoundTag();
        entries.forEach(result::putLong);
        return result;
    }

    public boolean isRemoved() {
        return removed;
    }

    public void setRemoved() {
        viewers.clear();
        removed = true;
    }
}
