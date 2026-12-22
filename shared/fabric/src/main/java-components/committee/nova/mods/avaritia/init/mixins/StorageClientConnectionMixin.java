package committee.nova.mods.avaritia.init.mixins;
import committee.nova.mods.avaritia.core.channel.ClientChannelManager;
import committee.nova.mods.avaritia.core.chest.ClientChestManager;
import net.minecraft.client.Minecraft;
//? if 26.4 {
import net.minecraft.client.gui.screens.Screen;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
public abstract class StorageClientConnectionMixin {
    @Inject(method = "clearClientLevel(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    //? if 26.3 {
    /*private void avaritia$resetStorage(CallbackInfo ci) { ClientChannelManager.onLoggingOutServer(); ClientChestManager.onLoggingOutServer(); }
    *///?} else {
    private void avaritia$resetStorage(Screen screen, CallbackInfo ci) { ClientChannelManager.onLoggingOutServer(); ClientChestManager.onLoggingOutServer(); }
    //?}
}
