package committee.nova.mods.avaritia.common.entity;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.entity.BlackHoleLifecycle.NearbyBlock;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.ToolUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Server-owned positioning, block removal and consumption for the black hole. */
final class BlackHoleSuction {
    private static final TagKey<Block> BLOCK_IMMUNE = TagKey.create(Registries.BLOCK, Const.rl("black_hole_immune"));
    private static final double HORIZON = 1.15;
    private static final int BLOCK_SEARCH_BUDGET = 768;
    private static final int MAX_ACTIVITY = 20;

    private Vec3 blockSearchCenter;
    private int blockRadius;
    private List<NearbyBlock> blockPositions = List.of();
    private int blockIndex;
    private int blockSearchBudget;
    private double blockCredit;
    private int visibleDebrisTicks;

    void tickGameplay(ServerLevel level, GapingVoidEntity hole) {
        int evaporation = hole.evaporationTick();
        int limit = ModConfig.endestPearlAbsorptionLimit.get();
        if (evaporation == BlackHoleLifecycle.ACTIVE) {
            if (!BlackHoleLifecycle.shouldEvaporate(hole.getAge(), hole.absorbedMatter(), limit)) {
                pullNearby(level, hole, limit);
            }
            if (BlackHoleLifecycle.shouldEvaporate(hole.getAge(), hole.absorbedMatter(), limit)) {
                hole.setEvaporationTick(0);
                hole.setActivity(0);
                BlackHoleEffects.evaporationSound(level, hole, false);
            }
        } else if (BlackHoleLifecycle.shouldExplode(evaporation + 1)) {
            hole.finishExplosion(level);
        } else {
            hole.setEvaporationTick(evaporation + 1);
            if (evaporation + 1 == BlackHoleLifecycle.EVAPORATION_TICKS - 7) {
                BlackHoleEffects.evaporationSound(level, hole, true);
            }
        }
        hole.advanceAge();
    }

    private void pullNearby(ServerLevel level, GapingVoidEntity hole, int limit) {
        Vec3 center = hole.suctionCenter();
        double range = ModConfig.endestPearlEntityRadius.get();
        double speed = ModConfig.endestPearlSuctionSpeed.get() / 100.0;
        AABB search = AABB.ofSize(center, range * 2, range * 2, range * 2);
        List<NearbyEntity> entities = new ArrayList<>();
        for (Entity entity : level.getEntitiesOfClass(Entity.class, search, BlackHoleSuction::canPull)) {
            Vec3 toward = center.subtract(entity.getBoundingBox().getCenter());
            double distanceSquared = toward.lengthSqr();
            if (BlackHoleLifecycle.inside(distanceSquared, range)) {
                entities.add(new NearbyEntity(entity, toward, distanceSquared));
            }
        }
        entities.sort(Comparator.comparingDouble(NearbyEntity::distanceSquared)
                .thenComparingInt(target -> target.entity().getId()));

        int blockRange = ModConfig.endestPearlBlockRadius.get();
        boolean pullBlocks = blockRange > 0 && hole.blockSuctionAllowed(level);
        if (pullBlocks) {
            beginBlockScan(center, blockRange);
            blockCredit = Math.min(4.0, blockCredit + 1.25 * speed);
        } else {
            blockCredit = 0;
        }

        int activity = 0;
        int entityIndex = 0;
        while (hole.absorbedMatter() < limit) {
            NearbyEntity entity = entityIndex < entities.size() ? entities.get(entityIndex) : null;
            NearbyBlock block = pullBlocks && blockCredit >= 1.0 ? nextBlock(level, hole) : null;
            if (block != null && (entity == null || block.distanceSquared() < entity.distanceSquared())) {
                blockIndex++;
                if (detachBlock(level, hole, block, speed)) {
                    blockCredit -= 1.0;
                    hole.recordAbsorption(1);
                    visibleDebrisTicks = BlackHoleDebris.flightTicks(speed);
                }
            } else if (entity != null) {
                entityIndex++;
                double distanceSquared = entity.distanceSquared();
                if (BlackHoleLifecycle.inside(distanceSquared, HORIZON) && consume(hole, entity.entity(), limit)) {
                    activity += 3;
                } else if (distanceSquared > 1.0E-6) {
                    pull(entity.entity(), entity.toward(), Math.sqrt(distanceSquared), range, speed);
                    activity++;
                }
            } else {
                break;
            }
        }
        // Unused work does not accumulate into a burst after waiting for a target.
        blockCredit -= Math.floor(blockCredit);
        if (visibleDebrisTicks > 0) {
            activity += 3;
            visibleDebrisTicks--;
        }
        hole.setActivity(Math.min(MAX_ACTIVITY, Math.max(activity, hole.activity() - 1)));
    }

    static boolean canAffectLiving(LivingEntity living) {
        if (!living.isAlive()) {
            return false;
        }
        if (living instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && !(ToolUtils.isWearingInfinityHelmet(player)
                    && ToolUtils.isWearingInfinityChestplate(player) && ToolUtils.isWearingInfinityPants(player)
                    && ToolUtils.isWearingInfinityBoots(player));
        }
        return living instanceof Mob;
    }

    private static boolean canPull(Entity target) {
        return target instanceof ItemEntity && !(target instanceof ImmortalItemEntity) && target.isAlive()
                || target instanceof LivingEntity living && !living.isPassenger() && canAffectLiving(living);
    }

    private static boolean consume(GapingVoidEntity hole, Entity target, int limit) {
        if (target instanceof ItemEntity item) {
            int eaten = BlackHoleLifecycle.consume(hole.absorbedMatter(), limit, item.getItem().getCount());
            if (eaten == 0) {
                return false;
            }
            if (eaten == item.getItem().getCount()) {
                item.discard();
            } else {
                item.setItem(item.getItem().copyWithCount(item.getItem().getCount() - eaten));
            }
            hole.recordAbsorption(eaten);
            return true;
        }
        LivingEntity living = (LivingEntity) target;
        hole.consumeLiving(living);
        if (living.isAlive()) {
            return false;
        }
        hole.recordAbsorption(1);
        return true;
    }

    private static void pull(Entity target, Vec3 toward, double distance, double range, double speed) {
        double closeness = 1.0 - distance / range;
        Vec3 radial = toward.scale(1.0 / distance);
        Vec3 orbit = new Vec3(radial.z, 0.0, -radial.x);
        Vec3 current = target.getDeltaMovement();
        Vec3 velocity = current.scale(0.76).add(radial.scale((0.15 + 0.27 * closeness * closeness) * speed))
                .add(orbit.scale((0.075 + 0.06 * closeness) * speed));
        double maxSpeed = (0.55 + 0.33 * closeness) * speed;
        if (velocity.lengthSqr() > maxSpeed * maxSpeed) {
            velocity = velocity.normalize().scale(maxSpeed);
        }
        Vec3 change = velocity.subtract(current);
        target.push(change.x, change.y, change.z);
        if (target instanceof Mob mob && mob.isNoAi()) {
            // Vanilla skips travel for a NoAI mob. External suction still moves its hitbox.
            mob.move(MoverType.SELF, velocity);
        } else if (target instanceof Player) {
            GapingVoidEntity.syncPlayerMotion(target);
        }
    }

    private void beginBlockScan(Vec3 center, int range) {
        if (range != blockRadius || !center.equals(blockSearchCenter)) {
            blockPositions = BlackHoleLifecycle.blocksByDistance(center, range);
            blockSearchCenter = center;
            blockRadius = range;
            blockIndex = 0;
        } else if (blockIndex == blockPositions.size()) {
            blockIndex = 0;
        }
        blockSearchBudget = BLOCK_SEARCH_BUDGET;
    }

    private NearbyBlock nextBlock(ServerLevel level, GapingVoidEntity hole) {
        while (blockSearchBudget > 0 && blockIndex < blockPositions.size()) {
            NearbyBlock candidate = blockPositions.get(blockIndex);
            BlockPos pos = candidate.position();
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !hole.isInWorldBorder(level, pos)) {
                blockSearchBudget--;
                blockIndex++;
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                    && !state.is(BlockTags.DRAGON_IMMUNE) && !state.is(BLOCK_IMMUNE)
                    && state.getDestroySpeed(level, pos) >= 0.0F && state.getBlock().getExplosionResistance() <= 10.0F) {
                return candidate;
            }
            blockSearchBudget--;
            blockIndex++;
        }
        return null;
    }

    private boolean detachBlock(ServerLevel level, GapingVoidEntity hole, NearbyBlock block, double speed) {
        blockSearchBudget--;
        BlockPos pos = block.position();
        BlockState state = level.getBlockState(pos);
        if (!hole.mayDetach(level, pos, state)) {
            return false;
        }
        Vec3 position = Vec3.atCenterOf(pos);
        BlackHoleDebris debris = hole.createDebris(level);
        debris.launch(hole, state, position, speed);
        if (!level.addFreshEntity(debris)) {
            return false;
        }
        if (!level.removeBlock(pos, false)) {
            debris.discard();
            return false;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), position.x, position.y, position.z,
                4, 0.24, 0.24, 0.24, 0.02);
        return true;
    }

    private record NearbyEntity(Entity entity, Vec3 toward, double distanceSquared) { }
}
