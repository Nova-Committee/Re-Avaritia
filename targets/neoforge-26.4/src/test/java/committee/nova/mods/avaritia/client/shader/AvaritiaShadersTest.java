package committee.nova.mods.avaritia.client.shader;

import com.mojang.renderpearl.api.pipeline.CompareOp;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("Avaritia shader pipelines")
class AvaritiaShadersTest {

    @Test
    @DisplayName("black hole tests reversed world depth without writing it")
    void blackHoleTestsReversedDepth() {
        assertEquals(CompareOp.GREATER_THAN_OR_EQUAL, AvaritiaShaders.BLACK_HOLE_DEPTH.depthTest());
        assertFalse(AvaritiaShaders.BLACK_HOLE_DEPTH.writeDepth());
    }

    @Test
    @DisplayName("item effect overlay tests depth without writing it")
    void itemEffectOverlayDoesNotWriteDepth() {
        assertEquals(CompareOp.GREATER_THAN_OR_EQUAL, AvaritiaShaders.ITEM_EFFECT_OVERLAY_DEPTH.depthTest());
        assertFalse(AvaritiaShaders.ITEM_EFFECT_OVERLAY_DEPTH.writeDepth());
    }

    @Test
    @DisplayName("item overlays stay transparent while armor keeps a cosmic interior")
    void cosmicSubstrateDependsOnEffect() {
        assertEquals(0.0F, AvaritiaShaderUniforms.Effect.COSMIC.substrateAlpha());
        assertEquals(1.0F, AvaritiaShaderUniforms.Effect.COSMIC_ARMOR.substrateAlpha());
    }

    @Test
    @DisplayName("armor glow samples texture transparency")
    void armorGlowUsesTexturedTranslucentPipeline() {
        assertSame(RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.WOLF_ARMOR_CRACKS, null)),
                AvaritiaRenderTypeHelper.ARMOR_GLOW_PIPELINE);
    }
}
