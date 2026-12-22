package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.Const;
//? if fabric {
/*import committee.nova.mods.avaritia.api.iface.ISwitchable;
*///?} else {
import committee.nova.mods.avaritia.api.iface.item.ISwitchable;
//?}
import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;

/** Server-authoritative mode-wheel selection for NeoForge targets. */
public final class ModeWheelServer {
    private ModeWheelServer() {
    }

    public static void handle(CompoundTag tag, ServerPlayer player) {
        if (!"mode_wheel_select".equals(stringValue(tag, "type", ""))) return;
        int handValue = intValue(tag, "hand", -1);
        InteractionHand hand = handValue == 0 ? InteractionHand.MAIN_HAND
                : handValue == 1 ? InteractionHand.OFF_HAND : null;
        if (hand == null) return;

        String itemId = stringValue(tag, "item", "");
        String groupId = stringValue(tag, "group", "");
        String mode = stringValue(tag, "mode", "");
        ModeWheelCatalog.ItemSpec spec = ModeWheelCatalog.item(itemId).orElse(null);
        if (spec == null || !spec.contains(groupId, mode)) return;

        ItemStack stack = player.getItemInHand(hand);
        var registryKey = stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (registryKey == null || !Const.MOD_ID.equals(registryKey.getNamespace())
                || !itemId.equals(registryKey.getPath())) return;

        if ("infinity_pickaxe".equals(itemId) || "crystal_pickaxe".equals(itemId)) {
            if ("collection".equals(groupId)) {
                applySilkTouchSelection(player, hand, stack, mode);
            } else if (stack.getItem() instanceof ISwitchable switchable) {
                applySwitchable(player, hand, switchable, stack, spec.group(groupId).orElseThrow().modes(), mode);
            }
            return;
        }

        if ("infinity_clock".equals(itemId)) {
            applyClockSelection(player, hand, stack, groupId, mode);
            return;
        }

        if (stack.getItem() instanceof ISwitchable switchable) {
            applySwitchable(player, hand, switchable, stack, spec.group(groupId).orElseThrow().modes(), mode);
        }
    }

    private static void applySwitchable(ServerPlayer player, InteractionHand hand, ISwitchable switchable,
                                        ItemStack stack, List<String> modes, String selected) {
        if (!modes.contains(selected)) return;
        if (player.level().isClientSide()) return;
        if (selected.equals(modes.get(0)) && selected.endsWith("_normal")) {
            switchable.setMode(stack, modes, -1);
        } else {
            switchable.switchToMode(player.level(), player, hand, modes, selected);
        }
    }

    private static void applySilkTouchSelection(ServerPlayer player, InteractionHand hand, ItemStack stack, String selected) {
        Holder<net.minecraft.world.item.enchantment.Enchantment> silkTouch = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        //? if fabric {
        /*boolean silk = EnchantmentHelper.getItemEnchantmentLevel(silkTouch, stack) > 0;
        *///?} else {
        boolean silk = EnchantmentHelper.getTagEnchantmentLevel(silkTouch, stack) > 0;
        //?}
        boolean targetSilk = selected.endsWith("_silk_touch");
        if (silk == targetSilk) return;
        boolean previousShift = player.isShiftKeyDown();
        player.setShiftKeyDown("crystal_pickaxe".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()));
        try {
            stack.getItem().use(player.level(), player, hand);
        } finally {
            player.setShiftKeyDown(previousShift);
        }
    }

    private static void applyClockSelection(ServerPlayer player, InteractionHand hand, ItemStack stack,
                                            String groupId, String selected) {
        if ("clock".equals(groupId)) {
            boolean targetUp = selected.endsWith("_up");
            boolean currentUp = ISwitchable.isMode(stack, "infinity_clock_up");
            if (targetUp != currentUp) invokeUse(player, hand, true);
            return;
        }
        if (!"speed".equals(groupId) || !selected.startsWith("infinity_clock_")) return;
        if (!ISwitchable.isMode(stack, "infinity_clock_up")) invokeUse(player, hand, true);
        int target = Integer.parseInt(selected.substring("infinity_clock_".length(), selected.length() - 1));
        for (int i = 0; i < 8 && getSpeedMultiplier(stack) != target; i++) {
            invokeUse(player, hand, false);
        }
    }

    private static int getSpeedMultiplier(ItemStack stack) {
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return intValue(data, "SpeedMultiplier", 1);
    }

    private static int intValue(CompoundTag tag, String key, int fallback) {
        Tag value = tag.get(key);
        if (value == null) return fallback;
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String stringValue(CompoundTag tag, String key, String fallback) {
        Tag value = tag.get(key);
        if (value == null || value.getId() != Tag.TAG_STRING) return fallback;
        String encoded = value.toString();
        return encoded.length() >= 2 ? encoded.substring(1, encoded.length() - 1) : fallback;
    }

    private static void invokeUse(ServerPlayer player, InteractionHand hand, boolean shift) {
        boolean previousShift = player.isShiftKeyDown();
        player.setShiftKeyDown(shift);
        try {
            player.getItemInHand(hand).getItem().use(player.level(), player, hand);
        } finally {
            player.setShiftKeyDown(previousShift);
        }
    }
}
