package committee.nova.mods.avaritia.common.entity;

import com.mojang.math.Transformation;
import committee.nova.mods.avaritia.mixin.BlackHoleBlockDisplayAccess;
import committee.nova.mods.avaritia.mixin.BlackHoleDisplayAccess;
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
    private static final int FLIGHT_TICKS = 24;

    private GapingVoidEntity blackHole;
    private Vec3 offset;
    private int flightAge;

    public BlackHoleDebris(EntityType<?> type, Level level) {
        super(type, level);
    }

    void launch(GapingVoidEntity source, BlockState state, Vec3 position) {
        blackHole = source;
        offset = position.subtract(source.suctionCenter());
        ((BlackHoleBlockDisplayAccess) this).avaritia$setBlockState(state);
        setPos(position);
        updateTransform(0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        if (blackHole == null || blackHole.isRemoved() || ++flightAge >= FLIGHT_TICKS) {
            discard();
            return;
        }
        float progress = (float) flightAge / FLIGHT_TICKS;
        double remaining = 1.0 - progress * (0.64 + 0.36 * progress);
        setPos(blackHole.suctionCenter().add(offset.yRot(progress * 3.7F).scale(remaining)));
        updateTransform(progress);
    }

    private void updateTransform(float progress) {
        float size = 0.92F * (1.0F - progress * progress);
        Quaternionf rotation = new Quaternionf().rotateY(6.0F * progress).rotateX(2.7F * progress);
        Vector3f centerOffset = rotation.transform(new Vector3f(-size * 0.5F));
        ((BlackHoleDisplayAccess) this).avaritia$setTransformation(
                new Transformation(centerOffset, rotation, new Vector3f(size), null));
    }
}
