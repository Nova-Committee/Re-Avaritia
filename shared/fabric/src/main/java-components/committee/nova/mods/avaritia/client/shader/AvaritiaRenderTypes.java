package committee.nova.mods.avaritia.client.shader;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//? if 26.3 {
/*import com.mojang.renderpearl.api.vertex.VertexFormat;
*///?} else {
import com.mojang.blaze3d.vertex.VertexFormat;
//?}
import committee.nova.mods.avaritia.Avaritia;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.api.util.RenderUtils;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2025/5/21 00:31
 * @Description:
 */
public class AvaritiaRenderTypes {
    public static RenderType VOID = AvaritiaRenderTypeHelper.entityCutoutNoCull("void_hemisphere", Res.VOID);

    public static RenderType VOID_HALO = AvaritiaRenderTypeHelper.entityTranslucent("void_halo", Res.VOID_HALO);

    public static RenderType COSMIC = AvaritiaRenderTypeHelper.entityTranslucentNoCullViewOffset("cosmic", RenderUtils.COSMIC_TEXTURE_ISOLATED);

    public static RenderType COSMIC_ARMOR = AvaritiaRenderTypeHelper.entityTranslucentNoCullViewOffset("cosmic_armor", RenderUtils.COSMIC_TEXTURE_ISOLATED);

    public static final RenderType BLADE_SLASH = AvaritiaRenderTypeHelper.textSeeThrough("blade_slash", Res.BLADE_SLASH);

    public static RenderType Glow(Identifier Identifier) {
        return AvaritiaRenderTypeHelper.entityTranslucentNoCullViewOffset("glow", Identifier);
    }

    public static RenderType WingGlow(Identifier Identifier) {
        return AvaritiaRenderTypeHelper.armorGlow("wing_glow", Identifier);
    }

    public static RenderType HELL = AvaritiaRenderTypeHelper.entityTranslucentNoCullViewOffset("hell", RenderUtils.COSMIC_TEXTURE_ISOLATED);

    public static RenderType ETERNAL = AvaritiaRenderTypeHelper.entityTranslucentNoCullViewOffset("eternal", RenderUtils.COSMIC_TEXTURE_ISOLATED);

    public static RenderType UNSTABLE = AvaritiaRenderTypeHelper.entityTranslucentNoCullViewOffset("unstable", RenderUtils.COSMIC_TEXTURE_ISOLATED);

    public static RenderType BLACK_HOLE_SHADOW;
    public static RenderType BLACK_HOLE = AvaritiaRenderTypeHelper.entityTranslucentNoCullViewOffset("black_hole", Res.VOID);

    public static RenderType TRIDENT = AvaritiaRenderTypeHelper.entityCutoutNoCull("infinity_trident", Res.TRIDENT_TEX);
    public static RenderType SHIELD_OBJ = AvaritiaRenderTypeHelper.entityCutoutNoCull("shield_obj", Res.INFINITY_SHIELD_MODEL_TEX);

    public static void reloadEffectTypes() {
        COSMIC = AvaritiaRenderTypeHelper.textured("cosmic", AvaritiaShaders.COSMIC_SHADER, RenderUtils.COSMIC_TEXTURE_ISOLATED, true, true, true, true);
        COSMIC_ARMOR = AvaritiaRenderTypeHelper.textured("cosmic_armor", AvaritiaShaders.COSMIC_ARMOR_SHADER, RenderUtils.COSMIC_TEXTURE_ISOLATED, true, true, true, true);
        HELL = AvaritiaRenderTypeHelper.textured("hell", AvaritiaShaders.HELL_SHADER, RenderUtils.COSMIC_TEXTURE_ISOLATED, true, true, true, true);
        ETERNAL = AvaritiaRenderTypeHelper.textured("eternal", AvaritiaShaders.ETERNAL_SHADER, RenderUtils.COSMIC_TEXTURE_ISOLATED, true, true, true, true);
        UNSTABLE = AvaritiaRenderTypeHelper.textured("unstable", AvaritiaShaders.UNSTABLE_SHADER, RenderUtils.COSMIC_TEXTURE_ISOLATED, true, true, true, true);
        BLACK_HOLE_SHADOW = RenderType.create("black_hole_shadow",
                //? if 26.3 {
                /*RenderSetup.builder(AvaritiaShaders.BLACK_HOLE_SHADOW_SHADER).createRenderSetup());
                *///?} else {
                RenderSetup.builder(stage -> AvaritiaShaders.BLACK_HOLE_SHADOW_SHADER).createRenderSetup());
                //?}
        BLACK_HOLE = RenderType.create("black_hole",
                //? if 26.3 {
                /*RenderSetup.builder(AvaritiaShaders.BLACK_HOLE_SHADER).sortOnUpload().createRenderSetup());
                *///?} else {
                RenderSetup.builder(stage -> AvaritiaShaders.BLACK_HOLE_SHADER).sortOnUpload().createRenderSetup());
                //?}
    }
}
