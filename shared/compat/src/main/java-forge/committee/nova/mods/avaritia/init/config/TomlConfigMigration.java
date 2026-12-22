package committee.nova.mods.avaritia.init.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlFormat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static committee.nova.mods.avaritia.init.config.ConfigFileMigration.Format;

/** Moves known values before the loader validates the new specification. */
final class TomlConfigMigration {
    private TomlConfigMigration() {
    }

    static void migrate(Path file, UnmodifiableConfig values, Format format) {
        if (Files.notExists(file)) {
            return;
        }
        try {
            CommentedConfig config;
            try (var reader = Files.newBufferedReader(file)) {
                config = TomlFormat.instance().createParser().parse(reader);
            } catch (ParsingException ignored) {
                // Leave malformed files to the loader's normal recovery path.
                return;
            }
            if (moveValues(config, values, format)) {
                ConfigFileMigration.backup(file);
                ConfigFileMigration.write(file, writer -> TomlFormat.instance().createWriter().write(config, writer));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot migrate Avaritia configuration " + file, exception);
        }
    }

    static boolean moveValues(CommentedConfig config, UnmodifiableConfig values, Format format) {
        boolean changed = false;
        for (var entry : values.valueMap().entrySet()) {
            String group = entry.getKey();
            if (!(entry.getValue() instanceof UnmodifiableConfig category)) {
                continue;
            }
            for (String key : category.valueMap().keySet()) {
                List<String> canonical = List.of(group, key);
                List<String> old = ConfigFileMigration.oldTomlPath(format, group, key);
                if (canonical.equals(old) || !config.contains(old)) {
                    continue;
                }
                if (!config.contains(canonical)) {
                    config.set(canonical, config.getRaw(old));
                }
                config.remove(old);
                changed = true;
            }
        }
        for (List<String> path : retiredPaths(format)) {
            changed |= config.remove(path) != null;
        }
        return changed;
    }

    private static List<List<String>> retiredPaths(Format format) {
        return switch (format) {
            case FORGE -> List.of(
                    ConfigFileMigration.oldTomlPath(format, "general", "endless_item_entity_speed"),
                    ConfigFileMigration.oldTomlPath(format, "general", "endless_item_entity_range"));
            case NEOFORGE_1_21_1 -> List.of(List.of("blocks", "Is Infinity Light"), List.of("tools", "Is Sword Damage Animal"));
            case NEOFORGE -> List.of(List.of("channel", "channel_fast_update_rate"), List.of("channel", "channel_full_update_rate"),
                    List.of("misc", "use_advance_tooltips"), List.of("misc", "endless_item_entity_speed"), List.of("misc", "endless_item_entity_range"));
        };
    }
}
