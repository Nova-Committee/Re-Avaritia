package committee.nova.mods.avaritia.init.mixins.compat.ae2;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "appeng.me.storage.MEInventoryHandler", remap = false)
public interface MEInventoryHandlerAccess {
    @Accessor("voidOverflow")
    boolean avaritia$voidsOverflow();
}
