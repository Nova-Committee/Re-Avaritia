package committee.nova.mods.avaritia.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import committee.nova.mods.avaritia.common.entity.AcceleratorDisplayEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
//? if forge {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
*///?} else if 1.21.1 {
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
//?}
public class AcceleratorDisplayRender extends EntityRenderer<AcceleratorDisplayEntity> {
    private final Font font;
    private static final float SCALE = 0.02f;

    public AcceleratorDisplayRender(EntityRendererProvider.Context context) {
        super(context);
        this.font = context.getFont();
    }

    @Override
    public void render(AcceleratorDisplayEntity entity, float yaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {

        String text = "x" + entity.getSpeedMultiplier();
        float textWidth = font.width(text) * SCALE / 2;

        // 获取点击的面
        Direction face = entity.getFace();

        // 根据面确定文字的位置和旋转
        drawTextOnFace(poseStack, buffer, text, face, textWidth, packedLight);
    }

    private void drawTextOnFace(PoseStack poseStack, MultiBufferSource buffer, String text,
                                Direction face, float textWidth, int light) {
        poseStack.pushPose();

        // 根据面应用变换，确保文字始终面向玩家
        switch (face) {
            case UP -> {
                // 在顶部面显示，文字面向上方的玩家
                poseStack.translate(0, 0.51, 0);
                poseStack.mulPose(Axis.XP.rotationDegrees(-90));
            }
            case DOWN -> {
                // 在底部面显示，文字面向下方的玩家
                poseStack.translate(0, -0.51, 0);
                poseStack.mulPose(Axis.XP.rotationDegrees(90));
            }
            case NORTH -> {
                // 在北面显示，文字面向北方的玩家
                poseStack.translate(0, 0, -0.51);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
            }
            case SOUTH -> {
                // 在南面显示，文字面向南方的玩家
                poseStack.translate(0, 0, 0.51);
            }
            case WEST -> {
                // 在西面显示，文字面向西方的玩家
                poseStack.translate(-0.51, 0, 0);
                poseStack.mulPose(Axis.YP.rotationDegrees(-90));
            }
            case EAST -> {
                // 在东面显示，文字面向东方的玩家
                poseStack.translate(0.51, 0, 0);
                poseStack.mulPose(Axis.YP.rotationDegrees(90));
            }
        }

        // 应用缩放
        poseStack.scale(SCALE, -SCALE, SCALE);

        // 修正绘制坐标，以居中显示
        float x = -font.width(text) / 2.0f;
        float y = -font.lineHeight / 2.0f;

        font.drawInBatch(text, x, y, 0xFFFFFF, false,
                poseStack.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, light);

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(AcceleratorDisplayEntity entity) {
        return null;
    }
}
