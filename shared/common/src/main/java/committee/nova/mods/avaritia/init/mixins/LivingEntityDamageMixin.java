package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.util.DamageSanitizer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
    @ModifyVariable(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), argsOnly = true)
    private float avaritia$sanitizeArmorDamageInput(float damageAmount) {
        return DamageSanitizer.sanitizeDamage(damageAmount);
    }

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"), cancellable = true)
    private void avaritia$sanitizeArmorDamageOutput(DamageSource damageSource, float damageAmount,
                                                    CallbackInfoReturnable<Float> cir) {
        float returned = cir.getReturnValueF();
        if (!Float.isFinite(returned)) {
            cir.setReturnValue(DamageSanitizer.sanitizeDamage(returned));
        }
    }

    @ModifyVariable(method = "getDamageAfterMagicAbsorb", at = @At("HEAD"), argsOnly = true)
    private float avaritia$sanitizeMagicDamageInput(float damageAmount) {
        return DamageSanitizer.sanitizeDamage(damageAmount);
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
    private void avaritia$sanitizeMagicDamageOutput(DamageSource damageSource, float damageAmount,
                                                    CallbackInfoReturnable<Float> cir) {
        float returned = cir.getReturnValueF();
        if (!Float.isFinite(returned)) {
            cir.setReturnValue(DamageSanitizer.sanitizeDamage(returned));
        }
    }

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true)
    private void avaritia$rejectNanHealth(float health, CallbackInfo ci) {
        if (Float.isNaN(health)) {
            LivingEntity entity = (LivingEntity) (Object) this;
            if (!Float.isFinite(entity.getHealth())) {
                entity.setHealth(DamageSanitizer.recoveryHealth(entity.getMaxHealth()));
            }
            ci.cancel();
        }
    }

    @ModifyVariable(method = "setAbsorptionAmount", at = @At("HEAD"), argsOnly = true)
    private float avaritia$sanitizeAbsorptionAmount(float absorptionAmount) {
        return DamageSanitizer.sanitizeAbsorption(absorptionAmount);
    }
}
