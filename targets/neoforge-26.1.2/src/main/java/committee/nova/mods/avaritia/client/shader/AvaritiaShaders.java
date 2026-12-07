package committee.nova.mods.avaritia.client.shader;

import committee.nova.mods.avaritia.Const;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * Registers Avaritia's custom effect render pipelines.
 */
public class AvaritiaShaders {
    private static final DepthStencilState TRANSLUCENT_EFFECT_DEPTH =
            new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false);
    static final DepthStencilState ITEM_EFFECT_OVERLAY_DEPTH =
            new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false);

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

    public static void onRegisterShaders(RegisterRenderPipelinesEvent event) {
        COMPRESSED_CHEST_GUI = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                .withLocation(Const.rl("pipeline/compressed_chest_gui"))
                .withFragmentShader(Const.rl("core/compressed_chest_gui"))
                .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                .withShaderDefine("NO_CARDINAL_LIGHTING")
                .withSampler("Sampler1")
                .withCull(false)
                .build();
        event.registerPipeline(COMPRESSED_CHEST_GUI);
        COSMIC_SHADER = registerItemPipeline(event, "cosmic", DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS);
        COSMIC_ARMOR_SHADER = registerPipeline(event, "cosmic_armor", "cosmic", DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS);
        HELL_SHADER = registerItemPipeline(event, "hell", DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS);
        ETERNAL_SHADER = registerItemPipeline(event, "eternal", DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS);
        UNSTABLE_SHADER = registerItemPipeline(event, "unstable", DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS);
        BLACK_HOLE_SHADER = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(Const.rl("black_hole"))
                .withVertexShader(Const.rl("core/black_hole"))
                .withFragmentShader(Const.rl("core/black_hole"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                .withCull(false)
                .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
                .build();
        event.registerPipeline(BLACK_HOLE_SHADER);
        BLACK_HOLE_SHADOW_SHADER = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(Const.rl("black_hole_shadow"))
                .withVertexShader(Const.rl("core/black_hole"))
                .withFragmentShader(Const.rl("core/black_hole_shadow"))
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
                .withCull(false)
                .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
                .build();
        event.registerPipeline(BLACK_HOLE_SHADOW_SHADER);
        AvaritiaRenderTypes.reloadEffectTypes();
    }

    private static RenderPipeline registerItemPipeline(RegisterRenderPipelinesEvent event, String name, VertexFormat vertexFormat, VertexFormat.Mode mode) {
        return registerPipeline(event, name, name, vertexFormat, mode, ITEM_EFFECT_OVERLAY_DEPTH);
    }

    private static RenderPipeline registerPipeline(RegisterRenderPipelinesEvent event, String name, String shaderName, VertexFormat vertexFormat, VertexFormat.Mode mode) {
        return registerPipeline(event, name, shaderName, vertexFormat, mode, TRANSLUCENT_EFFECT_DEPTH);
    }

    private static RenderPipeline registerPipeline(RegisterRenderPipelinesEvent event, String name, String shaderName,
                                                   VertexFormat vertexFormat, VertexFormat.Mode mode,
                                                   DepthStencilState depthStencilState) {
        var shader = Const.rl("core/" + shaderName);
        RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                .withLocation(Const.rl(name))
                .withVertexShader(shader)
                .withFragmentShader(shader)
                .withSampler("Sampler2")
                .withUniform(AvaritiaShaderUniforms.UNIFORM_NAME, UniformType.UNIFORM_BUFFER)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(depthStencilState)
                .withCull(false)
                .withVertexFormat(vertexFormat, mode)
                .build();
        event.registerPipeline(pipeline);
        return pipeline;
    }
}
