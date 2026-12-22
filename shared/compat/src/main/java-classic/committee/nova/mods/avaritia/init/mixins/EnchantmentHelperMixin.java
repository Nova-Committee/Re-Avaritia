package committee.nova.mods.avaritia.init.mixins;

//? if 1.21.1 {
/*import committee.nova.mods.avaritia.api.iface.item.InitEnchantItem;
import net.minecraft.core.Holder;
*///?} else {
import committee.nova.mods.avaritia.api.iface.InitEnchantItem;
//?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2024/11/15 14:43
 * @Description:
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @Inject(at = @At("RETURN"), method = "getItemEnchantmentLevel", cancellable = true)
    //? if 1.21.1 {
    /*private static void getItemEnchantmentLevel(Holder<Enchantment> enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
    *///?} else {
    private static void getItemEnchantmentLevel(Enchantment enchantment, ItemStack stack,
                                                CallbackInfoReturnable<Integer> cir) {
    //?}
        if (cir.getReturnValueI() == 0 && stack.getItem() instanceof InitEnchantItem item) {
            int level = item.getInitEnchantLevel(stack, enchantment);
            if (level != 0) {
                cir.setReturnValue(level);
            }
        }
    }
}
