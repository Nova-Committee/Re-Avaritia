package committee.nova.mods.avaritia.init.mixins.client;

import committee.nova.mods.avaritia.client.render.RenderTypeDrawTracker;
import committee.nova.mods.avaritia.client.shader.AvaritiaShaderUniforms;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 记录每个子通道实际使用的管线，帧末由 NeoForge 的 ClientHooks 触发清理。 */
@Mixin(RenderSystem.class)
public abstract class RenderSystemMixin {
    @Inject(method = "getCompiledPipeline", at = @At("RETURN"))
    private static void avaritia$setActivePipeline(RenderPipeline pipeline, RenderPassLayout.Subpass subpass,
                                                   CallbackInfoReturnable<CompiledRenderPipeline> cir) {
        AvaritiaShaderUniforms.setActivePipeline(pipeline);
    }

    @Inject(method = "bindDefaultUniforms", at = @At("TAIL"))
    private static void avaritia$bindUniforms(RenderPass renderPass, CallbackInfo ci) {
        AvaritiaShaderUniforms.bindIfAvaritia(renderPass);
    }

    @Inject(method = "ensurePipelineModifiersEmpty", at = @At("TAIL"))
    private static void avaritia$endFrame(CallbackInfo ci) {
        AvaritiaShaderUniforms.endFrame();
        RenderTypeDrawTracker.clear();
    }
}
