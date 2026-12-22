package committee.nova.mods.avaritia.client.shader;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import committee.nova.mods.avaritia.Const;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * Registers Avaritia's custom effect render pipelines.
 */
public class AvaritiaShaders {
    private static final DepthStencilState TRANSLUCENT_EFFECT_DEPTH =
            new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false);
    // RenderPearl clears the hand pass to the far plane (0) under reversed Z.
    static final DepthStencilState ITEM_EFFECT_OVERLAY_DEPTH =
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);
    // RenderPearl uses reverse Z: the far plane and empty sky have depth zero.
    static final DepthStencilState BLACK_HOLE_DEPTH =
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);

    public static final float[] COSMIC_UVS = new float[40];
    public static TextureAtlasSprite[] COSMIC_SPRITES = new TextureAtlasSprite[10];
    public static final float[] ETERNAL_UVS = new float[40];
    public static TextureAtlasSprite[] ETERNAL_SPRITES = new TextureAtlasSprite[10];

    public static RenderPipeline COSMIC_SHADER;
    public static RenderPipeline COSMIC_ARMOR_SHADER;
    public static RenderPipeline HELL_SHADER;
    public static RenderPipeline ETERNAL_SHADER;
    public static RenderPipeline UNSTABLE_SHADER;
    public static RenderPipeline BLACK_HOLE_SHADER;
    public static RenderPipeline BLACK_HOLE_SHADOW_SHADER;
    public static RenderPipeline COMPRESSED_CHEST_GUI;

    private static RenderPipeline.Builder effectBuilder() {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG);
    }

    public static void onRegisterShaders(RegisterRenderPipelinesEvent event) {
        // GuiItemAtlas already supplies full packed light. Adjust only this item's GUI exposure.
        COMPRESSED_CHEST_GUI = effectBuilder()
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withLocation(Const.rl("pipeline/compressed_chest_gui"))
                .withVertexShader("core/entity")
                .withFragmentShader(Const.rl("core/compressed_chest_gui"))
                .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                .withShaderDefine("NO_CARDINAL_LIGHTING")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .build();
        event.registerStaticPipeline(COMPRESSED_CHEST_GUI, RenderPassLayouts.COLOR_DEPTH);
        COSMIC_SHADER = registerItemPipeline(event, "cosmic", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        COSMIC_ARMOR_SHADER = registerPipeline(event, "cosmic_armor", "cosmic", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        HELL_SHADER = registerItemPipeline(event, "hell", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        ETERNAL_SHADER = registerItemPipeline(event, "eternal", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        UNSTABLE_SHADER = registerItemPipeline(event, "unstable", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        BLACK_HOLE_SHADER = effectBuilder()
                .withLocation(Const.rl("black_hole"))
                .withVertexShader(Const.rl("core/black_hole"))
                .withFragmentShader(Const.rl("core/black_hole"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(BLACK_HOLE_DEPTH)
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        event.registerStaticPipeline(BLACK_HOLE_SHADER, RenderPassLayouts.COLOR_DEPTH);
        BLACK_HOLE_SHADOW_SHADER = effectBuilder()
                .withLocation(Const.rl("black_hole_shadow"))
                .withVertexShader(Const.rl("core/black_hole"))
                .withFragmentShader(Const.rl("core/black_hole_shadow"))
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        event.registerStaticPipeline(BLACK_HOLE_SHADOW_SHADER, RenderPassLayouts.COLOR_DEPTH);
        AvaritiaRenderTypes.reloadEffectTypes();
    }

    private static RenderPipeline registerItemPipeline(RegisterRenderPipelinesEvent event, String name, VertexFormat vertexFormat, PrimitiveTopology mode) {
        return registerPipeline(event, name, name, vertexFormat, mode, ITEM_EFFECT_OVERLAY_DEPTH);
    }

    private static RenderPipeline registerPipeline(RegisterRenderPipelinesEvent event, String name, String shaderName, VertexFormat vertexFormat, PrimitiveTopology mode) {
        return registerPipeline(event, name, shaderName, vertexFormat, mode, TRANSLUCENT_EFFECT_DEPTH);
    }

    private static RenderPipeline registerPipeline(RegisterRenderPipelinesEvent event, String name, String shaderName,
                                                   VertexFormat vertexFormat, PrimitiveTopology mode,
                                                   DepthStencilState depthStencilState) {
        var shader = Const.rl("core/" + shaderName);
        RenderPipeline pipeline = effectBuilder()
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withLocation(Const.rl(name))
                .withVertexShader(shader)
                .withFragmentShader(shader)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                .withBindGroupLayout(BindGroupLayout.builder()
                        .withUniform(AvaritiaShaderUniforms.UNIFORM_NAME, UniformType.UNIFORM_BUFFER)
                        .build())
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(depthStencilState)
                .withCull(false)
                .withVertexBinding(0, vertexFormat)
                .withPrimitiveTopology(mode)
                .build();
        event.registerStaticPipeline(pipeline, RenderPassLayouts.COLOR_DEPTH);
        return pipeline;
    }
}
