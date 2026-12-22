package committee.nova.mods.avaritia.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.client.render.mesh.SimpleMesh;
import committee.nova.mods.avaritia.client.shader.AvaritiaRenderTypes;
import committee.nova.mods.avaritia.common.entity.BlackHoleLifecycle;
import committee.nova.mods.avaritia.common.entity.GapingVoidEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
//? if 1.21.11 {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?} else {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
//? if fabric {
/*import committee.nova.mods.avaritia.client.compat.IrisCompat;
import net.minecraft.client.renderer.texture.OverlayTexture;
*///?}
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
        state.voidAge = entity.renderAge(partialTicks);
        state.evaporation = entity.evaporationProgress(partialTicks);
    }

    @Override
    //? if <26.3 {
    /*protected @NotNull AABB getBoundingBoxForCulling(GapingVoidEntity entity) {
    *///?} else {
    protected @NotNull AABB getBoundingBoxForCulling(GapingVoidEntity entity, float partialTicks) {
    //?}
        double size = BlackHoleVisual.size(entity.renderAge(0.0F), entity.evaporationProgress(0.0F));
        return BlackHoleVisual.bounds(entity.suctionCenter(), size);
    }

    public @NotNull Identifier getTextureLocation(@NotNull GapingVoidEntity entity) {
        return Res.VOID;
    }

    @Override
    public void submit(@NotNull State state, @NotNull PoseStack stack, @NotNull SubmitNodeCollector output,
                       @NotNull CameraRenderState cameraState) {
        float size = BlackHoleVisual.size(state.voidAge, state.evaporation);
        int timing = BlackHoleVisual.timing(state.voidAge, state.evaporation);
        stack.pushPose();
        stack.translate(0.0, BlackHoleLifecycle.CENTER_HEIGHT, 0.0);
        //? if <26.3 {
        /*stack.mulPose(cameraState.orientation);
        *///?} else {
        stack.rotate(cameraState.orientation);
        //?}
        stack.scale(size, size, size);
        //? if fabric {
        /*if (IrisCompat.shouldDisableCosmicEffects()) {
            output.submitCustomGeometry(stack, AvaritiaRenderTypes.VOID,
                    (pose, vertices) -> QUAD.render(pose, vertices, 0xFFFFFFFF, BlackHoleVisual.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        } else {
            submitCore(stack, output, timing);
        }
        *///?} else {
        submitCore(stack, output, timing);
        //?}
        stack.popPose();
        super.submit(state, stack, output, cameraState);
    }

    private static void submitCore(PoseStack stack, SubmitNodeCollector output, int timing) {
        output.submitCustomGeometry(stack, AvaritiaRenderTypes.BLACK_HOLE_SHADOW,
                (pose, vertices) -> QUAD.render(pose, vertices, 0xFFFFFFFF, BlackHoleVisual.FULL_BRIGHT, timing));
        output.submitCustomGeometry(stack, AvaritiaRenderTypes.BLACK_HOLE,
                (pose, vertices) -> QUAD.render(pose, vertices, 0xFFFFFFFF, BlackHoleVisual.FULL_BRIGHT, timing));
    }

    public static class State extends EntityRenderState {
        private float voidAge;
        private float evaporation;
    }
}
