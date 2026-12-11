package committee.nova.mods.avaritia.api.utils;

import committee.nova.mods.avaritia.util.BlockEntityUpdates;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class TileEntityUtils {
    public static void dispatchToNearbyPlayers(BlockEntity tile) {
        BlockEntityUpdates.enqueue(tile);
    }

    public static void dispatchToNearbyPlayers(Level level, int x, int y, int z) {
        if (level.isClientSide()) return;
        var tile = level.getBlockEntity(new BlockPos(x, y, z));
        if (tile != null) {
            dispatchToNearbyPlayers(tile);
        }
    }
}
