package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.common.entity.AcceleratorDisplayEntity;
import committee.nova.mods.avaritia.common.item.misc.InfinityClockItem;
import committee.nova.mods.avaritia.util.ToolUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * @author cnlimiter
 */
@EventBusSubscriber
public class InfinityClockHandler {
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        // 服务器启动完成后加载加速数据
        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld != null) {
            InfinityClockItem.loadAcceleratedBlocksFromSavedData(overworld);
        }
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            InfinityClockItem.saveAcceleratedBlocksToSavedData(level);
        }
    }

    @SubscribeEvent
    public static void onServerTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.tickRateManager().runsNormally()) return;
        Map<BlockPos, Integer> map = InfinityClockItem.acceleratedBlocks.get(level.dimension());
        if (map == null || map.isEmpty()) return;

        Iterator<Map.Entry<BlockPos, Integer>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Integer> entry = it.next();
            BlockPos pos = entry.getKey();
            int times = entry.getValue();


            if (times == 1) {
                it.remove();
                removeDisplayEntity(level, pos);
                continue;
            }

            if (!level.isLoaded(pos)) {
                // 不要移除未加载的方块，它们可能在其他区块中
                continue;
            }

            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();


            if (block instanceof BonemealableBlock growable) {
                RandomSource random = level.getRandom();
                for (int i = 0; i < times; i++) {
                    if (!growable.isValidBonemealTarget(level, pos, state)) break;
                    if (growable.isBonemealSuccess(level, random, pos, state)) {
                        try {
                            growable.performBonemeal(level, random, pos, state);
                        } catch (Exception e) {
                            e.printStackTrace();
                            break;
                        }
                        state = level.getBlockState(pos);
                    }
                }

                // 添加粒子效果
                if (level.getGameTime() % 5 == 0) {
                    addCropParticles(level, pos);
                }
                continue;
            }


            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                ToolUtils.accelerateBlockEntity(level, pos, be, times);
            } else {
                // 只有当方块实体不存在时才移除加速
                it.remove();
                removeDisplayEntity(level, pos);
            }

            // 更新实体显示
            AcceleratorDisplayEntity entity = InfinityClockItem.displayEntities.getOrDefault(level.dimension(), new HashMap<>()).get(pos);
            if (entity != null) {
                if (entity.getSpeedMultiplier() != times) {
                    entity.setSpeedMultiplier(times);
                }
            } else {

                if (times > 1) {

                    AcceleratorDisplayEntity newEntity = new AcceleratorDisplayEntity(level, pos, times, net.minecraft.core.Direction.NORTH);
                    level.addFreshEntity(newEntity);
                    InfinityClockItem.displayEntities.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(pos.immutable(), newEntity);
                }
            }
        }
    }

    private static void addCropParticles(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                20, 0.4, 0.3, 0.4, 0.0);
    }

    private static void removeDisplayEntity(Level level, BlockPos pos) {
        ResourceKey<Level> dimension = level.dimension();
        if (InfinityClockItem.displayEntities.containsKey(dimension)) {
            AcceleratorDisplayEntity entity = InfinityClockItem.displayEntities.get(dimension).get(pos);
            if (entity != null && !entity.isRemoved()) {
                entity.remove(AcceleratorDisplayEntity.RemovalReason.DISCARDED);
            }
            InfinityClockItem.displayEntities.get(dimension).remove(pos);
            if (InfinityClockItem.displayEntities.get(dimension).isEmpty()) {
                InfinityClockItem.displayEntities.remove(dimension);
            }
        }
    }
}
