package committee.nova.mods.avaritia.api.iface.item;

import net.minecraft.core.Holder;
//? if <26.1.2 {
/*import net.minecraft.world.item.ItemStack;
*///?} else {
import net.minecraft.world.item.ItemInstance;
//?}
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2024/11/15 14:42
 * @Description: 鑷甫闄勯瓟
 */
public interface InitEnchantItem {
    //? if <26.1.2 {
    /*int getInitEnchantLevel(ItemStack stack, Holder<Enchantment> enchantmentHolder);
    *///?} else {
    int getInitEnchantLevel(ItemInstance stack, Holder<Enchantment> enchantmentHolder);
    //?}
}
