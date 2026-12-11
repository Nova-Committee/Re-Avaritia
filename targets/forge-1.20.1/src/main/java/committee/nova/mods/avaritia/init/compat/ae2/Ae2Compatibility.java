package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.storage.MEStorage;
import appeng.capabilities.Capabilities;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class Ae2Compatibility {
    private Ae2Compatibility() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, Ae2Compatibility::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity tile = event.getObject();
        if (tile instanceof TesseractTile || tile instanceof InfinityChestTile) {
            Provider provider = new Provider(tile);
            event.addCapability(Const.rl("ae2_storage"), provider);
            event.addListener(provider::invalidate);
        }
    }

    private static final class Provider implements ICapabilityProvider {
        private final BlockEntity tile;
        private final MEStorage storage;
        private LazyOptional<MEStorage> chestCapability = LazyOptional.empty();

        private Provider(BlockEntity tile) {
            this.tile = tile;
            storage = new AvaritiaMEStorage(tile);
        }

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
            if (capability != Capabilities.STORAGE || tile.isRemoved() || !(tile.getLevel() instanceof ServerLevel)) {
                return LazyOptional.empty();
            }
            if (tile instanceof TesseractTile terminal) {
                return terminal.channelStorageCapability(() -> storage).cast();
            }
            if (!chestCapability.isPresent()) chestCapability = LazyOptional.of(() -> storage);
            return chestCapability.cast();
        }

        private void invalidate() {
            if (tile instanceof TesseractTile terminal) terminal.invalidateChannelStorageCapability();
            else chestCapability.invalidate();
        }
    }
}
