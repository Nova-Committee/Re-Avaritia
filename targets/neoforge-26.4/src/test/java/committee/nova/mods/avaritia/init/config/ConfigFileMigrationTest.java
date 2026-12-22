package committee.nova.mods.avaritia.init.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigFileMigrationTest {
    @TempDir
    Path folder;

    @Test
    void rewritesModernFileOnceAndPreservesExplicitNewValues() throws IOException {
        Path file = folder.resolve("avaritia-local.toml");
        String previous = """
                # old custom settings
                [tools]
                endest_pearl_absorption_limit = 19
                endest_pearl_entity_radius = 5
                endest_pearl_block_radius = 0
                endest_pearl_suction_speed = 25
                sword_attack_entity_blacklist = ["minecraft:zombie"]
                [channel]
                max_public_channels = 47
                channel_full_update_rate = 80
                [black_hole]
                endest_pearl_absorption_limit = 71
                [unrelated]
                note = "kept when migrating"
                """;
        Files.writeString(file, previous);
        TomlConfigMigration.migrate(file, ModConfig.COMMON.getValues(), ConfigFileMigration.Format.NEOFORGE);
        String migrated = Files.readString(file);
        CommentedConfig parsed = TomlFormat.instance().createParser().parse(migrated);

        assertEquals(71, parsed.<Integer>get("black_hole.endest_pearl_absorption_limit"));
        assertEquals(5, parsed.<Integer>get("black_hole.endest_pearl_entity_radius"));
        assertEquals(0, parsed.<Integer>get("black_hole.endest_pearl_block_radius"));
        assertEquals(25, parsed.<Integer>get("black_hole.endest_pearl_suction_speed"));
        assertEquals(List.of("minecraft:zombie"), parsed.get("tools.sword_attack_entity_blacklist"));
        assertEquals(47, parsed.<Integer>get("machines_storage.max_public_channels"));
        assertEquals("kept when migrating", parsed.get("unrelated.note"));
        assertFalse(parsed.contains("tools.endest_pearl_entity_radius"));
        assertFalse(parsed.contains("channel.channel_full_update_rate"));
        assertEquals(previous, Files.readString(folder.resolve("avaritia-local.toml.pre-categories.bak")));

        TomlConfigMigration.migrate(file, ModConfig.COMMON.getValues(), ConfigFileMigration.Format.NEOFORGE);
        assertEquals(migrated, Files.readString(file));
    }

    @Test
    void movesNestedForgePathsAndLeavesOtherValuesAlone() {
        CommentedConfig old = TomlFormat.instance().createParser().parse("""
                [tools]
                "Axe Chain Count" = 101
                [tools.config.avaritia]
                sword_attack_range = 28
                sword_attack_entity_blacklist = ["minecraft:pig"]
                growth_soul_farmland = 0.4
                [misc]
                "Infinity Open or Off Night Vision" = false
                "Infinity Elytra Flying Range Damage" = 42.0
                """);
        assertTrue(TomlConfigMigration.moveValues(old, ModConfig.COMMON.getValues(), ConfigFileMigration.Format.FORGE));
        assertEquals(101, old.<Integer>get("tools.axe_chain_count"));
        assertEquals(28, old.<Integer>get("tools.sword_attack_range"));
        assertEquals(List.of("minecraft:pig"), old.get("tools.sword_attack_entity_blacklist"));
        assertEquals(0.4, old.<Double>get("world.growth_soul_farmland"));
        assertEquals(false, old.<Boolean>get("equipment.infinity_helmet_night_vision"));
        assertEquals(42.0, old.<Double>get("equipment.infinity_elytra_flying_damage_range"));
        assertFalse(TomlConfigMigration.moveValues(old, ModConfig.COMMON.getValues(), ConfigFileMigration.Format.FORGE));
    }

    @Test
    void readsQuotedNeoForge1211PathsAndDropsDeadOptions() {
        CommentedConfig old = TomlFormat.instance().createParser().parse("""
                [blocks]
                "Is Infinity Light" = true
                [tools]
                "Is Sword Damage Animal" = true
                "Sword Attack Range" = 27
                "Singularity Time Required" = 101
                [emc]
                "Neutron Pile Emc" = 72
                """);
        assertTrue(TomlConfigMigration.moveValues(old, ModConfig.COMMON.getValues(), ConfigFileMigration.Format.NEOFORGE_1_21_1));
        assertEquals(27, old.<Integer>get("tools.sword_attack_range"));
        assertEquals(101, old.<Integer>get("machines_storage.singularity_time_required"));
        assertEquals(72, old.<Integer>get("emc.neutron_pile_emc"));
        assertFalse(old.contains(List.of("tools", "Is Sword Damage Animal")));
        assertFalse(old.contains(List.of("blocks", "Is Infinity Light")));
    }
}
