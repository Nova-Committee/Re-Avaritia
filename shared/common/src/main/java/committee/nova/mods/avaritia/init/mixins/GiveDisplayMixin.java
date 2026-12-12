package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.init.registry.ModTags;
import committee.nova.mods.avaritia.util.ImmortalDropTransfer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class GiveDisplayMixin extends Entity implements ImmortalDropTransfer.Display {
    @Shadow private int age;
    @Shadow private int pickupDelay;
    @Shadow public abstract ItemStack getItem();

    @Unique private ItemStack avaritia$displayStack;
    @Unique private int avaritia$displayAge;

    protected GiveDisplayMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    // Some loaders add the entity before this call and compute its expiry from the stack.
    @Inject(method = "makeFakeItem", at = @At("RETURN"))
    private void avaritia$markDisplay(CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (item.getClass() != ItemEntity.class) return;
        boolean eligible = item instanceof ImmortalDropTransfer.DropRule rule
                ? rule.avaritia$isImmortalDrop() : ImmortalDropTransfer.appliesTo(item, ModTags.IMMORTAL_ITEM);
        if (!eligible) return;
        avaritia$displayStack = getItem();
        avaritia$displayAge = age;
    }

    @Override
    public boolean avaritia$isDisplayCopy() {
        return avaritia$displayStack != null && avaritia$displayStack == getItem()
                && pickupDelay == Short.MAX_VALUE && age == avaritia$displayAge;
    }

    // A save between /give and the first tick would lose the transient marker.
    @Override
    public boolean shouldBeSaved() {
        return !avaritia$isDisplayCopy() && super.shouldBeSaved();
    }
}
