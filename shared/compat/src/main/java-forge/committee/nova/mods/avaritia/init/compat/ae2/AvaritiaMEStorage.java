package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ServerChannel;
import committee.nova.mods.avaritia.core.chest.ServerChestHandler;
import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;

import java.util.HashMap;
import java.util.Map;

/** A storage bus can keep this view while the tile's backing storage changes. */
public final class AvaritiaMEStorage implements MEStorage {
    private final BlockEntity tile;
    private final Ae2Keys keys = new Ae2Keys();
    private final Map<String, AEItemKey> itemKeys = new HashMap<>();
    private final Map<String, AEFluidKey> fluidKeys = new HashMap<>();
    private Object cachedStorage;

    AvaritiaMEStorage(BlockEntity tile) {
        this.tile = tile;
    }

    /** The server-owned storage object is the identity shared by all of its terminals. */
    public Object storageIdentity() {
        if (tile.isRemoved() || !(tile.getLevel() instanceof ServerLevel)) return null;
        if (tile instanceof TesseractTile terminal) {
            ServerChannel channel = terminal.getChannel();
            return channel.isRemoved() ? null : channel;
        }
        if (tile instanceof InfinityChestTile chest && chest.getOwner() != null) {
            ServerChestHandler storage = Ae2Keys.storage(chest);
            return storage.isRemoved() ? null : storage;
        }
        return null;
    }

    @Override
    public Component getDescription() {
        return tile.getBlockState().getBlock().getName();
    }

    @Override
    public long insert(AEKey key, long amount, Actionable mode, IActionSource source) {
        return transfer(key, amount, mode.isSimulate(), false);
    }

    @Override
    public long extract(AEKey key, long amount, Actionable mode, IActionSource source) {
        return transfer(key, amount, mode.isSimulate(), true);
    }

    private long transfer(AEKey key, long amount, boolean simulate, boolean extract) {
        if (amount <= 0) return 0L;
        Object storage = storageIdentity();
        if (storage instanceof ServerChestHandler chest && key instanceof AEItemKey item && Ae2Keys.acceptsChestItem(item)) {
            //? if forge {
            var template = item.toStack();
            if (!java.util.Objects.equals(item.getTag(), template.hasTag() ? template.getTag() : null)) return 0L;
            //?} else {
            /*var template = item.getReadOnlyStack();
            *///?}
            return extract ? chest.extractItem(template, amount, simulate) : chest.insertItem(template, amount, simulate);
        }
        if (storage instanceof ServerChannel channel) {
            if (key instanceof AEItemKey item && Ae2Keys.isPlainItem(item)) {
                String id = item.getId().toString();
                return extract ? channel.extractItem(id, amount, simulate) : channel.insertItem(id, amount, simulate);
            }
            if (key instanceof AEFluidKey fluid && Ae2Keys.isPlainFluid(fluid)) {
                String id = fluid.getId().toString();
                return extract ? channel.extractFluid(id, amount, simulate) : channel.insertFluid(id, amount, simulate);
            }
        }
        return 0L;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        Object storage = storageIdentity();
        if (storage != cachedStorage) {
            cachedStorage = storage;
            keys.clear();
            itemKeys.clear();
            fluidKeys.clear();
        }
        if (storage instanceof ServerChestHandler chest) {
            keys.addChestStacks(chest, out);
        } else if (storage instanceof ServerChannel channel) {
            itemKeys.keySet().retainAll(channel.storageItems.keySet());
            fluidKeys.keySet().retainAll(channel.storageFluids.keySet());
            channel.storageItems.forEach((id, amount) -> {
                var key = itemKeys.computeIfAbsent(id, AvaritiaMEStorage::itemKey);
                if (key != null && amount > 0) out.add(key, amount);
            });
            channel.storageFluids.forEach((id, amount) -> {
                var key = fluidKeys.computeIfAbsent(id, AvaritiaMEStorage::fluidKey);
                if (key != null && amount > 0) out.add(key, amount);
            });
        }
    }

    private static AEItemKey itemKey(String id) {
        var item = StorageUtils.getItem(id);
        return item == Items.AIR ? null : AEItemKey.of(item);
    }

    private static AEFluidKey fluidKey(String id) {
        var fluid = StorageUtils.getFluid(id);
        return fluid == Fluids.EMPTY ? null : AEFluidKey.of(fluid);
    }
}
