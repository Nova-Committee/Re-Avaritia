package committee.nova.mods.avaritia.api.common.tile;

import committee.nova.mods.avaritia.api.util.TileEntityUtils;
import net.minecraft.core.BlockPos;
//? if 26.3 {
/*import net.minecraft.core.HolderLookup;
*///?} else if 26.4 {
/*import net.minecraft.core.HolderGetter;
*///?}
import net.minecraft.nbt.CompoundTag;
//? if >=26.3 {
import net.minecraft.network.chat.Component;
//?}
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 14:00
 * Version: 1.0
 */
public abstract class BaseTileEntity extends BlockEntity implements MenuProvider {
    private boolean isChanged = false;

    public BaseTileEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this, BlockEntity::saveWithFullMetadata);
    }

    @Override
    //? if 26.3 {
    /*public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider provider) {
        return this.saveWithFullMetadata(provider);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    *///?} else if 26.4 {
    /*public @NotNull CompoundTag getUpdateTag(HolderGetter.@NotNull Provider provider) {
        return this.saveWithFullMetadata(provider);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    *///?} else {
    public @NotNull CompoundTag getUpdateTag() {
        return this.saveWithFullMetadata();
    //?}
    }

    @Override
    public void setChanged() {
        super.setChanged();
        this.isChanged = true;
    }

    public void setChangedFast() {
        if (this.level != null) {
            this.level.blockEntityChanged(this.getBlockPos());
            this.isChanged = true;
        }
    }

    public void setChangedAndDispatch() {
        this.setChanged();
        TileEntityUtils.dispatchToNearbyPlayers(this);
        this.isChanged = false;
    }

    public void dispatchIfChanged() {
        if (this.isChanged) {
            TileEntityUtils.dispatchToNearbyPlayers(this);
            this.isChanged = false;
        }
    }
}
