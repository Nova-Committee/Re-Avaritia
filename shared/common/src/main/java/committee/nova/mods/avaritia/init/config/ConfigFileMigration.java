package committee.nova.mods.avaritia.init.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Translates the paths written before the configuration categories were introduced. */
final class ConfigFileMigration {
    enum Format { FORGE, NEOFORGE_1_21_1, NEOFORGE }

    private static final String PREFIX = "config.avaritia.";
    private static final Map<String, String> LEGACY_1_21_1_NAMES = Map.ofEntries(
            Map.entry("is_merge_matter_cluster", "Is Merge Matter Cluster"),
            Map.entry("sword_range_damage", "Sword Range Damage"),
            Map.entry("sword_attack_range", "Sword Attack Range"),
            Map.entry("is_sword_attack_lightning", "Is Sword Cause Lightning"),
            Map.entry("is_sword_attack_endless", "Is Sword Cause Endless damage"),
            Map.entry("sub_arrow_damage", "Sub Arrow Damage"),
            Map.entry("pickaxe_break_range", "PickAxe Break Range"),
            Map.entry("shovel_break_range", "Shovel Break Range"),
            Map.entry("singularity_time_required", "Singularity Time Required"),
            Map.entry("growth_soul_farmland", "Growth soul farmland rate"),
            Map.entry("blade_slash_damage", "BladeSlash Damage"),
            Map.entry("blade_slash_radius", "BladeSlash Radius"),
            Map.entry("neutron_pile_emc", "Neutron Pile Emc"),
            Map.entry("blaze_cube_emc", "Blaze Cube Emc"),
            Map.entry("vanilla_totem_emc", "Vanilla Totem Emc"),
            Map.entry("channel_fast_update_rate", "FastUpdate Rate"),
            Map.entry("channel_full_update_rate", "FullUpdate Rate"),
            Map.entry("use_advance_tooltips", "Use Advance Tooltips"),
            Map.entry("endless_item_entity_speed", "Endless ItemEntity Speed"),
            Map.entry("endless_item_entity_range", "Endless ItemEntity Range"),
            Map.entry("infinity_elytra_flying_speed", "Infinity Elytra Flying Speed"),
            Map.entry("axe_chain_count", "Axe Chain Count"),
            Map.entry("infinity_elytra_flying_damage_range", "Infinity Elytra Flying Range Damage"),
            Map.entry("infinity_helmet_night_vision", "Infinity Open or Off Night Vision"));

    private ConfigFileMigration() {
    }

    private static String oldSection(String group, String key) {
        return switch (group) {
            case "general" -> key.equals("is_merge_matter_cluster") ? "tools" : "misc";
            case "machines_storage" -> key.equals("singularity_time_required") ? "tools" : "channel";
            case "black_hole", "world" -> "tools";
            case "equipment", "companions" -> "misc";
            default -> group;
        };
    }

    private static String oldLegacyName(String key) {
        return switch (key) {
            case "axe_chain_count" -> "Axe Chain Count";
            case "infinity_elytra_flying_damage_range" -> "Infinity Elytra Flying Range Damage";
            case "infinity_helmet_night_vision" -> "Infinity Open or Off Night Vision";
            default -> PREFIX + key;
        };
    }

    static String oldJsonKey(String group, String key) {
        String section = key.startsWith("endless_item_entity_") ? "misc.immortal item entity" : oldSection(group, key);
        return section + "/" + oldLegacyName(key);
    }

    static List<String> oldTomlPath(Format format, String group, String key) {
        String section = oldSection(group, key);
        if (format == Format.NEOFORGE) {
            return List.of(section, key);
        }
        if (format == Format.NEOFORGE_1_21_1) {
            String name = LEGACY_1_21_1_NAMES.get(key);
            if (name != null) {
                return List.of(section, name);
            }
            return key.startsWith("endest_pearl_") || key.equals("sword_attack_entity_blacklist")
                    ? List.of(section, key) : List.of(section, "config", "avaritia", key);
        }
        if (key.startsWith("endest_pearl_")) {
            return List.of(section, key);
        }
        if (key.startsWith("endless_item_entity_")) {
            return List.of(section, "immortal item entity", "config", "avaritia", key);
        }
        String name = oldLegacyName(key);
        return name.startsWith(PREFIX) ? List.of(section, "config", "avaritia", key) : List.of(section, name);
    }

    static JsonObject readJson(Path file, Set<String> paths, Gson gson) throws IOException {
        JsonObject root;
        try (var reader = Files.newBufferedReader(file)) {
            root = JsonParser.parseReader(reader).getAsJsonObject();
        }
        if (migrateJson(root, paths)) {
            backup(file);
            write(file, writer -> gson.toJson(root, writer));
        }
        return root;
    }

    static boolean migrateJson(JsonObject root, Set<String> paths) {
        boolean changed = false;
        for (String path : paths) {
            String[] parts = path.split("/", 2);
            JsonElement old = root.remove(oldJsonKey(parts[0], parts[1]));
            if (old != null) {
                JsonObject section = jsonSection(root, parts[0]);
                if (!section.has(parts[1])) {
                    section.add(parts[1], old);
                }
                changed = true;
            }
        }
        for (String key : List.of("neutron_pile_emc", "blaze_cube_emc", "vanilla_totem_emc")) {
            changed |= root.remove(oldJsonKey("emc", key)) != null;
        }
        for (String key : List.of("endless_item_entity_speed", "endless_item_entity_range", "use_advance_tooltips")) {
            if (!paths.contains("general/" + key)) {
                changed |= root.remove(oldJsonKey("general", key)) != null;
            }
        }
        return changed;
    }

    static JsonObject jsonSection(JsonObject root, String name) {
        JsonElement current = root.get(name);
        if (current instanceof JsonObject section) {
            return section;
        }
        JsonObject section = new JsonObject();
        root.add(name, section);
        return section;
    }

    static void backup(Path file) throws IOException {
        try {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".pre-categories.bak"));
        } catch (FileAlreadyExistsException ignored) {
            // Preserve the first pre-migration file across later starts.
        }
    }

    static void write(Path file, WriterAction action) throws IOException {
        Files.createDirectories(file.getParent());
        PosixFileAttributeView attributes = Files.getFileAttributeView(file, PosixFileAttributeView.class);
        Path temporary = attributes == null
                ? Files.createTempFile(file.getParent(), "avaritia-config-", ".tmp")
                : Files.createTempFile(file.getParent(), "avaritia-config-", ".tmp",
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-rw-rw-")));
        try {
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                action.write(writer);
            }
            if (attributes != null && Files.exists(file)) {
                Files.setPosixFilePermissions(temporary, attributes.readAttributes().permissions());
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    @FunctionalInterface
    interface WriterAction {
        void write(Writer writer) throws IOException;
    }
}
