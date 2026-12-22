package committee.nova.mods.avaritia.common.block.misc;

import committee.nova.mods.avaritia.api.common.block.BaseBlock;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
//? if 26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.util.TriState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2024/11/5 00:55
 * @Description:
 */
public class SoulFarmLandBlock extends BaseBlock {
    protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 15.0D, 16.0D);

    public SoulFarmLandBlock() {
        super(ModBlocks.properties()
                .mapColor(MapColor.COLOR_BROWN)
                .strength(0.6F)
                .randomTicks()
                //? if 26.4 {
                .sound(BlockSoundSets.SOUL_SOIL));
                //?} else {
                /*.sound(SoundType.SOUL_SOIL));
                *///?}
    }

    @Override
    protected @NotNull BlockState updateShape(@NotNull BlockState pState, @NotNull LevelReader pLevel, @NotNull ScheduledTickAccess scheduledTickAccess, @NotNull BlockPos pCurrentPos, @NotNull Direction pFacing, @NotNull BlockPos pFacingPos, @NotNull BlockState pFacingState, @NotNull RandomSource random) {
        if (pFacing == Direction.UP && !pState.canSurvive(pLevel, pCurrentPos)) {
            scheduledTickAccess.scheduleTick(pCurrentPos, this, 1);
        }

        return super.updateShape(pState, pLevel, scheduledTickAccess, pCurrentPos, pFacing, pFacingPos, pFacingState, random);
    }

    @Override
    public boolean useShapeForLightOcclusion(@NotNull BlockState pState) {
        return true;
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState pState, @NotNull BlockGetter pLevel, @NotNull BlockPos pPos, @NotNull CollisionContext pContext) {
        return SHAPE;
    }

    // 26.3 起锄头开垦由数据驱动（BlockTransformers.HOE / neoforge:transformable 数据映射），
    // ItemAbilities.HOE_TILL 与 getToolModifiedState 锄头分支已移除。
    // 如需保留"开垦保持为 soul_farmland"的行为，请通过 Transformable 数据映射表达。


    @Override
    public @NotNull TriState canSustainPlant(@NotNull BlockState state, @NotNull BlockGetter world, @NotNull BlockPos pos, @NotNull Direction facing, BlockState plantable) {
        return TriState.TRUE;
    }


    @Override
    public void randomTick(@NotNull BlockState state, ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource rand) {
        if (!level.isClientSide()) {
            BlockPos abovePos = pos.above();
            BlockState aboveState = level.getBlockState(abovePos);
            Block aboveBlock = aboveState.getBlock();

            if (aboveBlock instanceof TallFlowerBlock) {
                return;
            }

            if (ModConfig.growthSoulFarmland.get() == 0.0) {
                return;
            }

            if (aboveBlock instanceof SugarCaneBlock || level.getBlockState(pos.above(2)).getBlock() instanceof SugarCaneBlock
                    && rand.nextFloat() <= ModConfig.growthSoulFarmland.get()
            ){
                if (aboveState.getValue(SugarCaneBlock.AGE) < 11) {
                    level.setBlock(abovePos, aboveState.setValue(SugarCaneBlock.AGE, aboveState.getValue(SugarCaneBlock.AGE) + 5), 4);
                }
            }


            if (aboveBlock instanceof BonemealableBlock growable
                    && rand.nextFloat() <= ModConfig.growthSoulFarmland.get()
            ) {
                if (growable.isValidBonemealTarget(level, pos.above(), aboveState, BonemealSource.MOB)) {
                    growable.performBonemeal(level, rand, pos.above(), aboveState, BonemealSource.MOB);
                    level.levelEvent(2005, pos.above(), 0);
                }
            }
        }
    }
}
