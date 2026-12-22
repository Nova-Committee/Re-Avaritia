package committee.nova.mods.avaritia.common.block.craft;
//? if 26.4 {
import committee.nova.mods.avaritia.api.common.menu.MenuOpening;
//?}

import committee.nova.mods.avaritia.api.common.block.BaseTileEntityBlock;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.init.registry.enums.ModCraftTier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/2 7:38
 * Version: 1.0
 */
public class TierCraftTableBlock extends BaseTileEntityBlock {
    ModCraftTier tier;

    public TierCraftTableBlock(ModCraftTier tier, BlockBehaviour.Properties properties) {
        super(MapColor.METAL, tier.sound, tier.hardness, tier.resistance, true,properties);
        this.tier = tier;
    }

    public static boolean blockDropsEnabled(ServerLevel level) {
        return level.getGameRules().get(GameRules.BLOCK_DROPS);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       ItemStack tool, boolean willHarvest, FluidState fluid) {
        if (willHarvest && level instanceof ServerLevel server && blockDropsEnabled(server)
                && level.getBlockEntity(pos) instanceof TierCraftTile table) {
            table.setHarvesting(true);
            try {
                return super.onDestroyedByPlayer(state, level, pos, player, tool, willHarvest, fluid);
            } finally {
                table.setHarvesting(false);
            }
        }
        return super.onDestroyedByPlayer(state, level, pos, player, tool, willHarvest, fluid);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof TierCraftTile table) {
            table.packDrops(drops);
        }
        return drops;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return TierCraftTile.mayPlace(context) ? super.getStateForPlacement(context) : null;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!oldState.is(this)) updatePower(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                @Nullable Orientation orientation, boolean moving) {
        super.neighborChanged(state, level, pos, neighbor, orientation, moving);
        updatePower(level, pos);
    }

    private static void updatePower(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof TierCraftTile table) {
            table.updatePower(server);
        }
    }

    @Override
    public @NotNull InteractionResult useWithoutItem(@NotNull BlockState pState, Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult p_60508_) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            var tile = level.getBlockEntity(pos);
            if (tile instanceof TierCraftTile table) {
                //? if 26.4 {
                serverPlayer.openMenu(MenuOpening.at(table, pos));
                //?} else {
                /*serverPlayer.openMenu(table, pos);
                *///?}
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new TierCraftTile(pos, state);
    }

}
