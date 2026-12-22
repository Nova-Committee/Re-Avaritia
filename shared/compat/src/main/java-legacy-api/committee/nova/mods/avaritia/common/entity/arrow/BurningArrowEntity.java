package committee.nova.mods.avaritia.common.entity.arrow;

import committee.nova.mods.avaritia.init.registry.ModEntities;
import committee.nova.mods.avaritia.init.registry.ModMobEffects;
//? if >=26.3 {
import net.minecraft.core.registries.BuiltInRegistries;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
//? if <26.3 {
/*import net.minecraft.world.entity.projectile.Arrow;
*///?} else {
import net.minecraft.world.entity.projectile.arrow.Arrow;
//?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import org.jetbrains.annotations.NotNull;

/**
 * @author cnlimiter
 */
public class BurningArrowEntity extends Arrow {
    public BurningArrowEntity(EntityType<? extends Arrow> entityType, Level level) {
        super(entityType, level);
    }

    public BurningArrowEntity(Level world, Entity pShooter, double xPos, double yPos, double zPos) {
        this(ModEntities.BURNING_ARROW.get(), world);
        this.setOwner(pShooter);
        this.setPos(xPos, yPos, zPos);
    }

    public BurningArrowEntity(Level world, Entity pShooter) {
        this(world, pShooter, pShooter.getX(), pShooter.getEyeY() - (double) 0.1F, pShooter.getZ());
        if (pShooter instanceof Player) {
            this.pickup = Pickup.DISALLOWED;
        }
    }

    public BurningArrowEntity(Entity pShooter) {
        this(pShooter.level(), pShooter);
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        //? if >=26.3 {
        // 26.3 的 AbstractArrow 会对 MISS 也分发 onHit，此处过滤
        if (result.getType() == HitResult.Type.MISS) {
            return;
        }
        //?}
        super.onHit(result);
        this.discard();
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        //super.onHitEntity(result);
        Entity owner = this.getOwner();
        //? if <26.3 {
        /*if (!this.level().isClientSide && owner instanceof ServerPlayer player && result.getEntity() instanceof LivingEntity livingEntity) {
            livingEntity.addEffect(new MobEffectInstance(ModMobEffects.BURNING, 1200));
        *///?} else {
        if (!this.level().isClientSide() && owner instanceof ServerPlayer player && result.getEntity() instanceof LivingEntity livingEntity) {
            livingEntity.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(ModMobEffects.BURNING.get()), 1200));
        //?}
        }
    }


    @Override
    protected float getWaterInertia() {
        return 1.0F;
    }

    @Override
    public @NotNull ItemStack getPickupItem() {
        return new ItemStack(Items.ARROW);
    }

}
