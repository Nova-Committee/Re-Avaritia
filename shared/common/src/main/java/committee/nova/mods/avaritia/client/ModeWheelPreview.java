package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.1 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
//?}

/** GUI predicates may initialize data. Even a sector with the unchanged model needs its own stack. */
final class ModeWheelPreview {
    private ModeWheelPreview() { }

    static ItemStack icon(ItemStack source, ModeWheelCatalog.ItemSpec item, String group, String mode) {
        ItemStack copy = source.copy();
        if (!changesModel(item.itemId(), group)) return copy;
        //? if >=1.21.1 {
        CompoundTag root = copy.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        //? if >=1.21.11 {
        CompoundTag flags = root.getCompoundOrEmpty("mode");
        //?} else {
        /*CompoundTag flags = root.getCompound("mode");
        *///?}
        select(flags, item.group(group).orElseThrow(), mode);
        root.put("mode", flags);
        copy.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        //?} else {
        /*select(copy.getOrCreateTagElement("mode"), item.group(group).orElseThrow(), mode);
        *///?}
        return copy;
    }

    // Collection and speed have no model of their own. Preserve the current hammer or clock face.
    static boolean changesModel(String itemId, String group) {
        return switch (itemId) {
            case "infinity_pickaxe" -> group.equals("mining");
            case "infinity_clock" -> group.equals("clock");
            case "infinity_shield", "infinity_umbrella", "infinity_bow", "infinity_spear",
                    "infinity_sword", "infinity_shovel" -> group.equals("mode");
            default -> false;
        };
    }

    static void select(CompoundTag flags, ModeWheelCatalog.ModeGroup group, String selected) {
        for (String key : group.modes()) flags.putBoolean(key, key.equals(selected));
    }
}
