package committee.nova.mods.avaritia.client.shader;
import net.minecraft.client.renderer.pipeline.variant.TextRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;

import committee.nova.mods.avaritia.Const;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * 26.1.2 渲染管线兼容工具。
 */
public class AvaritiaRenderTypeHelper {
    // 26.3 移除了 ARMOR_TRANSLUCENT；WOLF_ARMOR_CRACKS 即原 pipeline/armor_translucent 管线
    //（ENTITY_SNIPPET + ALPHA_CUTOUT + NO_OVERLAY + PER_FACE_LIGHTING + 半透明混合 + 无剔除），配置完全一致。
    static final RenderPipeline ARMOR_GLOW_PIPELINE = RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.WOLF_ARMOR_CRACKS, null));

    public static RenderType textured(String name, RenderPipeline pipeline, Identifier texture, boolean lightmap, boolean overlay, boolean sortOnUpload, boolean viewOffset) {
        return textured(name, pipeline, texture, lightmap, overlay, sortOnUpload,
                viewOffset ? LayeringTransform.VIEW_OFFSET_Z_LAYERING : null);
    }

    private static RenderType textured(String name, RenderPipeline pipeline, Identifier texture, boolean lightmap, boolean overlay,
                                       boolean sortOnUpload, @Nullable LayeringTransform layeringTransform) {
        RenderSetup.RenderSetupBuilder builder = RenderSetup.builder(stage -> pipeline).withTexture("Sampler0", texture);
        if (lightmap) {
            builder.useLightmap();
        }
        if (overlay) {
            builder.useOverlay();
        }
        if (sortOnUpload) {
            builder.sortOnUpload();
        }
        if (layeringTransform != null) {
            builder.setLayeringTransform(layeringTransform);
        }
        return RenderType.create(name, builder.createRenderSetup());
    }

    public static RenderType entityTranslucent(String name, Identifier texture) {
        return textured(name, RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT, null)), texture, true, true, true, false);
    }

    public static RenderType entityTranslucentNoCull(String name, Identifier texture) {
        return textured(name, RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.WOLF_ARMOR_CRACKS, null)), texture, true, true, true, false);
    }

    public static RenderType entityTranslucentNoCullViewOffset(String name, Identifier texture) {
        return textured(name, RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.WOLF_ARMOR_CRACKS, null)), texture, true, true, true, true);
    }

    public static RenderType armorGlow(String name, Identifier texture) {
        return textured(name, ARMOR_GLOW_PIPELINE, texture, true, true, true, true);
    }

    public static RenderType entityCutoutNoCull(String name, Identifier texture) {
        return textured(name, RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.ARMOR_CUTOUT_NO_CULL, null)), texture, true, true, false, false);
    }

    public static RenderType textSeeThrough(String name, Identifier texture) {
        return textured(name, RenderPipelines.text(new RenderPipelines.TextParameters(TextRenderPipelineVariant.WORLD_SEE_THROUGH, null)), texture, true, false, false, false);
    }

    public static RenderType itemTranslucent() {
        return RenderTypes.itemTranslucent(Const.rl("item/halo"));
    }
}
