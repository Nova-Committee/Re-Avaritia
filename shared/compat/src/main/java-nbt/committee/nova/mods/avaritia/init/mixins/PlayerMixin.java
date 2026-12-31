package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.common.item.tools.infinity.InfinityShieldItem;
import committee.nova.mods.avaritia.util.DamageSanitizer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if fabric {
import net.minecraft.world.item.AxeItem;
//?}
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity{

    protected PlayerMixin(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "blockUsingShield", at = @At("HEAD"), cancellable = true)
    private void onBlockUsingShield(LivingEntity entity, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        ItemStack useItem = player.getUseItem();

        if (useItem.getItem() instanceof InfinityShieldItem) {

            //? if forge {
            /*if (entity.getMainHandItem().canDisableShield(useItem, player, entity)) {
            *///?} else {
            if (entity.getMainHandItem().getItem() instanceof AxeItem) {
            //?}
                ci.cancel();
            }
        }
    }

    @ModifyVariable(method = "setAbsorptionAmount", at = @At("HEAD"), argsOnly = true)
    private float avaritia$sanitizePlayerAbsorptionAmount(float amount) {
        return DamageSanitizer.sanitizeAbsorption(amount);
    }
}
