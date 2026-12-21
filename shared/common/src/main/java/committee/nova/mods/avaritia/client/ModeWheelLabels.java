package committee.nova.mods.avaritia.client;

import net.minecraft.network.chat.Component;

/** Render existing item translations where present. The clock's speed entries are numeric, not tooltip keys. */
final class ModeWheelLabels {
    private static final String WHEEL = "gui.avaritia.mode_wheel.";
    private static final String TOOL = "tooltip.avaritia.tool.";
    private static final String CLOCK = "infinity_clock_";

    private ModeWheelLabels() { }

    static Component group(String group) {
        return Component.translatable(WHEEL + "group." + group);
    }

    static Component label(String mode) {
        if (mode.startsWith(CLOCK) && mode.endsWith("x")) {
            return Component.literal(mode.substring(CLOCK.length(), mode.length() - 1) + "×");
        }
        return Component.translatable(key(mode));
    }

    static String key(String mode) {
        return switch (mode) {
            case "infinity_pickaxe_normal", "infinity_pickaxe_fortune" -> WHEEL + mode;
            case "crystal_pickaxe_fortune" -> WHEEL + "fortune";
            case "infinity_pickaxe_silk_touch", "crystal_pickaxe_silk_touch" -> WHEEL + "silk_touch";
            case "blade_slash", "blaze_bow_burning", "blaze_shovel_trans", "crystal_shatter",
                    "crystal_spear_sevenfold", "fire_ball", "infinity_axe_range", "infinity_bow_tracer",
                    "infinity_clock_normal", "infinity_clock_up", "infinity_crossbow_multi", "infinity_hoe_sow",
                    "infinity_pickaxe_hammer", "infinity_shield_defending", "infinity_shield_definite_defending",
                    "infinity_shovel_destroyer", "infinity_spear_long_range" -> WHEEL + mode;
            case "infinity_shield_normal", "infinity_umbrella_normal", "infinity_spear_normal", "crystal_spear_normal" -> TOOL + mode;
            default -> mode.endsWith("_normal") ? WHEEL + "normal" : TOOL + mode;
        };
    }
}
