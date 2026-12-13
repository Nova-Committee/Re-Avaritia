package committee.nova.mods.avaritia.common.dimension;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.storage.WorldData;
import net.minecraftforge.network.NetworkHooks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InfinityRingInitialPlatformTest {
    private static final BlockPos FEET = new BlockPos(0, -60, 0);
    private final ServerLevel level = mock(ServerLevel.class);
    private final Player player = mock(Player.class);
    private final InfinityRingSpawnPoint point = mock(InfinityRingSpawnPoint.class);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        try (var ignored = mockStatic(NetworkHooks.class)) {
            Bootstrap.bootStrap();
        }
    }

    @Test
    void leavesAnAlreadySafeEntranceUntouched() {
        when(point.isSafe(level, player, true)).thenReturn(true);

        assertTrue(InfinityRingInitialPlatform.prepare(level, player, point));
        verify(level, never()).setBlock(any(), any(), eq(3));
    }

    @Test
    void loadsAllPlatformChunksPlacesFloorClearsBodyAndRechecksSafety() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        blocks.put(FEET, Blocks.WATER.defaultBlockState());
        blocks.put(FEET.above(), Blocks.STONE.defaultBlockState());
        when(point.x()).thenReturn(0.5);
        when(point.y()).thenReturn(-60.0);
        when(point.z()).thenReturn(0.5);
        when(level.getWorldBorder()).thenReturn(new WorldBorder());
        doAnswer(call -> {
            BlockPos pos = call.getArgument(0);
            blocks.put(pos.immutable(), call.getArgument(1));
            return true;
        }).when(level).setBlock(any(), any(), eq(3));
        when(level.getBlockState(any())).thenAnswer(call -> blocks.get(call.getArgument(0)));
        when(point.isSafe(level, player, true)).thenAnswer(call ->
                blocks.get(FEET.below()) == Blocks.OBSIDIAN.defaultBlockState()
                        && blocks.get(FEET) == Blocks.AIR.defaultBlockState()
                        && blocks.get(FEET.above()) == Blocks.AIR.defaultBlockState());

        assertTrue(InfinityRingInitialPlatform.prepare(level, player, point));
        assertEquals(27, blocks.size());
        for (int x : new int[]{-1, 1}) {
            for (int z : new int[]{-1, 1}) {
                verify(level).getChunkAt(FEET.offset(x, 0, z));
                assertSame(Blocks.OBSIDIAN.defaultBlockState(), blocks.get(FEET.offset(x, -1, z)));
                assertSame(Blocks.AIR.defaultBlockState(), blocks.get(FEET.offset(x, 1, z)));
            }
        }
    }

    @Test
    void reportsFailureWhenTheWorldDoesNotAcceptPlatformBlocks() {
        when(level.getWorldBorder()).thenReturn(new WorldBorder());
        when(level.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());

        assertFalse(InfinityRingInitialPlatform.prepare(level, player, point));
        verify(level, times(9)).setBlock(any(BlockPos.class), eq(Blocks.OBSIDIAN.defaultBlockState()), eq(3));
    }

    @Test
    void neverWritesInADebugDimension() {
        MinecraftServer server = mock(MinecraftServer.class);
        WorldData worldData = mock(WorldData.class);
        when(level.getServer()).thenReturn(server);
        when(server.getWorldData()).thenReturn(worldData);
        when(worldData.isDebugWorld()).thenReturn(true);

        assertFalse(InfinityRingInitialPlatform.prepare(level, player, point));
        verify(level, never()).setBlock(any(), any(), eq(3));
    }
}
