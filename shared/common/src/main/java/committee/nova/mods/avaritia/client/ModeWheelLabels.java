package committee.nova.mods.avaritia.client;

import net.minecraft.network.chat.Component;

/** Render existing item translations where present. The clock's speed entries are numeric, not tooltip keys. */
final class ModeWheelLabels {
    private static final String TOOL = "tooltip.avaritia.tool.";
    private static final String CLOCK = "infinity_clock_";

    private ModeWheelLabels() { }

    static Component label(String mode) {
        if (mode.startsWith(CLOCK) && mode.endsWith("x")) {
            return Component.literal(mode.substring(CLOCK.length(), mode.length() - 1) + "×");
        }
        return Component.translatable(key(mode));
    }

    static String key(String mode) {
        return switch (mode) {
            case "infinity_pickaxe_fortune", "crystal_pickaxe_fortune" -> "enchantment.minecraft.fortune";
            case "infinity_pickaxe_silk_touch", "crystal_pickaxe_silk_touch" -> "enchantment.minecraft.silk_touch";
            case "infinity_shield_normal", "infinity_umbrella_normal", "infinity_spear_normal", "crystal_spear_normal" -> TOOL + mode;
            default -> mode.endsWith("_normal") ? "gui.avaritia.mode_wheel.normal" : TOOL + mode;
        };
    }
}
