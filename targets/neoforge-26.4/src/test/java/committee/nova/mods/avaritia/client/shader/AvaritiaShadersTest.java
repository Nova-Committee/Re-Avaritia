package committee.nova.mods.avaritia.client.shader;

import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("Avaritia shader pipelines")
class AvaritiaShadersTest extends ShaderDepthChecks {

    @Test
    @DisplayName("armor glow samples texture transparency")
    void armorGlowUsesTexturedTranslucentPipeline() {
        assertSame(RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.WOLF_ARMOR_CRACKS, null)),
                AvaritiaRenderTypeHelper.ARMOR_GLOW_PIPELINE);
    }
}
