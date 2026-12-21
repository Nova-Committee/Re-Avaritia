package committee.nova.mods.avaritia.common.mode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Registry-independent mode catalogue shared by the client HUD and server validator. */
public final class ModeWheelCatalog {
    public record ModeGroup(String id, List<String> modes) {
        public ModeGroup {
            id = id == null ? "" : id;
            modes = List.copyOf(modes);
        }

        public boolean contains(String mode) {
            return modes.contains(mode);
        }
    }

    public record ItemSpec(String itemId, List<ModeGroup> groups) {
        public ItemSpec {
            itemId = itemId == null ? "" : itemId;
            groups = List.copyOf(groups);
        }

        public Optional<ModeGroup> group(String id) {
            return groups.stream().filter(group -> group.id().equals(id)).findFirst();
        }

        public boolean contains(String group, String mode) {
            return group(group).map(value -> value.contains(mode)).orElse(false);
        }

        public List<String> modes() {
            return groups.stream().flatMap(group -> group.modes().stream()).toList();
        }
    }

    /** The wheel icon either drives the real item model with a synthetic mode or uses an explicit semantic fallback item. */
    public record IconSpec(boolean itemState, String fallbackItemId) {
        public static IconSpec state() {
            return new IconSpec(true, "");
        }

        public static IconSpec fallback(String itemId) {
            return new IconSpec(false, itemId);
        }
    }

    private static final Map<String, ItemSpec> ITEMS = createItems();
    private static final Map<String, IconSpec> ICONS = createIcons(ITEMS);

    private ModeWheelCatalog() {
    }

    public static Optional<ItemSpec> item(String itemId) {
        return Optional.ofNullable(ITEMS.get(itemId));
    }

    public static Map<String, ItemSpec> items() {
        return ITEMS;
    }

    public static IconSpec icon(String itemId, String mode) {
        IconSpec spec = ICONS.get(itemId + ":" + mode);
        if (spec == null) {
            throw new IllegalArgumentException("Missing mode-wheel icon mapping for " + itemId + ":" + mode);
        }
        return spec;
    }

    private static Map<String, ItemSpec> createItems() {
        Map<String, ItemSpec> result = new LinkedHashMap<>();
        add(result, "infinity_shield", group("mode", "infinity_shield_normal", "infinity_shield_defending", "infinity_shield_definite_defending", "infinity_shield_float"));
        add(result, "infinity_umbrella", group("mode", "infinity_umbrella_normal", "infinity_umbrella_sun", "infinity_umbrella_rain", "infinity_umbrella_storm"));
        add(result, "infinity_trident", group("mode", "infinity_trident_loyalty", "infinity_trident_riptide"));
        add(result, "infinity_spear", group("mode", "infinity_spear_normal", "infinity_spear_lunge", "infinity_spear_long_range"));
        add(result, "crystal_spear", group("mode", "crystal_spear_normal", "crystal_shatter", "crystal_spear_sevenfold"));
        add(result, "blaze_spear", group("mode", "blaze_spear_normal", "blaze_spear_blast"));
        add(result, "infinity_crossbow", group("mode", "infinity_crossbow_normal", "infinity_crossbow_multi"));
        add(result, "infinity_bow", group("mode", "infinity_bow_normal", "infinity_bow_tracer"));
        add(result, "infinity_pickaxe",
                group("mining", "infinity_pickaxe_normal", "infinity_pickaxe_hammer"),
                group("collection", "infinity_pickaxe_fortune", "infinity_pickaxe_silk_touch"));
        add(result, "crystal_pickaxe", group("collection", "crystal_pickaxe_fortune", "crystal_pickaxe_silk_touch"));
        add(result, "infinity_shovel", group("mode", "infinity_shovel_normal", "infinity_shovel_destroyer"));
        add(result, "infinity_hoe", group("mode", "infinity_hoe_normal", "infinity_hoe_sow"));
        add(result, "infinity_axe", group("mode", "infinity_axe_normal", "infinity_axe_range"));
        add(result, "infinity_sword", group("mode", "infinity_sword_normal", "infinity_sword_kill"));
        add(result, "blaze_sword", group("mode", "blaze_sword_normal", "fire_ball"));
        add(result, "blaze_pickaxe", group("mode", "blaze_pickaxe_normal", "smelt"));
        add(result, "blaze_shovel", group("mode", "blaze_shovel_normal", "blaze_shovel_trans"));
        add(result, "blaze_axe", group("mode", "blaze_axe_normal", "smelt"));
        add(result, "blaze_hoe", group("mode", "blaze_hoe_normal", "smelt"));
        add(result, "blaze_bow", group("mode", "blaze_bow_normal", "blaze_bow_burning"));
        add(result, "crystal_sword", group("mode", "crystal_sword_normal", "blade_slash"));
        add(result, "crystal_bow", group("mode", "crystal_bow_normal", "blade_slash"));
        add(result, "infinity_clock",
                group("clock", "infinity_clock_normal", "infinity_clock_up"),
                group("speed", "infinity_clock_1x", "infinity_clock_4x", "infinity_clock_16x", "infinity_clock_64x", "infinity_clock_256x", "infinity_clock_512x"));
        return Map.copyOf(result);
    }

    private static Map<String, IconSpec> createIcons(Map<String, ItemSpec> items) {
        Map<String, IconSpec> result = new LinkedHashMap<>();

        addState(result, "infinity_shield", "infinity_shield_normal", "infinity_shield_defending",
                "infinity_shield_definite_defending", "infinity_shield_float");
        addState(result, "infinity_umbrella", "infinity_umbrella_normal", "infinity_umbrella_sun",
                "infinity_umbrella_rain", "infinity_umbrella_storm");
        addFallback(result, "infinity_trident", "infinity_trident_loyalty", "minecraft:trident");
        addFallback(result, "infinity_trident", "infinity_trident_riptide", "minecraft:water_bucket");
        addState(result, "infinity_spear", "infinity_spear_normal");
        addFallback(result, "infinity_spear", "infinity_spear_lunge", "minecraft:spectral_arrow");
        addFallback(result, "infinity_spear", "infinity_spear_long_range", "minecraft:crossbow");
        addState(result, "crystal_spear", "crystal_spear_normal");
        addFallback(result, "crystal_spear", "crystal_shatter", "minecraft:amethyst_shard");
        addFallback(result, "crystal_spear", "crystal_spear_sevenfold", "minecraft:firework_rocket");
        addState(result, "blaze_spear", "blaze_spear_normal");
        addFallback(result, "blaze_spear", "blaze_spear_blast", "minecraft:fire_charge");
        addState(result, "infinity_crossbow", "infinity_crossbow_normal");
        addFallback(result, "infinity_crossbow", "infinity_crossbow_multi", "minecraft:arrow");
        addState(result, "infinity_bow", "infinity_bow_normal");
        addFallback(result, "infinity_bow", "infinity_bow_tracer", "minecraft:target");
        addState(result, "infinity_pickaxe", "infinity_pickaxe_normal", "infinity_pickaxe_hammer");
        addFallback(result, "infinity_pickaxe", "infinity_pickaxe_fortune", "minecraft:diamond");
        addFallback(result, "infinity_pickaxe", "infinity_pickaxe_silk_touch", "minecraft:glass");
        addFallback(result, "crystal_pickaxe", "crystal_pickaxe_fortune", "minecraft:diamond");
        addFallback(result, "crystal_pickaxe", "crystal_pickaxe_silk_touch", "minecraft:glass");
        addState(result, "infinity_shovel", "infinity_shovel_normal", "infinity_shovel_destroyer");
        addState(result, "infinity_hoe", "infinity_hoe_normal");
        addFallback(result, "infinity_hoe", "infinity_hoe_sow", "minecraft:wheat");
        addState(result, "infinity_axe", "infinity_axe_normal");
        addFallback(result, "infinity_axe", "infinity_axe_range", "minecraft:oak_log");
        addState(result, "infinity_sword", "infinity_sword_normal", "infinity_sword_kill");
        addState(result, "blaze_sword", "blaze_sword_normal");
        addFallback(result, "blaze_sword", "fire_ball", "minecraft:fire_charge");
        addState(result, "blaze_pickaxe", "blaze_pickaxe_normal");
        addFallback(result, "blaze_pickaxe", "smelt", "minecraft:furnace");
        addState(result, "blaze_shovel", "blaze_shovel_normal");
        addFallback(result, "blaze_shovel", "blaze_shovel_trans", "minecraft:lava_bucket");
        addState(result, "blaze_axe", "blaze_axe_normal");
        addFallback(result, "blaze_axe", "smelt", "minecraft:furnace");
        addState(result, "blaze_hoe", "blaze_hoe_normal");
        addFallback(result, "blaze_hoe", "smelt", "minecraft:furnace");
        addState(result, "blaze_bow", "blaze_bow_normal");
        addFallback(result, "blaze_bow", "blaze_bow_burning", "minecraft:fire_charge");
        addState(result, "crystal_sword", "crystal_sword_normal");
        addFallback(result, "crystal_sword", "blade_slash", "minecraft:amethyst_shard");
        addState(result, "crystal_bow", "crystal_bow_normal");
        addFallback(result, "crystal_bow", "blade_slash", "minecraft:amethyst_shard");
        addState(result, "infinity_clock", "infinity_clock_normal", "infinity_clock_up");
        addFallback(result, "infinity_clock", "infinity_clock_1x", "minecraft:clock");
        addFallback(result, "infinity_clock", "infinity_clock_4x", "minecraft:repeater");
        addFallback(result, "infinity_clock", "infinity_clock_16x", "minecraft:comparator");
        addFallback(result, "infinity_clock", "infinity_clock_64x", "minecraft:target");
        addFallback(result, "infinity_clock", "infinity_clock_256x", "minecraft:nether_star");
        addFallback(result, "infinity_clock", "infinity_clock_512x", "minecraft:beacon");

        for (ItemSpec spec : items.values()) {
            for (String mode : spec.modes()) {
                if (!result.containsKey(spec.itemId() + ":" + mode)) {
                    throw new IllegalStateException("Missing mode-wheel icon mapping for " + spec.itemId() + ":" + mode);
                }
            }
        }
        return Map.copyOf(result);
    }

    private static void addState(Map<String, IconSpec> icons, String itemId, String... modes) {
        for (String mode : modes) icons.put(itemId + ":" + mode, IconSpec.state());
    }

    private static void addFallback(Map<String, IconSpec> icons, String itemId, String mode, String fallbackItemId) {
        icons.put(itemId + ":" + mode, IconSpec.fallback(fallbackItemId));
    }

    private static ModeGroup group(String id, String... modes) {
        return new ModeGroup(id, List.of(modes));
    }

    private static void add(Map<String, ItemSpec> items, String itemId, ModeGroup... groups) {
        List<ModeGroup> copy = new ArrayList<>(List.of(groups));
        items.put(itemId, new ItemSpec(itemId, copy));
    }
}
