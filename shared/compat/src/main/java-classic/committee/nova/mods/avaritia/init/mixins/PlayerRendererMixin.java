package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.client.render.entity.InfinityElytraLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
//? if forge {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
*///?} else if 1.21.1 {
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if forge || 1.21.1 {
@OnlyIn(Dist.CLIENT)
//?}
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public PlayerRendererMixin(EntityRendererProvider.Context pContext, PlayerModel<AbstractClientPlayer> pModel, float pShadowRadius) {
        super(pContext, pModel, pShadowRadius);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    //? if 1.21.1 {
    /*private void onInit(EntityRendererProvider.Context pContext, boolean pUseSlimModel, CallbackInfo ci) {
    *///?} else {
    private void avaritia$onInit(EntityRendererProvider.Context pContext, boolean pUseSlimModel, CallbackInfo ci) {
    //?}
        this.addLayer(new InfinityElytraLayer<>(this, pContext.getModelSet()));
    }
}
