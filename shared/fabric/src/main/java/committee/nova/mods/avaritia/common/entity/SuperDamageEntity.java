package committee.nova.mods.avaritia.common.entity;

import committee.nova.mods.avaritia.api.util.EntityUtils;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.init.registry.ModEntities;
//? if >=26.3 {
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.NotNull;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2024/12/31 21:01
 * @Description:
 */
public class SuperDamageEntity extends Projectile {
    public static float defaultSpeed = 2.0F;
    public final float zRot;
    public float damage = ModConfig.bladeSlashDamage.get();
    public int duration = ModConfig.bladeSlashRadius.get();

    public SuperDamageEntity(EntityType<? extends Projectile> type, Level worldIn) {
        super(type, worldIn);
        zRot = (worldIn.getRandom().nextFloat() - 0.5F) * 50;
    }

    public SuperDamageEntity(Level worldIn, double x, double y, double z) {
        this(ModEntities.BLADE_SLASH.get(), worldIn);
        this.setPos(x, y, z);
    }

    public SuperDamageEntity(Level worldIn, LivingEntity livingEntityIn) {
        this(worldIn, livingEntityIn.getX(), 0.7 * livingEntityIn.getEyeY() + 0.3 * livingEntityIn.getY(), livingEntityIn.getZ());
        this.setOwner(livingEntityIn);
        this.shootFromRotation(livingEntityIn, livingEntityIn.getXRot(), livingEntityIn.getYRot(), 0.0F, defaultSpeed, 0.5F);
    }

    public SuperDamageEntity(Level worldIn, LivingEntity livingEntityIn, int damageModifier) {
        this(worldIn, livingEntityIn);
        this.damage += damageModifier;
    }

    public SuperDamageEntity(Level worldIn, LivingEntity livingEntityIn, int damageModifier, int durationModifier) {
        this(worldIn, livingEntityIn, damageModifier);
        this.duration += durationModifier;
    }

    @Override
    //? if <26.3 {
    /*protected void defineSynchedData() {
    *///?} else {
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    //?}

    }

    @Override
    protected void doWaterSplashEffect() {

    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        //? if <26.3 {
        /*result.getEntity().hurt(level().damageSources().fellOutOfWorld(), damage);
        *///?} else {
        var entity = result.getEntity();
        var source = level().damageSources().fellOutOfWorld();
        if (level() instanceof ServerLevel serverLevel) {
            entity.hurtServer(serverLevel, source, damage);
        } else {
            entity.hurtOrSimulate(source, damage);
        }
        //?}
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > duration) {
            discard();
        }
        calculateCollision(this.level());
        //? if <26.3 {
        /*checkInsideBlocks();
        *///?}
        Vec3 velocity = getDeltaMovement();
        //? if <26.3 {
        /*setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        *///?} else {
        Vec3 start = this.position();
        Vec3 end = start.add(velocity);
        this.applyEffectsFromBlocks(start, end);
        setPos(end.x, end.y, end.z);
        //?}
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double p_70112_1_) {
        double d0 = this.getBoundingBox().getSize() * 10.0D;
        if (Double.isNaN(d0)) {
            d0 = 1.0D;
        }
        d0 = d0 * 64.0D * getViewScale();
        return p_70112_1_ < d0 * d0;
    }

    protected void calculateCollision(Level world) {
        Vec3 start = this.position();
        Vec3 end = start.add(this.getDeltaMovement());
        BlockHitResult blockResult = this.getBlockHitResult(world, start, end);
        boolean blockCollision = false;
        if (blockResult.getType() != HitResult.Type.MISS) {
            end = blockResult.getLocation();
            blockCollision = true;
        }
        this.hitEntities(this.level(), start, end);

        if (blockCollision && !committee.nova.mods.avaritia.init.handler.InfinityShieldHandler.reflectProjectile(this, blockResult)) {
            this.onHitBlock(blockResult);
        }
    }

    protected BlockHitResult getBlockHitResult(Level world, Vec3 startPos, Vec3 endPos) {
        return world.clip(new ClipContext(startPos, endPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    protected void hitEntities(Level world, Vec3 startPos, Vec3 endPos) {
        EntityUtils.findHitEntities(world, this, startPos, endPos, this::canHitEntity)
                .filter(result -> !committee.nova.mods.avaritia.init.handler.InfinityShieldHandler.reflectProjectile(this, result))
                .forEach(this::onHitEntity);
    }
}
