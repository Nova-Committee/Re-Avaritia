package committee.nova.mods.avaritia.client.shader;

import net.minecraft.client.renderer.RenderPipelines;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("Avaritia shader pipelines")
class AvaritiaShadersTest extends ShaderDepthChecks {

    @Test
    @DisplayName("armor glow samples texture transparency")
    void armorGlowUsesTexturedTranslucentPipeline() {
        assertSame(RenderPipelines.WOLF_ARMOR_CRACKS,
                AvaritiaRenderTypeHelper.ARMOR_GLOW_PIPELINE);
    }
}
