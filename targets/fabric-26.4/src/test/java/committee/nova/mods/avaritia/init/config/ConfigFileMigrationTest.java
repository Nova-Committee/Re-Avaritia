package committee.nova.mods.avaritia.init.config;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigFileMigrationTest {
    @TempDir
    Path folder;

    @Test
    void readsFlatKeysOnceWithoutOverwritingExplicitNestedValue() throws IOException {
        Path file = folder.resolve("avaritia-common.json");
        String legacy = """
                {
                  "tools/config.avaritia.endest_pearl_absorption_limit": 17,
                  "tools/config.avaritia.endest_pearl_suction_speed": 25,
                  "tools/Axe Chain Count": 96,
                  "channel/config.avaritia.channel_full_update_rate": 65,
                  "misc.immortal item entity/config.avaritia.endless_item_entity_speed": 6,
                  "misc/config.avaritia.use_advance_tooltips": true,
                  "emc/config.avaritia.neutron_pile_emc": 111,
                  "black_hole": {"endest_pearl_absorption_limit": 37},
                  "unrelated": [{"value": "preserve"}]
                }
                """;
        Set<String> paths = Set.of("black_hole/endest_pearl_absorption_limit", "black_hole/endest_pearl_suction_speed",
                "tools/axe_chain_count", "machines_storage/channel_full_update_rate");
        Files.writeString(file, legacy);
        Gson gson = new Gson();
        JsonObject migrated = ConfigFileMigration.readJson(file, paths, gson);
        assertEquals(37, migrated.getAsJsonObject("black_hole").get("endest_pearl_absorption_limit").getAsInt());
        assertEquals(25, migrated.getAsJsonObject("black_hole").get("endest_pearl_suction_speed").getAsInt());
        assertEquals(96, migrated.getAsJsonObject("tools").get("axe_chain_count").getAsInt());
        assertEquals(65, migrated.getAsJsonObject("machines_storage").get("channel_full_update_rate").getAsInt());
        assertTrue(migrated.get("unrelated").isJsonArray());
        assertFalse(migrated.keySet().stream().anyMatch(key -> key.contains("/")));
        assertEquals(legacy, Files.readString(folder.resolve("avaritia-common.json.pre-categories.bak")));
        String firstRead = Files.readString(file);
        assertEquals(migrated, ConfigFileMigration.readJson(file, paths, gson));
        assertEquals(firstRead, Files.readString(file));
    }
}
