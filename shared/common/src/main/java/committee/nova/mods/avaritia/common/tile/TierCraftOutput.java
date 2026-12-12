package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import java.util.List;

/** A handler that rejects an item on this face must never be bypassed via Container. */
final class TierCraftOutput {
    private static final List<Direction> SIDES = List.of(Direction.UP, Direction.DOWN, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST);
    private static final List<Direction> DROPS = List.of(Direction.UP, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST, Direction.DOWN);

    private TierCraftOutput() {}

    static ItemStack send(ServerLevel level, BlockPos pos, ItemStack stack) {
        for (var side : SIDES) {
            var target = pos.relative(side);
            if (!level.isInWorldBounds(target) || !level.isLoaded(target)) continue;
            var face = side.getOpposite();
            var remainder = TierCraftTransfer.insert(level, target, face, stack);
            if (remainder != null) {
                stack = remainder;
            } else if (level.getBlockEntity(target) instanceof Container container) {
                stack = HopperBlockEntity.addItem(null, container, stack, face);
            }
            if (stack.isEmpty()) return ItemStack.EMPTY;
        }

        for (var side : DROPS) {
            var drop = pos.relative(side);
            if (!level.isInWorldBounds(drop) || !level.isLoaded(drop) || !level.isEmptyBlock(drop)) continue;
            var below = level.getBlockState(drop.below());
            if (!below.getFluidState().isEmpty() || below.is(Blocks.FIRE) || below.is(Blocks.SOUL_FIRE)
                    || below.is(Blocks.CACTUS) || below.is(Blocks.CAMPFIRE) || below.is(Blocks.SOUL_CAMPFIRE)) continue;
            var item = new ItemEntity(level, drop.getX() + 0.5, drop.getY() + 0.25, drop.getZ() + 0.5, stack.copy());
            item.setDeltaMovement(0, 0, 0);
            item.setDefaultPickUpDelay();
            return level.addFreshEntity(item) ? ItemStack.EMPTY : stack;
        }
        return stack;
    }
}
