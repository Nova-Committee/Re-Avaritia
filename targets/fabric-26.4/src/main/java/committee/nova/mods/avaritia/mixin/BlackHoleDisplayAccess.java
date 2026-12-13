package committee.nova.mods.avaritia.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface BlackHoleDisplayAccess {
    @Invoker("setTransformation")
    void avaritia$setTransformation(Transformation transformation);

    @Invoker("setTransformationInterpolationDuration")
    void avaritia$setInterpolationDuration(int ticks);

    @Invoker("setTransformationInterpolationDelay")
    void avaritia$restartInterpolation(int delay);
}
