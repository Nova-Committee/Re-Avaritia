package committee.nova.mods.avaritia.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.client.render.mesh.SimpleMesh;
import committee.nova.mods.avaritia.client.shader.AvaritiaRenderTypes;
import committee.nova.mods.avaritia.common.entity.GapingVoidEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import committee.nova.mods.avaritia.client.compat.IrisCompat;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class GapingVoidRender extends EntityRenderer<GapingVoidEntity, GapingVoidRender.State> {
    private static final SimpleMesh QUAD = new SimpleMesh(List.of(
            new SimpleMesh.Vertex(-1.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F),
            new SimpleMesh.Vertex(1.0F, -1.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F),
            new SimpleMesh.Vertex(1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F),
            new SimpleMesh.Vertex(-1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F)));

    public GapingVoidRender(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public @NotNull State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(@NotNull GapingVoidEntity entity, @NotNull State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        entity.updateRenderProgress(partialTicks);
        state.voidAge = entity.getAge() + partialTicks;
        state.absorption = entity.getRenderAbsorptionProgress();
        state.evaporation = entity.getRenderEvaporationProgress();
    }

    @Override
    protected @NotNull AABB getBoundingBoxForCulling(GapingVoidEntity entity, float partialTicks) {
        double size = GapingVoidEntity.getVoidScale(entity.getAge() + partialTicks) * BlackHoleVisual.BILLBOARD_SCALE;
        return BlackHoleVisual.bounds(entity.position(), size);
    }

    public @NotNull Identifier getTextureLocation(@NotNull GapingVoidEntity entity) {
        return Res.VOID;
    }

    @Override
    public void submit(@NotNull State state, @NotNull PoseStack stack, @NotNull SubmitNodeCollector output,
                       @NotNull CameraRenderState cameraState) {
        float size = (float) GapingVoidEntity.getVoidScale(state.voidAge) * BlackHoleVisual.BILLBOARD_SCALE;
        int color = BlackHoleVisual.diskColor(cameraState.orientation, state.absorption);
        int timing = BlackHoleVisual.diskTiming(state.voidAge, state.evaporation);
        stack.pushPose();
        stack.translate(0.0, BlackHoleVisual.displayHeight(size), 0.0);
        stack.rotate(cameraState.orientation);
        stack.scale(size, size, size);
        if (IrisCompat.shouldDisableCosmicEffects()) {
            output.submitCustomGeometry(stack, AvaritiaRenderTypes.VOID,
                    (pose, vertices) -> QUAD.render(pose, vertices, 0xFFFFFFFF, BlackHoleVisual.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        } else {
            submitDisk(stack, output, color, timing);
        }
        stack.popPose();
        super.submit(state, stack, output, cameraState);
    }

    private static void submitDisk(PoseStack stack, SubmitNodeCollector output, int color, int timing) {
        output.submitCustomGeometry(stack, AvaritiaRenderTypes.BLACK_HOLE_SHADOW,
                (pose, vertices) -> QUAD.render(pose, vertices, color, BlackHoleVisual.FULL_BRIGHT, timing));
        output.submitCustomGeometry(stack, AvaritiaRenderTypes.BLACK_HOLE,
                (pose, vertices) -> QUAD.render(pose, vertices, color, BlackHoleVisual.FULL_BRIGHT, timing));
    }

    public static class State extends EntityRenderState {
        private float voidAge;
        private float absorption;
        private float evaporation;
    }
}
