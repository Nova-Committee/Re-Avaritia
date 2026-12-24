package committee.nova.mods.avaritia.common.entity;

import com.mojang.math.Transformation;
import committee.nova.mods.avaritia.init.mixins.BlackHoleBlockDisplayAccess;
import committee.nova.mods.avaritia.init.mixins.BlackHoleDisplayAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The server drives a short-lived vanilla block display using the original block state. */
public class BlackHoleDebris extends Display.BlockDisplay {
    private static final int KEYFRAME_TICKS = 2;

    private GapingVoidEntity blackHole;
    private Vec3 offset;
    private int flightAge;
    private int flightDuration;

    public BlackHoleDebris(EntityType<?> type, Level level) {
        super(type, level);
    }

    static int flightTicks(double speed) {
        return KEYFRAME_TICKS * Math.max(3, (int) Math.round(12.0 / speed));
    }

    void launch(GapingVoidEntity source, BlockState state, Vec3 position, double speed) {
        blackHole = source;
        offset = position.subtract(source.suctionCenter());
        flightDuration = flightTicks(speed);
        ((BlackHoleBlockDisplayAccess) this).avaritia$setBlockState(state);
        setPos(position);
        ((BlackHoleDisplayAccess) this).avaritia$setInterpolationDuration(KEYFRAME_TICKS);
        updateTransform(0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        if (blackHole == null || blackHole.isRemoved() || ++flightAge > flightDuration + 1) {
            discard();
            return;
        }
        if (flightAge <= flightDuration && flightAge % KEYFRAME_TICKS == 1) {
            ((BlackHoleDisplayAccess) this).avaritia$restartInterpolation(0);
            updateTransform((flightAge + 1.0F) / flightDuration);
        }
    }

    private void updateTransform(float progress) {
        double remaining = 1.0 - progress * (0.64 + 0.36 * progress);
        Vec3 path = blackHole.suctionCenter().add(offset.yRot(progress * 3.7F).scale(remaining)).subtract(position());
        float size = Math.max(0.02F, 0.92F * (1.0F - progress * progress));
        Quaternionf rotation = new Quaternionf().rotateY(6.0F * progress).rotateX(2.7F * progress);
        Vector3f translation = rotation.transform(new Vector3f(-size * 0.5F))
                .add((float) path.x, (float) path.y, (float) path.z);
        ((BlackHoleDisplayAccess) this).avaritia$setTransformation(
                new Transformation(translation, rotation, new Vector3f(size), null));
    }
}
