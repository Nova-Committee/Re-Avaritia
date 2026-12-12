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
import committee.nova.mods.avaritia.core.chest.InfinityChestSavedData;
import committee.nova.mods.avaritia.core.chest.ServerChestHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** The capability can outlive the identity bound to its block entity. */
public final class AvaritiaMEStorage implements MEStorage {
    private final BlockEntity tile;

    AvaritiaMEStorage(BlockEntity tile) {
        this.tile = tile;
    }

    public @Nullable Object storageIdentity() {
        if (tile.isRemoved() || !(tile.getLevel() instanceof ServerLevel level)) return null;
        if (tile instanceof TesseractTile terminal) {
            var channel = terminal.peekChannel();
            return channel.isRemoved() ? null : channel;
        }
        if (tile instanceof InfinityChestTile chest && chest.getOwner() != null) {
            var backing = findChest(level, chest);
            // An uncreated owned chest has no entries, and a valid first insertion fits in full.
            if (backing == null) return chest;
            return backing.isRemoved() ? null : backing;
        }
        return null;
    }

    private static @Nullable ServerChestHandler findChest(ServerLevel level, InfinityChestTile chest) {
        var data = level.getServer().overworld().getDataStorage().get(InfinityChestSavedData.TYPE);
        return data == null ? null : data.get(chest.getOwner(), chest.getChannelID());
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
        if (amount <= 0 || tile.isRemoved() || !(tile.getLevel() instanceof ServerLevel level)) return 0L;
        if (tile instanceof TesseractTile terminal) {
            var channel = terminal.peekChannel();
            if (key instanceof AEItemKey item) return channel.transferItemDirect(item.toResource(), amount, simulate, extract);
            if (key instanceof AEFluidKey fluid) return channel.transferFluidDirect(fluid.toResource(), amount, simulate, extract);
        }
        if (tile instanceof InfinityChestTile chest && chest.getOwner() != null && key instanceof AEItemKey item) {
            var backing = findChest(level, chest);
            if (backing != null) return backing.transferDirect(item.toResource(), amount, simulate, extract);
            if (extract) return 0L;
            if (simulate) return amount;
            return chest.getChest().transferDirect(item.toResource(), amount, false, false);
        }
        return 0L;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        if (tile.isRemoved() || !(tile.getLevel() instanceof ServerLevel level)) return;
        if (tile instanceof TesseractTile terminal) {
            var channel = terminal.peekChannel();
            if (!channel.isRemoved()) {
                channel.forEachItem((resource, amount) -> out.add(AEItemKey.of(resource), amount));
                channel.forEachFluid((resource, amount) -> out.add(AEFluidKey.of(resource), amount));
            }
        } else if (tile instanceof InfinityChestTile chest && chest.getOwner() != null) {
            var backing = findChest(level, chest);
            if (backing != null && !backing.isRemoved()) {
                backing.forEachItem((resource, amount) -> out.add(AEItemKey.of(resource), amount));
            }
        }
    }

    @Override
    public Component getDescription() {
        return tile.getBlockState().getBlock().getName();
    }
}
