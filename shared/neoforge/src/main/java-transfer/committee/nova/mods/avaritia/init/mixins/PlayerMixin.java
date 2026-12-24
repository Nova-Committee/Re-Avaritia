package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.common.item.tools.infinity.InfinityShieldItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
//? if >=26.3 {
import net.minecraft.world.damagesource.DamageSource;
//?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "blockUsingItem", at = @At("HEAD"), cancellable = true)
    //? if >=26.3 {
    private void onBlockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source, float damage, boolean fullyBlocked, CallbackInfo ci) {
    //?} else {
    /*private void onBlockUsingItem(ServerLevel level, LivingEntity entity, CallbackInfo ci) {
    *///?}
        Player player = (Player) (Object) this;
        ItemStack useItem = player.getUseItem();

        if (useItem.getItem() instanceof InfinityShieldItem) {

            //? if >=26.3 {
            if (attacker.getSecondsToDisableBlocking() > 0.0F) {
            //?} else {
            /*if (entity.getSecondsToDisableBlocking() > 0.0F) {
            *///?}
                ci.cancel();
            }
        }
    }
}
