package committee.nova.mods.avaritia.common.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Prepares the default entrance while a personal dimension is being created. */
final class InfinityRingInitialPlatform {
    private InfinityRingInitialPlatform() {
    }

    static boolean prepare(ServerLevel level, Player player, InfinityRingSpawnPoint point) {
        if (point.isSafe(level, player, true)) {
            return true;
        }
        if (level.getServer() != null && level.getServer().getWorldData().isDebugWorld()) {
            return false;
        }

        BlockPos feet = BlockPos.containing(point.x(), point.y(), point.z());
        BlockPos min = feet.offset(-1, -1, -1);
        BlockPos max = feet.offset(1, 1, 1);
        if (level.isOutsideBuildHeight(min) || level.isOutsideBuildHeight(max)
                || !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max)) {
            return false;
        }

        // At a chunk corner the platform can touch four chunks. Load them before writing any blocks.
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                level.getChunkAt(feet.offset(x, 0, z));
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            level.setBlock(pos, platformState(pos, feet), 3);
        }
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (level.getBlockState(pos) != platformState(pos, feet)) {
                return false;
            }
        }
        return point.isSafe(level, player, true);
    }

    private static BlockState platformState(BlockPos pos, BlockPos feet) {
        return pos.getY() < feet.getY() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }
}
