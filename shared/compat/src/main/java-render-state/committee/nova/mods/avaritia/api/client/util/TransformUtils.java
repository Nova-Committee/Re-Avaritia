package committee.nova.mods.avaritia.api.client.util;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import committee.nova.mods.avaritia.api.client.model.PerspectiveModelState;
//? if fabric {
/*import committee.nova.mods.avaritia.api.util.math.MathUtils;
import committee.nova.mods.avaritia.api.util.vec.Vector3;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
*///?} else if 1.21.11 {
/*import committee.nova.mods.avaritia.api.utils.math.MathUtils;
import committee.nova.mods.avaritia.api.utils.vec.Vector3;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
*///?} else {
import committee.nova.mods.avaritia.api.utils.math.MathUtils;
import committee.nova.mods.avaritia.api.utils.vec.Vector3;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
//?}
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
//? if fabric {
/*import org.joml.Matrix4fc;
*///?}
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.HashMap;
import java.util.Map;

/**
 * Created by covers1624 on 5/16/2016.
 * This is mostly just extracted from the ForgeBlockStateV1 in 1.10.
 * Credits to Fry.
 * <p>
 * If you have an idea for another transform just make a pull request.
 */
public class TransformUtils {

    public static final PerspectiveModelState IDENTITY = PerspectiveModelState.IDENTITY;
    public static final PerspectiveModelState DEFAULT_BLOCK;
    public static final PerspectiveModelState DEFAULT_ITEM;
    public static final PerspectiveModelState DEFAULT_TOOL;
    public static final PerspectiveModelState DEFAULT_BOW;
    public static final PerspectiveModelState DEFAULT_HANDHELD_ROD;
    public static final PerspectiveModelState DEFAULT_TRIDENT;
    private static final Transformation flipX = new Transformation(null, null, new Vector3f(-1, 1, 1), null);

    static {
        Map<ItemDisplayContext, Transformation> map;
        Transformation thirdPerson;
        Transformation firstPerson;

        //@formatter:off
        map = new HashMap<>();
        thirdPerson =                                   create(0F,2.5F, 0F,75F, 45F, 0F,0.375F );
        map.put(ItemDisplayContext.GUI,                      create(0F,  0F, 0F,30F,225F, 0F,0.625F));
        map.put(ItemDisplayContext.GROUND,                   create(0F,  3F, 0F, 0F,  0F, 0F, 0.25F));
        map.put(ItemDisplayContext.FIXED,                    create(0F,  0F, 0F, 0F,  0F, 0F,  0.5F));
        map.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,  thirdPerson);
        map.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND,   flipLeft(thirdPerson));
        map.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,  create(0F, 0F, 0F, 0F, 45F, 0F, 0.4F));
        map.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND,   create(0F, 0F, 0F, 0F, 225F, 0F, 0.4F));
        DEFAULT_BLOCK = new PerspectiveModelState(ImmutableMap.copyOf(map));

        map = new HashMap<>();
        thirdPerson =                                    create(   0F,  3F,   1F, 0F,  0F, 0F, 0.55F);
        firstPerson =                                    create(1.13F,3.2F,1.13F, 0F,-90F,25F, 0.68F);
        map.put(ItemDisplayContext.GROUND,                    create(   0F,  2F,   0F, 0F,  0F, 0F, 0.5F));
        map.put(ItemDisplayContext.HEAD,                      create(   0F, 13F,   7F, 0F,180F, 0F,   1F));
        map.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,   thirdPerson);
        map.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND,    flipLeft(thirdPerson));
        map.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,   firstPerson);
        map.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND,    flipLeft(firstPerson));
        DEFAULT_ITEM = new PerspectiveModelState(ImmutableMap.copyOf(map));

        map = new HashMap<>();
        map.put(ItemDisplayContext.GROUND,                   create(   0F,  2F,   0F, 0F,  0F, 0F, 0.5F));
        map.put(ItemDisplayContext.FIXED,                    create(   0F,  0F,   0F, 0F,180F, 0F,   1F));
        map.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,  create(   0F,  4F, 0.5F, 0F,-90F, 55,0.85F));
        map.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND,   create(   0F,  4F, 0.5F, 0F, 90F,-55,0.85F));
        map.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,  create(1.13F,3.2F,1.13F, 0F,-90F, 25,0.68F));
        map.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND,   create(1.13F,3.2F,1.13F, 0F, 90F,-25,0.68F));
        DEFAULT_TOOL = new PerspectiveModelState(ImmutableMap.copyOf(map));

        map = new HashMap<>();
        map.put(ItemDisplayContext.GROUND,                   create(   0F,  2F,   0F,  0F,   0F,  0F, 0.5F));
        map.put(ItemDisplayContext.FIXED,                    create(   0F,  0F,   0F, 0F,  180F,  0F,   1F));
        map.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,  create(  -1F, -2F, 2.5F,-80F, 260F,-40F, 0.9F));
        map.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND,   create(  -1F, -2F, 2.5F,-80F,-280F, 40F, 0.9F));
        map.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,  create(1.13F,3.2F,1.13F,  0F, -90F, 25F,0.68F));
        map.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND,   create(1.13F,3.2F,1.13F,  0F,  90F,-25F,0.68F));
        DEFAULT_BOW = new PerspectiveModelState(ImmutableMap.copyOf(map));

        map = new HashMap<>();
        map.put(ItemDisplayContext.GROUND,                   create(0F, 2F,   0F, 0F,  0F,  0F, 0.5F));
        map.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,  create(0F,  4F,2.5F, 0F, 90F, 55F,0.85F));
        map.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND,   create(0F,  4F,2.5F, 0F,-90F,-55F,0.85F));
        map.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,  create(0F,1.6F,0.8F, 0F, 90F, 25F,0.68F));
        map.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND,   create(0F,1.6F,0.8F, 0F,-90F,-25F,0.68F));
        DEFAULT_HANDHELD_ROD = new PerspectiveModelState(ImmutableMap.copyOf(map));

        map = new HashMap<>();
        map.put(ItemDisplayContext.GROUND,                   create(   4F,  4F,   2F,  0F,   0F,  0F, 0.5F));
        map.put(ItemDisplayContext.FIXED,                    create(   0F,  0F,   0F, 0F,  180F,  0F,   1F));
        map.put(ItemDisplayContext.GUI,                      create(0F,  0F, 0F,0F,0F, 0F,1F));
        map.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,  create(  11F, 17F, -2F,0F, 60F,0F, 1F));
        map.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND,   create(  -11F, 17F, 4F,0F,60F, 0F, 1F));
        map.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,  create(-3F,17F,1F,  0F, -90F, 25F,1F));
        map.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND,   create(-15F,17F,1F,  0F,  90F,-25F,1F));
        DEFAULT_TRIDENT = new PerspectiveModelState(ImmutableMap.copyOf(map));
        //@formatter:on
    }

    /**
     * Creates a new TRSRTransformation.
     *
     * @param tx The x transform.
     * @param ty The y transform.
     * @param tz The z transform.
     * @param rx The x Axis rotation.
     * @param ry The y Axis rotation.
     * @param rz The z Axis rotation.
     * @param s  The scale.
     * @return The new TRSRTransformation.
     */
    public static Transformation create(float tx, float ty, float tz, float rx, float ry, float rz, float s) {
        return create(new Vector3f(tx / 16, ty / 16, tz / 16), new Vector3f(rx, ry, rz), new Vector3f(s, s, s));
    }

    /**
     * Creates a new TRSRTransformation.
     *
     * @param transform The transform.
     * @param rotation  The rotation.
     * @param scale     The scale.
     * @return The new TRSRTransformation.
     */
    public static Transformation create(Vector3 transform, Vector3 rotation, Vector3 scale) {
        return create(transform.vector3f(), rotation.vector3f(), scale.vector3f());
    }

    /**
     * Creates a new TRSRTransformation.
     *
     * @param transform The transform.
     * @param rotation  The rotation.
     * @param scale     The scale.
     * @return The new TRSRTransformation.
     */
    public static Transformation create(Vector3f transform, Vector3f rotation, Vector3f scale) {
        return new Transformation(
                transform,
                new Quaternionf().rotationXYZ((float) (rotation.x() * MathUtils.torad), (float) (rotation.y() * MathUtils.torad), (float) (rotation.z() * MathUtils.torad)),
                scale,
                null
        );
    }

    public static Transformation create(ItemTransform transform) {
        //? if 1.21.11 {
        /*if (ItemTransform.NO_TRANSFORM.equals(transform)) return Transformation.identity();
        *///?} else {
        if (ItemTransform.NO_TRANSFORM.equals(transform)) return Transformation.IDENTITY;
        //?}

        return create(transform.translation(), transform.rotation(), transform.scale());
    }

    /**
     * Flips the transform for the left hand.
     *
     * @param transform The right-hand transform.
     * @return The new left-hand transform.
     */
    public static Transformation flipLeft(Transformation transform) {
        return flipX.compose(transform).compose(flipX);
    }

    /**
     * Decompose a vanilla {@link ItemTransforms} into a {@link PerspectiveModelState}.
     *
     * @param itemTransforms the {@link ItemTransforms} to decompose.
     * @return The {@link PerspectiveModelState}
     */
    public static PerspectiveModelState stateFromItemTransforms(ItemTransforms itemTransforms) {
        if (itemTransforms == ItemTransforms.NO_TRANSFORMS) return IDENTITY;

        ImmutableMap.Builder<ItemDisplayContext, Transformation> map = ImmutableMap.builder();

        for (ItemDisplayContext value : ItemDisplayContext.values()) {
            map.put(value, create(itemTransforms.getTransform(value)));
        }

        return new PerspectiveModelState(map.build());
    }

    public static Transformation create(Vector3fc transform, Vector3fc rotation, Vector3fc scale) {
        return create(new Vector3f(transform), new Vector3f(rotation), new Vector3f(scale));
    }

    /**
     * Applies standard lefty flip to a {@link PoseStack}.
     *
     * @param pStack The {@link PoseStack} to apply to.
     */
    public static void applyLeftyFlip(PoseStack pStack) {
        if (!pStack.isEmpty()) {
            //? if fabric {
            /*Matrix4fc flip = flipX.getMatrix();
            Matrix3f flipNormal = new Matrix3f(flipX.getMatrixCopy()).normal();
            *///?}
            Matrix4f tMat = pStack.last().pose();
            Matrix3f nMat = pStack.last().normal();

            //? if fabric {
            /*tMat.mulLocal(flip);
            tMat.mul(flip);
            nMat.mulLocal(flipNormal);
            nMat.mul(flipNormal);
            *///?} else {
            tMat.mulLocal(flipX.getMatrix());
            tMat.mul(flipX.getMatrix());
            nMat.mulLocal(flipX.getNormalMatrix());
            nMat.mul(flipX.getNormalMatrix());
            //?}

            pStack.last().pose().mul(tMat);
            pStack.last().normal().mul(nMat);
        }
    }
}
