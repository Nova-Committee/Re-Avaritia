package committee.nova.mods.avaritia.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.client.shader.AvaritiaRenderTypes;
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
        double size = entity.getScale(entity.getAge()) * BlackHoleVisual.BILLBOARD_SCALE;
        return entity.shouldRender(x, y, z) && frustum.isVisible(BlackHoleVisual.bounds(entity.position(), size));
    }

    @Override
    public void render(@NotNull GapingVoidEntity entity, float yaw, float partialTicks, @NotNull PoseStack stack,
                       @NotNull MultiBufferSource buffers, int light) {
        float age = entity.getAge() + partialTicks;
        float size = (float) entity.getScale(age) * BlackHoleVisual.BILLBOARD_SCALE;
        var orientation = entityRenderDispatcher.cameraOrientation();
        int color = BlackHoleVisual.diskColor(orientation, BlackHoleVisual.lifetimeProgress(age, GapingVoidEntity.maxLifetime));
        int timing = BlackHoleVisual.diskTiming(age, BlackHoleVisual.lateFade(age, GapingVoidEntity.maxLifetime));
        stack.pushPose();
        stack.translate(0.0, BlackHoleVisual.displayHeight(size), 0.0);
        stack.mulPose(orientation);
        stack.scale(size, size, size);
        quad(buffers.getBuffer(AvaritiaRenderTypes.BLACK_HOLE_SHADOW), stack.last(), color, timing);
        quad(buffers.getBuffer(AvaritiaRenderTypes.BLACK_HOLE_RENDER_TYPE), stack.last(), color, timing);
        stack.popPose();
        super.render(entity, yaw, partialTicks, stack, buffers, light);
    }

    private static void quad(VertexConsumer vertices, PoseStack.Pose pose, int color, int timing) {
        vertex(vertices, pose, -1.0F, -1.0F, color, timing);
        vertex(vertices, pose, 1.0F, -1.0F, color, timing);
        vertex(vertices, pose, 1.0F, 1.0F, color, timing);
        vertex(vertices, pose, -1.0F, 1.0F, color, timing);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, int color, int timing) {
        consumer.vertex(pose.pose(), x, y, 0.0F)
                .color(color >>> 24, color >>> 16 & 255, color >>> 8 & 255, color & 255)
                .uv((x + 1.0F) * 0.5F, (y + 1.0F) * 0.5F)
                .overlayCoords(timing)
                .uv2(BlackHoleVisual.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
                .endVertex();
    }
}
