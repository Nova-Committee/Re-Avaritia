//? if neoforge && >=1.21.11 {
package committee.nova.mods.avaritia.mixin.client;
//?} else {
/*package committee.nova.mods.avaritia.init.mixins;
*///?}

import committee.nova.mods.avaritia.client.ModeWheelUse;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class ModeWheelUseMixin {
    // Both queued clicks and held use reach this method. Leave vanilla's releaseUsingItem path intact.
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void avaritia$wheelUse(CallbackInfo ci) {
        if (ModeWheelUse.blocksStart(Minecraft.getInstance().options.keyUse)) ci.cancel();
    }
}
