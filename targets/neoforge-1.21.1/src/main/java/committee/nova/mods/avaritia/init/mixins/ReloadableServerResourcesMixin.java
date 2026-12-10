package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.core.singularity.SingularityReloadListener;
import committee.nova.mods.avaritia.util.ReloadListenerOrder;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.tags.TagManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2025/5/19 00:22
 * @Description:
 */
@Mixin(ReloadableServerResources.class)
public abstract class ReloadableServerResourcesMixin{

    @Shadow
    @Final
    private TagManager tagManager;

    @Inject(
            at = {@At(value = "RETURN")},
            method = {"listeners"},
            cancellable = true)
    public void avaritia$listeners(CallbackInfoReturnable<List<PreparableReloadListener>> cir) {
        var existing = cir.getReturnValue();
        var ordered = ReloadListenerOrder.insertAfter(existing, tagManager, SingularityReloadListener.INSTANCE);
        if (ordered != existing) cir.setReturnValue(ordered);
    }

}
