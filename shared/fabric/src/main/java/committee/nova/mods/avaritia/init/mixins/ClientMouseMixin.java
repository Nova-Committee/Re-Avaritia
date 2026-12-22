package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.client.ModeWheelClient;
import net.minecraft.client.MouseHandler;
//? if >=26.3 {
import net.minecraft.client.input.MouseButtonInfo;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class ClientMouseMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void avaritia$modeWheelScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (vertical != 0.0D && ModeWheelClient.onScroll(vertical)) ci.cancel();
    }

    //? if <26.3 {
    /*@Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void avaritia$modeWheelButton(long window, int button, int action, int modifiers, CallbackInfo ci) {
        if (ModeWheelClient.onMouseButton(button, action)) ci.cancel();
    *///?} else {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void avaritia$modeWheelButton(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (ModeWheelClient.onMouseButton(button.button(), action)) ci.cancel();
    //?}
    }
}
