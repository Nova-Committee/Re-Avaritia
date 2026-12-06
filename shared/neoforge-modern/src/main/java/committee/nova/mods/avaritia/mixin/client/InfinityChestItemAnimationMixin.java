package committee.nova.mods.avaritia.mixin.client;

import committee.nova.mods.avaritia.client.render.item.InfinityChestItemRender;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpecialModelWrapper.class)
abstract class InfinityChestItemAnimationMixin {
    @Shadow @Final private SpecialModelRenderer<?> specialRenderer;

    @Inject(method = "update", at = @At("RETURN"))
    private void avaritia$animateInfinityChest(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver,
                                              ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner,
                                              int seed, CallbackInfo callback) {
        if (displayContext == ItemDisplayContext.GUI && specialRenderer instanceof InfinityChestItemRender) {
            // A static GUI atlas entry would cache the first rainbow color submitted by the renderer.
            state.setAnimated();
        }
    }
}
