package committee.nova.mods.avaritia.init.mixins.compat.ae2;

import appeng.api.config.Actionable;
import appeng.me.storage.NetworkStorage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import committee.nova.mods.avaritia.init.compat.ae2.StorageListing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "appeng.me.storage.NetworkStorage", remap = false)
abstract class NetworkIterationMixin {
    @Shadow
    private boolean diveList(Actionable mode) {
        throw new AssertionError();
    }

    @WrapOperation(method = "getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", at = @At(value = "INVOKE",
            target = "Lappeng/me/storage/NetworkStorage;diveIteration(Lappeng/api/config/Actionable;)Z", remap = false))
    private boolean avaritia$allowSiblingPartitions(NetworkStorage network, Actionable mode, Operation<Boolean> original) {
        // AE2 15 marks the entire pass before the outer bus filters. Its ordinary transfer guard
        // checks only the active stack and pairs with the same surface() call on successful entry.
        return StorageListing.beginPartitionReplay(network) ? diveList(mode) : original.call(network, mode);
    }
}
