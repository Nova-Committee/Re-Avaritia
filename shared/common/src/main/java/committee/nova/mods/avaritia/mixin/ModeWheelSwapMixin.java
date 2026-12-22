//? if neoforge && >=1.21.11 {
package committee.nova.mods.avaritia.mixin.client;
//?} else {
/*package committee.nova.mods.avaritia.init.mixins;
*///?}

import committee.nova.mods.avaritia.client.ModeWheelClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class ModeWheelSwapMixin {
    // Vanilla has consumed the configured binding. Cancel the HUD before a same-item swap, leaving the action intact.
    @Inject(method = "handleKeybinds", at = @At(value = "FIELD",
            target = "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;SWAP_ITEM_WITH_OFFHAND:Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;"))
    private void avaritia$wheelSwap(CallbackInfo ci) {
        ModeWheelClient.onExternalSwap();
    }
}
