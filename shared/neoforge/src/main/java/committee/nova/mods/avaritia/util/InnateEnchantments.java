package committee.nova.mods.avaritia.util;

import committee.nova.mods.avaritia.api.iface.item.InitEnchantItem;
//? if >=1.21.11 {
import committee.nova.mods.avaritia.common.item.tools.infinity.InfinitySpearItem;
//?}
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class InnateEnchantments {
    private static final Map<HolderLookup.RegistryLookup<Enchantment>, Map<Item, ItemEnchantments>> STATIC_LEVELS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private InnateEnchantments() {
    }

    public static ItemEnchantments merge(ItemStack stack, InitEnchantItem item,
            HolderLookup.RegistryLookup<Enchantment> lookup, ItemEnchantments existing) {
        // Add-ons can implement stack-dependent levels. The native spear also changes with its mode.
        ItemEnchantments innate;
        //? if 1.21.1 {
        /*if (item.getClass().getPackageName().startsWith("committee.nova.mods.avaritia.common.item.")) {
        *///?} else {
        if (item.getClass().getPackageName().startsWith("committee.nova.mods.avaritia.common.item.")
                && !(item instanceof InfinitySpearItem)) {
        //?}
            var levels = STATIC_LEVELS.computeIfAbsent(lookup, key -> new ConcurrentHashMap<>());
            innate = levels.computeIfAbsent(stack.getItem(), key -> collect(stack, item, lookup));
        } else {
            innate = collect(stack, item, lookup);
        }
        if (existing.isEmpty() || innate.isEmpty()) {
            return existing.isEmpty() ? innate : existing;
        }
        var merged = new ItemEnchantments.Mutable(existing);
        for (var entry : innate.entrySet()) {
            merged.set(entry.getKey(), entry.getIntValue());
        }
        return merged.toImmutable();
    }

    private static ItemEnchantments collect(ItemStack stack, InitEnchantItem item,
            HolderLookup.RegistryLookup<Enchantment> lookup) {
        var levels = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        lookup.listElements().forEach(holder -> {
            int level = item.getInitEnchantLevel(stack, holder);
            if (level > 0) levels.set(holder, level);
        });
        return levels.toImmutable();
    }
}
