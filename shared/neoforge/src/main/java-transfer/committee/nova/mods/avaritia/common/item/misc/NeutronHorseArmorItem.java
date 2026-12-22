package committee.nova.mods.avaritia.common.item.misc;

import committee.nova.mods.avaritia.api.iface.item.ImmortalDropItem;
import committee.nova.mods.avaritia.init.registry.ModItems;

import committee.nova.mods.avaritia.api.common.enchant.InitEnchantment;
import committee.nova.mods.avaritia.api.iface.item.InitEnchantItem;
import committee.nova.mods.avaritia.init.registry.ModEnchants;
import committee.nova.mods.avaritia.init.registry.ModRarities;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

import static committee.nova.mods.avaritia.init.registry.ModArmorMaterial.infinity_horse_armor;

public class NeutronHorseArmorItem extends Item implements InitEnchantItem, ImmortalDropItem {
    private final InitEnchantment FROST_WALKER = new InitEnchantment(ModEnchants.FROST_WALKER, 10);
    private final InitEnchantment ALL_DAMAGE_PROTECTION = new InitEnchantment(Enchantments.PROTECTION, 10);
    private final InitEnchantment FALL_PROTECTION = new InitEnchantment(Enchantments.FEATHER_FALLING, 10);
    public NeutronHorseArmorItem() {
        super(ModItems.properties()
                .horseArmor(infinity_horse_armor)
                .stacksTo(1)
                .rarity(ModRarities.RARE)
                .fireResistant()
                .setNoCombineRepair());
    }

    @Override
    public boolean supportsEnchantment(@NonNull ItemStack stack, @NonNull Holder<Enchantment> enchantment) {
        return true;
    }

    @Override
    //? if 1.21.11 {
    /*public int getEnchantmentLevel(@NonNull ItemStack stack, @NonNull Holder<Enchantment> enchantment) {
    *///?} else {
    public int getEnchantmentLevel(@NonNull ItemInstance stack, @NonNull Holder<Enchantment> enchantment) {
    //?}
        return 10;
    }


    @Override
    public boolean isFoil(@NotNull ItemStack pStack) {
        return false;
    }

    @Nullable
    @Override
    //? if 1.21.11 {
    /*public int getInitEnchantLevel(ItemStack stack, Holder<Enchantment> enchantmentHolder) {
    *///?} else {
    public int getInitEnchantLevel(ItemInstance stack, Holder<Enchantment> enchantmentHolder) {
    //?}
        if (enchantmentHolder.is(ModEnchants.FROST_WALKER)) {
            return 10;
        }else if (enchantmentHolder.is(Enchantments.PROTECTION)) {
            return 10;
        }else if (enchantmentHolder.is(Enchantments.FEATHER_FALLING)) {
            return 10;
        }
        return 0;
    }


    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NonNull TooltipDisplay display, @NonNull Consumer<Component> builder,
                                @NotNull TooltipFlag isAdvanced) {
        this.FROST_WALKER.appendHoverText(context, builder);
        this.ALL_DAMAGE_PROTECTION.appendHoverText(context, builder);
        this.FALL_PROTECTION.appendHoverText(context, builder);
    }
}
