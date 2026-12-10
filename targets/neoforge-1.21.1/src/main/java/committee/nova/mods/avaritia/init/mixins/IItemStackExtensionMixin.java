package committee.nova.mods.avaritia.init.mixins;

import committee.nova.mods.avaritia.api.iface.item.InitEnchantItem;
import committee.nova.mods.avaritia.util.InnateEnchantments;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IItemStackExtension.class)
public interface IItemStackExtensionMixin {

    @Inject(method = "getAllEnchantments", at = @At("RETURN"), cancellable = true)
    default void onGetAllEnchantments(HolderLookup.RegistryLookup<Enchantment> lookup, CallbackInfoReturnable<ItemEnchantments> cir) {

        if (!((Object) this instanceof ItemStack stack) || !(stack.getItem() instanceof InitEnchantItem item)) {
            return;
        }
        cir.setReturnValue(InnateEnchantments.merge(stack, item, lookup, cir.getReturnValue()));
    }
}
