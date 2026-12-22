package committee.nova.mods.avaritia.api.common.enchant;

import committee.nova.mods.avaritia.init.registry.ModTooltips;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;
//? if >=1.21.11 {
import java.util.function.Consumer;
//?}

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2025/5/17 13:31
 * @Description:
 */
public class InitEnchantment {
    private final ResourceKey<Enchantment> enchantment;
    private final int level;

    public InitEnchantment(ResourceKey<Enchantment> enchantment, int level) {
        this.enchantment = enchantment;
        this.level = level;
    }

    //? if 1.21.1 {
    /*public void appendHoverText(Item.TooltipContext context, List<Component> tooltipComponents) {
    *///?} else {
    public void appendHoverText(Item.TooltipContext context, Consumer<Component> tooltipComponents) {
    //?}
        HolderLookup.Provider registries = context.registries();
        if (registries != null) {
            HolderLookup.RegistryLookup<Enchantment> registrylookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
            //? if 1.21.1 {
            /*registrylookup.get(this.enchantment).ifPresent((holder) -> tooltipComponents.add(ModTooltips.INIT_ENCHANT.args(Enchantment.getFullname(holder, this.level)).build()));
            *///?} else {
            registrylookup.get(this.enchantment).ifPresent((holder) -> tooltipComponents.accept(ModTooltips.INIT_ENCHANT.args(Enchantment.getFullname(holder, this.level)).build()));
            //?}
        }
    }

    public int getLevel(Holder<Enchantment> enchantment) {
        return enchantment.is(this.enchantment) ? this.level : 0;
    }
}
