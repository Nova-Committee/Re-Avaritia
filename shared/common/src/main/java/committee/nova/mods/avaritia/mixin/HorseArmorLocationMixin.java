//? if >=1.21.11 {
//? if fabric {
/*package committee.nova.mods.avaritia.init.mixins;
*///?} else {
package committee.nova.mods.avaritia.mixin;
//?}

import committee.nova.mods.avaritia.common.item.misc.NeutronHorseArmorItem;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Supplement the location visitors only. Damage and other enchantment queries keep their original slot filter. */
@Mixin(EnchantmentHelper.class)
public abstract class HorseArmorLocationMixin {
    @Inject(method = "runLocationChangedEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("RETURN"))
    private static void avaritia$onMove(ServerLevel level, LivingEntity entity, CallbackInfo ci) {
        if (entity instanceof Horse) {
            avaritia$horseFrost(entity, entity.getItemBySlot(EquipmentSlot.BODY), EquipmentSlot.BODY, true);
        }
    }

    @Inject(method = "runLocationChangedEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("RETURN"))
    private static void avaritia$onEquip(ServerLevel level, ItemStack stack, LivingEntity entity, EquipmentSlot slot, CallbackInfo ci) {
        avaritia$horseFrost(entity, stack, slot, true);
    }

    @Inject(method = "stopLocationBasedEffects(Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("RETURN"))
    private static void avaritia$onStop(LivingEntity entity, CallbackInfo ci) {
        if (entity instanceof Horse) {
            avaritia$horseFrost(entity, entity.getItemBySlot(EquipmentSlot.BODY), EquipmentSlot.BODY, false);
        }
    }

    @Inject(method = "stopLocationBasedEffects(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("RETURN"))
    private static void avaritia$onUnequip(ItemStack stack, LivingEntity entity, EquipmentSlot slot, CallbackInfo ci) {
        // Equipment changes pass the previous stack after the horse's slot has already changed.
        avaritia$horseFrost(entity, stack, slot, false);
    }

    @Unique
    private static void avaritia$horseFrost(LivingEntity entity, ItemStack stack, EquipmentSlot slot, boolean activate) {
        if (slot != EquipmentSlot.BODY || !(entity instanceof Horse) || !(entity.level() instanceof ServerLevel level)
                || !stack.is(ModItems.neutron_horse_armor.get()) || !(stack.getItem() instanceof NeutronHorseArmorItem armor)) return;
        var frost = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FROST_WALKER).orElse(null);
        // A data pack may already enable BODY, in which case vanilla handled this call.
        if (frost == null || frost.value().matchingSlot(slot)) return;
        int rank = armor.getInitEnchantLevel(stack, frost);
        if (rank <= 0) return;
        var item = new EnchantedItemInUse(stack, slot, entity);
        if (activate) {
            frost.value().runLocationChangedEffects(level, rank, item, entity);
        } else {
            frost.value().stopLocationBasedEffects(rank, item, entity);
        }
    }
}
//?}
