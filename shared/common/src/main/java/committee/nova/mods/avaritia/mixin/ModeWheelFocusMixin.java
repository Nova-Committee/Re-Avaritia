//? if neoforge && >=1.21.11 {
package committee.nova.mods.avaritia.mixin.client;
//?} else {
/*package committee.nova.mods.avaritia.init.mixins;
*///?}

import com.mojang.blaze3d.platform.Window;
import committee.nova.mods.avaritia.client.ModeWheelClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class ModeWheelFocusMixin {
    // A complete focus change can occur between ticks. Wait for vanilla to update its focus flag first.
    @Inject(method = "onFocus", at = @At("RETURN"))
    //? if >=26.3 {
    private void avaritia$wheelFocus(boolean focused, CallbackInfo ci) {
    //?} else {
    /*private void avaritia$wheelFocus(long handle, boolean focused, CallbackInfo ci) {
    *///?}
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.player != null && client.getWindow() == (Object) this
                && client.isWindowActive() == focused) ModeWheelClient.onWindowFocus(client, focused);
    }
}
