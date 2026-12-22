//? if >=1.21.11 {
//? if fabric {
/*package committee.nova.mods.avaritia.init.mixins;
*///?} else {
package committee.nova.mods.avaritia.mixin;
//?}

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Enchantment.class)
public abstract class HorseArmorFrostWalkerMixin {
    // Enchantment checks the slot again before evaluating its location predicates and tracking active effects.
    @ModifyExpressionValue(method = "runLocationChangedEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;matchingSlot(Lnet/minecraft/world/entity/EquipmentSlot;)Z"))
    private boolean avaritia$allowHorseFrost(boolean matches, ServerLevel level, int rank, EnchantedItemInUse item, LivingEntity entity) {
        if (matches || item.inSlot() != EquipmentSlot.BODY || !(entity instanceof Horse) || item.owner() != entity
                || !item.itemStack().is(ModItems.neutron_horse_armor.get())
                || !entity.getItemBySlot(EquipmentSlot.BODY).is(ModItems.neutron_horse_armor.get())) return matches;
        var frost = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FROST_WALKER).orElse(null);
        return frost != null && frost.value() == (Object) this;
    }
}
//?}
