package committee.nova.mods.avaritia.common.entity;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.ToolUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

import java.util.Iterator;

/** Server-owned positioning, block removal and consumption for the black hole. */
final class BlackHoleSuction {
    private static final TagKey<Block> BLOCK_IMMUNE = TagKey.create(Registries.BLOCK, Const.rl("black_hole_immune"));
    private static final double HORIZON = 1.15;
    private static final int BLOCK_SEARCH_BUDGET = 768;
    private static final int MAX_ACTIVITY = 20;

    private int blockRadius;
    private Iterator<BlockPos> blockCursor;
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
        AABB search = AABB.ofSize(center, range * 2, range * 2, range * 2);
        int activity = 0;
        for (Entity target : level.getEntitiesOfClass(Entity.class, search, BlackHoleSuction::canPull)) {
            Vec3 toward = center.subtract(target.getBoundingBox().getCenter());
            double distanceSquared = toward.lengthSqr();
            if (!BlackHoleLifecycle.inside(distanceSquared, range)) {
                continue;
            }
            if (BlackHoleLifecycle.inside(distanceSquared, HORIZON) && consume(hole, target, limit)) {
                activity += 3;
                if (hole.absorbedMatter() >= limit) {
                    break;
                }
            } else if (distanceSquared > 1.0E-6) {
                pull(target, toward, Math.sqrt(distanceSquared), range);
                activity++;
            }
        }

        if (hole.absorbedMatter() < limit && hole.getAge() % 5 == 0 && detachBlock(level, hole, center)) {
            hole.recordAbsorption(1);
            visibleDebrisTicks = 24;
        }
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

    private static void pull(Entity target, Vec3 toward, double distance, double range) {
        double closeness = 1.0 - distance / range;
        Vec3 radial = toward.scale(1.0 / distance);
        Vec3 orbit = new Vec3(radial.z, 0.0, -radial.x);
        Vec3 current = target.getDeltaMovement();
        Vec3 velocity = current.scale(0.76).add(radial.scale(0.13 + 0.27 * closeness * closeness))
                .add(orbit.scale(0.095 + 0.08 * closeness));
        double maxSpeed = 0.55 + 0.33 * closeness;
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

    private boolean detachBlock(ServerLevel level, GapingVoidEntity hole, Vec3 center) {
        int range = ModConfig.endestPearlBlockRadius.get();
        if (range == 0 || !hole.blockSuctionAllowed(level)) {
            return false;
        }
        if (range != blockRadius || blockCursor == null || !blockCursor.hasNext()) {
            int diameter = range * 2;
            BlockPos origin = BlockPos.containing(center.x - range, center.y - range, center.z - range);
            blockCursor = BlockPos.betweenClosed(origin, origin.offset(diameter, diameter, diameter)).iterator();
            blockRadius = range;
        }
        for (int i = 0; i < BLOCK_SEARCH_BUDGET && blockCursor.hasNext(); i++) {
            BlockPos pos = blockCursor.next();
            Vec3 position = Vec3.atCenterOf(pos);
            if (!BlackHoleLifecycle.inside(position.distanceToSqr(center), range) || level.isOutsideBuildHeight(pos)
                    || !level.hasChunkAt(pos) || !hole.isInWorldBorder(level, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                    || state.is(BlockTags.DRAGON_IMMUNE) || state.is(BLOCK_IMMUNE)
                    || state.getDestroySpeed(level, pos) < 0.0F || state.getBlock().getExplosionResistance() > 10.0F
                    || !exposed(level, pos) || !hole.mayDetach(level, pos, state)) {
                continue;
            }
            BlackHoleDebris debris = hole.createDebris(level);
            debris.launch(hole, state, position);
            if (!level.addFreshEntity(debris)) {
                return false;
            }
            if (!level.removeBlock(pos, false)) {
                debris.discard();
                return false;
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), position.x, position.y, position.z,
                    7, 0.35, 0.35, 0.35, 0.025);
            return true;
        }
        return false;
    }

    private static boolean exposed(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos adjacent = pos.relative(side);
            if (level.hasChunkAt(adjacent) && level.isEmptyBlock(adjacent)) {
                return true;
            }
        }
        return false;
    }
}
