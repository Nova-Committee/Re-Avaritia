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
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Registers Avaritia's custom effect render pipelines (26.3 RenderPipeline system).
 * <p>26.3 Fabric：管线经 {@link RenderPipelines#register(RenderPipeline)} 注册
 * （fabric-transitive-access-wideners 已拓宽），替代 Neo 的 RegisterRenderPipelinesEvent。</p>
 */
public class AvaritiaShaders {
    // 26.3 RenderPearl 使用 reversed-Z 深度（近处片元深度值更大，DepthStencilState.DEFAULT 即
    // GREATER_THAN_OR_EQUAL）。必须用 GEQUAL：LEQUAL 只在已有相等/更近深度时通过——GUI 与有基础
    // 模型的手持物品恰好满足（基础层先写同平面深度），但手持三叉戟跳过 wrapped.update 后遮罩平面
    // 无基础深度，"Item in hand" pass 深度清为 0.0（远平面），LEQUAL 全部丢弃导致星空不可见。
    private static final DepthStencilState TRANSLUCENT_EFFECT_DEPTH =
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);
    static final DepthStencilState ITEM_EFFECT_OVERLAY_DEPTH =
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

    public static void register() {
        // GuiItemAtlas already supplies full packed light. Adjust only this item's GUI exposure.
        COMPRESSED_CHEST_GUI = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withLocation(Const.rl("pipeline/compressed_chest_gui"))
                // 26.4 的 build() 强制要求顶点着色器；GUI 预览沿用原版 entity 顶点着色器
                // （GUI 片元着色器使用的插值变量与 ALPHA_CUTOUT/fog 均由它提供）。
                .withVertexShader("core/entity")
                .withFragmentShader(Const.rl("core/compressed_chest_gui"))
                .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                .withShaderDefine("NO_CARDINAL_LIGHTING")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                // 原版 entity.vsh 在非 EMISSIVE 下采样 Sampler2 光照贴图
                .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                .withCull(false)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        COSMIC_SHADER = registerItemPipeline("cosmic", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        COSMIC_ARMOR_SHADER = registerPipeline("cosmic_armor", "cosmic", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        HELL_SHADER = registerItemPipeline("hell", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        ETERNAL_SHADER = registerItemPipeline("eternal", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        UNSTABLE_SHADER = registerItemPipeline("unstable", DefaultVertexFormat.ENTITY, PrimitiveTopology.QUADS);
        // RenderPearl uses reverse Z: the far plane and empty sky have depth zero.
        BLACK_HOLE_SHADER = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withLocation(Const.rl("black_hole"))
                .withVertexShader(Const.rl("core/black_hole"))
                .withFragmentShader(Const.rl("core/black_hole"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        BLACK_HOLE_SHADOW_SHADER = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withLocation(Const.rl("black_hole_shadow"))
                .withVertexShader(Const.rl("core/black_hole"))
                .withFragmentShader(Const.rl("core/black_hole_shadow"))
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .build();
        AvaritiaRenderTypes.reloadEffectTypes();
        // Iris 必须在管线首次编译前建立 override 映射，否则开启光影时会报
        // “Missing program avaritia:cosmic in override list”，手部 pass 还可能直接崩溃。
        committee.nova.mods.avaritia.client.compat.IrisCompat.assignPipelines();
    }

    private static RenderPipeline registerItemPipeline(String name, VertexFormat vertexFormat, PrimitiveTopology mode) {
        return registerPipeline(name, name, vertexFormat, mode, ITEM_EFFECT_OVERLAY_DEPTH);
    }

    private static RenderPipeline registerPipeline(String name, String shaderName, VertexFormat vertexFormat, PrimitiveTopology mode) {
        return registerPipeline(name, shaderName, vertexFormat, mode, TRANSLUCENT_EFFECT_DEPTH);
    }

    private static RenderPipeline registerPipeline(String name, String shaderName,
                                                   VertexFormat vertexFormat, PrimitiveTopology mode,
                                                   DepthStencilState depthStencilState) {
        var shader = Const.rl("core/" + shaderName);
        RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withLocation(Const.rl(name))
                .withVertexShader(shader)
                .withFragmentShader(shader)
                // 26.3 起采样器与自定义 uniform 通过 BindGroupLayout 声明（ENTITY_SNIPPET 已含 Sampler0/Sampler2，这里显式补齐以免依赖父片段）。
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
        return pipeline;
    }
}
