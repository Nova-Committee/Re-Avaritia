package committee.nova.mods.avaritia.init.mixins.compat.ae2;

import appeng.api.storage.MEStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "appeng.me.storage.DelegatingMEInventory", remap = false)
public interface DelegatingMEInventoryAccess {
    @Invoker("getDelegate")
    MEStorage avaritia$getDelegate();
}
