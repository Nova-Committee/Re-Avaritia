package committee.nova.mods.avaritia.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.client.shader.AvaritiaRenderTypes;
import committee.nova.mods.avaritia.common.entity.BlackHoleLifecycle;
import committee.nova.mods.avaritia.common.entity.GapingVoidEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class GapingVoidRender extends EntityRenderer<GapingVoidEntity> {
    public GapingVoidRender(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull GapingVoidEntity entity) {
        return Res.VOID;
    }

    @Override
    public boolean shouldRender(GapingVoidEntity entity, Frustum frustum, double x, double y, double z) {
        double size = BlackHoleVisual.size(entity.renderAge(0.0F), entity.evaporationProgress(0.0F));
        return entity.shouldRender(x, y, z) && frustum.isVisible(BlackHoleVisual.bounds(entity.suctionCenter(), size));
    }

    @Override
    public void render(@NotNull GapingVoidEntity entity, float yaw, float partialTicks, @NotNull PoseStack stack,
                       @NotNull MultiBufferSource buffers, int light) {
        float age = entity.renderAge(partialTicks);
        float size = BlackHoleVisual.size(age, entity.evaporationProgress(partialTicks));
        var orientation = entityRenderDispatcher.cameraOrientation();
        int timing = BlackHoleVisual.timing(age, entity.evaporationProgress(partialTicks));
        stack.pushPose();
        stack.translate(0.0, BlackHoleLifecycle.CENTER_HEIGHT, 0.0);
        stack.mulPose(orientation);
        stack.scale(size, size, size);
        quad(buffers.getBuffer(AvaritiaRenderTypes.BLACK_HOLE_SHADOW), stack.last(), timing);
        quad(buffers.getBuffer(AvaritiaRenderTypes.BLACK_HOLE_RENDER_TYPE), stack.last(), timing);
        stack.popPose();
        super.render(entity, yaw, partialTicks, stack, buffers, light);
    }

    private static void quad(VertexConsumer vertices, PoseStack.Pose pose, int timing) {
        vertex(vertices, pose, -1.0F, -1.0F, timing);
        vertex(vertices, pose, 1.0F, -1.0F, timing);
        vertex(vertices, pose, 1.0F, 1.0F, timing);
        vertex(vertices, pose, -1.0F, 1.0F, timing);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, int timing) {
        //? if 1.21.1 {
        /*consumer.addVertex(pose, x, y, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv((x + 1.0F) * 0.5F, (y + 1.0F) * 0.5F)
                .setOverlay(timing)
                .setLight(BlackHoleVisual.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
        *///?} else {
        consumer.vertex(pose.pose(), x, y, 0.0F)
                .color(255, 255, 255, 255)
                .uv((x + 1.0F) * 0.5F, (y + 1.0F) * 0.5F)
                .overlayCoords(timing)
                .uv2(BlackHoleVisual.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
                .endVertex();
        //?}
    }
}
