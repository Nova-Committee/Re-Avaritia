package committee.nova.mods.avaritia.init.mixins;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface BlackHoleDisplayAccess {
    @Invoker("setTransformation")
    void avaritia$setTransformation(Transformation transformation);

    //? if 1.20.1 {
    /*@Invoker("setInterpolationDuration")
    *///?} else {
    @Invoker("setTransformationInterpolationDuration")
    //?}
    void avaritia$setInterpolationDuration(int ticks);

    //? if 1.20.1 {
    /*@Invoker("setInterpolationDelay")
    *///?} else {
    @Invoker("setTransformationInterpolationDelay")
    //?}
    void avaritia$restartInterpolation(int delay);
}
