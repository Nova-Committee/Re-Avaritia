//? if neoforge && >=1.21.11 {
package committee.nova.mods.avaritia.mixin.client;
//?} else {
/*package committee.nova.mods.avaritia.init.mixins;
*///?}

import com.mojang.blaze3d.platform.InputConstants;
import committee.nova.mods.avaritia.client.ModeWheelClient;
import committee.nova.mods.avaritia.client.ModeWheelUse;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A complete Escape tap can fall between client ticks. Consume it before vanilla opens the pause menu. */
@Mixin(KeyboardHandler.class)
public abstract class ModeWheelKeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    //? if >=1.21.11 {
    private void avaritia$wheelEscape(long window, int action, net.minecraft.client.input.KeyEvent event, CallbackInfo ci) {
        if (event.key() != InputConstants.KEY_ESCAPE || window != Minecraft.getInstance().getWindow().handle()) return;
    //?} else {
    /*private void avaritia$wheelEscape(long window, int key, int scan, int action, int modifiers, CallbackInfo ci) {
        if (key != InputConstants.KEY_ESCAPE || window != Minecraft.getInstance().getWindow().getWindow()) return;
    *///?}
        if (action != InputConstants.RELEASE && ModeWheelClient.onEscape()) ci.cancel();
    }

    @Inject(method = "keyPress", at = @At("RETURN"))
    //? if >=1.21.11 {
    private void avaritia$wheelUseKey(long window, int action, net.minecraft.client.input.KeyEvent event, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (window != client.getWindow().handle() || !client.options.keyUse.matches(event)) return;
    //?} else {
    /*private void avaritia$wheelUseKey(long window, int key, int scan, int action, int modifiers, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (window != client.getWindow().getWindow() || !client.options.keyUse.matches(key, scan)) return;
    *///?}
        ModeWheelUse.afterKey(client, action);
    }
}
