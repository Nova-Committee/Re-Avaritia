package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
//? if >=1.21.1 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;
//?} else {
/*import net.minecraft.world.item.enchantment.EnchantmentHelper;
*///?}

/** Read the current hand each frame. ISwitchable.getCurrentMode may initialize the stack on read. */
final class ModeWheelSavedState {
    private ModeWheelSavedState() { }

    static boolean[] read(ModeWheelCatalog.ItemSpec item, ItemStack stack) {
        //? if >=1.21.1 {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        //?} else {
        /*CompoundTag root = stack.getTag();
        *///?}
        boolean silk = item.group("collection").isPresent() && hasSilkTouch(stack);
        return resolve(item, root, silk);
    }

    private static boolean hasSilkTouch(ItemStack stack) {
        //? if >=1.21.1 {
        ItemEnchantments stored = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (var enchantment : stored.keySet()) {
            if (enchantment.is(Enchantments.SILK_TOUCH)) return stored.getLevel(enchantment) > 0;
        }
        return false;
        //?} else if forge {
        /*return EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0;
        *///?} else {
        /*return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0;
        *///?}
    }

    static boolean[] resolve(ModeWheelCatalog.ItemSpec item, CompoundTag root, boolean silk) {
        //? if >=1.21.11 {
        CompoundTag mode = root == null ? null : root.getCompoundOrEmpty("mode");
        //?} else {
        /*CompoundTag mode = root == null ? null : root.getCompound("mode");
        *///?}
        int size = 0;
        for (var group : item.groups()) size += group.modes().size();
        boolean[] active = new boolean[size];
        int offset = 0;
        for (var group : item.groups()) {
            int selected = switch (group.id()) {
                case "speed" -> group.modes().indexOf("infinity_clock_" + multiplier(root) + "x");
                // Both pickaxes have innate Fortune. Only Silk Touch is toggled on the stack.
                case "collection" -> group.modes().indexOf(item.itemId() + (silk ? "_silk_touch" : "_fortune"));
                default -> selectedFlag(group, mode);
            };
            if (selected >= 0) active[offset + selected] = true;
            offset += group.modes().size();
        }
        return active;
    }

    private static int multiplier(CompoundTag root) {
        if (root == null || !root.contains("SpeedMultiplier")) return 1;
        //? if >=1.21.11 {
        int speed = root.getIntOr("SpeedMultiplier", 1);
        //?} else {
        /*int speed = root.getInt("SpeedMultiplier");
        *///?}
        //? if 1.20.1 || fabric {
        /*if (speed == 0) return 1;
        *///?}
        return speed;
    }

    private static int selectedFlag(ModeWheelCatalog.ModeGroup group, CompoundTag mode) {
        if (mode == null) return 0;
        var modes = group.modes();
        // Single-feature tools toggle only their feature flag. List-based items use first-true order.
        int start = modes.size() == 2 && modes.get(0).endsWith("_normal") ? 1 : 0;
        for (int i = start; i < modes.size(); i++) {
            //? if >=1.21.11 {
            if (mode.getBooleanOr(modes.get(i), false)) return i;
            //?} else {
            /*if (mode.getBoolean(modes.get(i))) return i;
            *///?}
        }
        return 0;
    }
}
