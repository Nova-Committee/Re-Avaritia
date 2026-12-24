package committee.nova.mods.avaritia.init.mixins;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.BlockDisplay.class)
public interface BlackHoleBlockDisplayAccess {
    @Invoker("setBlockState")
    void avaritia$setBlockState(BlockState state);
}
