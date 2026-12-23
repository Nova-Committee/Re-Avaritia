//? if neoforge && >=1.21.11 {
package committee.nova.mods.avaritia.mixin.client;
//?} else {
/*package committee.nova.mods.avaritia.init.mixins;
*///?}

import committee.nova.mods.avaritia.client.ModeWheelTextures;
import net.minecraft.client.renderer.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if <1.21.11 {
/*import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
*///?}

@Mixin(TextureManager.class)
public abstract class ModeWheelTextureMixin {
    //? if >=1.21.11 {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void avaritia$registerWheels(CallbackInfo ci) {
        ModeWheelTextures.register((TextureManager) (Object) this);
    }
    //?} else {
    /*@Unique private final ModeWheelTextures avaritia$wheels = new ModeWheelTextures();

    @Inject(method = "reload", at = @At("RETURN"), cancellable = true)
    private void avaritia$reloadWheels(PreparableReloadListener.PreparationBarrier barrier, ResourceManager resources,
                                       ProfilerFiller preparation, ProfilerFiller reload, Executor worker, Executor game,
                                       CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        cir.setReturnValue(avaritia$wheels.reload((TextureManager) (Object) this, resources, worker, game, cir.getReturnValue()));
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void avaritia$discardWheels(CallbackInfo ci) {
        avaritia$wheels.invalidate();
    }
    *///?}
}
