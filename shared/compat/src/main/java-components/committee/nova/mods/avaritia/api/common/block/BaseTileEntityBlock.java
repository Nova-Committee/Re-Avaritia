package committee.nova.mods.avaritia.api.common.block;
//? if fabric {
/*import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
*///?}

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
//? if fabric {
/*import net.minecraft.world.level.block.sounds.BlockSoundSets;
*///?} else {
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
//?}
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/2 15:06
 * Version: 1.0
 */
public abstract class BaseTileEntityBlock extends BaseBlock implements EntityBlock {
    public BaseTileEntityBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public BaseTileEntityBlock(Function<Properties, Properties> properties) {
        super(properties);
    }

    public BaseTileEntityBlock(MapColor color, ResourceKey<BlockSoundSet> sound, float hardness, float resistance) {
        super(color, sound, hardness, resistance);
    }

    public BaseTileEntityBlock(ResourceKey<BlockSoundSet> sound, float hardness, float resistance) {
        super(sound, hardness, resistance);
    }

    public BaseTileEntityBlock(MapColor color, ResourceKey<BlockSoundSet> sound, float hardness, float resistance, boolean tool) {
        super(color, sound, hardness, resistance, tool);
    }

    public BaseTileEntityBlock(ResourceKey<BlockSoundSet> sound, float hardness, float resistance, boolean tool) {
        super(sound, hardness, resistance, tool);
    }

    //? if fabric {
    /*public BaseTileEntityBlock(MapColor metal, ResourceKey<BlockSoundSet> sound, int hardness, int resistance, boolean b, Properties properties) {
        super(metal,sound, hardness, resistance, b, properties);
    *///?} else {
    public BaseTileEntityBlock(MapColor color, ResourceKey<BlockSoundSet> sound, int hardness, int resistance, boolean tool, Properties properties) {
        super(color, sound, hardness, resistance, tool, properties);
    //?}
    }

    @SuppressWarnings("unchecked")
    protected static <E extends BlockEntity, A extends BlockEntity> BlockEntityTicker<A> createTicker(BlockEntityType<A> typeA, BlockEntityType<E> typeB, BlockEntityTicker<? super E> ticker) {
        return typeA == typeB ? (BlockEntityTicker<A>) ticker : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide()
                ? this.getClientTicker(level, state, type)
                : this.getServerTicker(level, state, type);
    }

    protected <T extends BlockEntity> BlockEntityTicker<T> getClientTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return null;
    }

    protected <T extends BlockEntity> BlockEntityTicker<T> getServerTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return null;
    }
}
