package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.common.entity.ImmortalItemEntity;
import committee.nova.mods.avaritia.init.registry.ModEntities;
import committee.nova.mods.avaritia.init.registry.ModTags;
import committee.nova.mods.avaritia.util.ImmortalDropTransfer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ImmortalDropMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void avaritia$convertImmortalDrop(CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (item instanceof ImmortalItemEntity || !(item.level() instanceof ServerLevel level)
                || !ImmortalDropTransfer.appliesTo(item, ModTags.IMMORTAL_ITEM)) {
            return;
        }

        ImmortalItemEntity replacement = ImmortalItemEntity.create(ModEntities.IMMORTAL.get(), level, item, item.getItem().copy());
        if (ImmortalDropTransfer.replace(item, replacement)) {
            ci.cancel();
        }
    }
}
