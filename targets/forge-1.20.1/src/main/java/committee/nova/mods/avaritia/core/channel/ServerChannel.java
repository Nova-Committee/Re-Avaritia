package committee.nova.mods.avaritia.core.channel;

import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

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
    private final Set<LazyOptional<?>> terminalCapabilities = Collections.newSetFromMap(new WeakHashMap<>());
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
        generation = dat.getString("generation");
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
        if (dat.contains("name")) super.setName(dat.getString("name"));
        storageItems.clear();
        if (dat.contains("items")) {
            CompoundTag items = dat.getCompound("items");
            items.getAllKeys().forEach(itemId -> {
                if (items.getLong(itemId) > 0 && ForgeRegistries.ITEMS.containsKey(new ResourceLocation(itemId))) {
                    storageItems.put(itemId, items.getLong(itemId));
                }
            });
            updateItemKeys();
        }
        storageFluids.clear();
        if (dat.contains("fluids")) {
            CompoundTag fluids = dat.getCompound("fluids");
            fluids.getAllKeys().forEach(fluidId -> {
                if (fluids.getLong(fluidId) > 0 && ForgeRegistries.FLUIDS.containsKey(new ResourceLocation(fluidId))) {
                    storageFluids.put(fluidId, fluids.getLong(fluidId));
                }
            });
            updateFluidKeys();
        }
        storageEnergies.clear();
        if (dat.contains("energies")) {
            CompoundTag energies = dat.getCompound("energies");
            energies.getAllKeys().forEach(energy -> {
                if (energies.getLong(energy) > 0) {
                    storageEnergies.put(energy, energies.getLong(energy));
                }
            });
        }
    }

    public void addListener(ServerPlayer player, AbstractContainerMenu menu) {
        if (!removed && viewers.add(player, menu)) {
            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelStatePack(ChannelState.FULL, buildData()));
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
        recipients.forEach(player -> NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet));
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

    public void attachTerminalCapability(LazyOptional<?> capability) {
        terminalCapabilities.add(capability);
        capability.addListener(terminalCapabilities::remove);
    }

    public void setRemoved() {
        viewers.clear();
        this.removed = true;
        // A pipe can hold a resolved capability without asking its terminal again.
        for (var capability : List.copyOf(terminalCapabilities)) capability.invalidate();
    }
}
