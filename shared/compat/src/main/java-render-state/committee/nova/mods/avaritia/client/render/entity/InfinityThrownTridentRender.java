package committee.nova.mods.avaritia.client.render.entity;

import committee.nova.mods.avaritia.Const;

import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.client.render.mesh.SimpleMesh;
import committee.nova.mods.avaritia.client.render.mesh.SimpleObjMeshLoader;
import committee.nova.mods.avaritia.client.shader.AvaritiaRenderTypes;
import committee.nova.mods.avaritia.common.entity.InfinityThrownTrident;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
//? if 1.21.11 {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?} else {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class InfinityThrownTridentRender extends EntityRenderer<InfinityThrownTrident, ThrownTridentRenderState> {
    private static final Logger LOGGER = LoggerFactory.getLogger(InfinityThrownTridentRender.class);
    private final Map<String, SimpleMesh> tridentModel;

    public InfinityThrownTridentRender(EntityRendererProvider.Context context) {
        super(context);
        this.tridentModel = SimpleObjMeshLoader.load(Identifier.fromNamespaceAndPath(Const.MOD_ID, "models/infinity_trident.obj"), true);

        if (tridentModel.isEmpty()) {
            LOGGER.error("Failed to load trident OBJ model!");
        } else {
            LOGGER.info("Loaded trident models: {}", tridentModel.keySet());
        }
    }

    @Override
    public void submit(ThrownTridentRenderState state, PoseStack poseStack, SubmitNodeCollector output, CameraRenderState cameraState) {
        poseStack.pushPose();

        //? if <26.3 {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot));

        poseStack.mulPose(Axis.XP.rotationDegrees(0));
        *///?} else {
        poseStack.rotate(Axis.YP.rotationDegrees(state.yRot));
        poseStack.rotate(Axis.ZP.rotationDegrees(state.xRot));

        poseStack.rotate(Axis.XP.rotationDegrees(0));
        //?}
        output.submitCustomGeometry(poseStack, AvaritiaRenderTypes.TRIDENT,
                (poseState, vertexConsumer) -> this.tridentModel.values().forEach(model ->
                        model.render(poseState, vertexConsumer, 0xFFFFFFFF, 0, OverlayTexture.NO_OVERLAY)));

        poseStack.popPose();
        super.submit(state, poseStack, output, cameraState);
    }

    @Override
    public ThrownTridentRenderState createRenderState() {
        return new ThrownTridentRenderState();
    }

    @Override
    public void extractRenderState(InfinityThrownTrident entity, ThrownTridentRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.isFoil = false;
    }

    public @NotNull Identifier getTextureLocation(@NotNull InfinityThrownTrident thrownTrident) {
        return Res.TRIDENT_TEX;
    }
}
