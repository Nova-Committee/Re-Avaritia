package committee.nova.mods.avaritia.client.render.item;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.client.shader.AvaritiaShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class CompressedChestItemRender extends BlockEntityWithoutLevelRenderer {
    private static final Material CHEST = new Material(Sheets.CHEST_SHEET, Const.rl("block/chest/compressed_chest"));
    private static final RenderType GUI_CUTOUT = RenderType.create("avaritia_compressed_chest_gui",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(() -> AvaritiaShaders.COMPRESSED_CHEST_GUI))
                    .setTextureState(new RenderStateShard.TextureStateShard(Sheets.CHEST_SHEET, false, false))
                    .setCullState(RenderStateShard.NO_CULL)
                    .setOverlayState(RenderStateShard.OVERLAY)
                    .createCompositeState(true));

    private final ModelPart model = ChestRenderer.createSingleBodyLayer().bakeRoot();

    public CompressedChestItemRender(Minecraft minecraft) {
        super(minecraft.getBlockEntityRenderDispatcher(), minecraft.getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffers, int packedLight, int packedOverlay) {
        // A legacy Material caches the first render type it is given.
        RenderType renderType = context == ItemDisplayContext.GUI ? GUI_CUTOUT : RenderType.entityCutout(CHEST.atlasLocation());
        var consumer = CHEST.sprite().wrap(buffers.getBuffer(renderType));
        model.render(poseStack, consumer, packedLight, packedOverlay);
    }
}
