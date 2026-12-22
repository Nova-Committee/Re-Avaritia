package committee.nova.mods.avaritia.init.mixins;
import committee.nova.mods.avaritia.client.AvaritiaModClient;
//? if 26.4 {
/*import net.minecraft.client.renderer.texture.SpriteLoader;
*///?}
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(TextureAtlas.class)
public abstract class ClientTextureAtlasMixin {
 //? if 26.4 {
 /*@Inject(method="upload",at=@At("TAIL")) private void avaritia$textures(SpriteLoader.Preparations preparations, CallbackInfo ci) { AvaritiaModClient.texturesUploaded((TextureAtlas)(Object)this); }
 *///?} else {
 @Inject(method="upload",at=@At("TAIL")) private void avaritia$textures(CallbackInfo ci) { AvaritiaModClient.texturesUploaded((TextureAtlas)(Object)this); }
 //?}
}
