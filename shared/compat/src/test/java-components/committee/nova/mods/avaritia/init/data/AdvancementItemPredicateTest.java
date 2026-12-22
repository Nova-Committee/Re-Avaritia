package committee.nova.mods.avaritia.init.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdvancementItemPredicateTest {
    private static final Path DATA = Path.of(System.getProperty("avaritia.test.resources"), "data");
    private static final Path ADVANCEMENTS = DATA.resolve("avaritia/advancement");
    private static final String INVENTORY = "minecraft:inventory_changed";

    @Test
    void inventoryAndFoodPredicatesUseModernFields() throws IOException {
        var invalid = new ArrayList<String>();
        try (var files = Files.walk(DATA)) {
            var advancements = files.filter(p -> p.toString().endsWith(".json"))
                    .map(DATA::relativize)
                    .filter(p -> p.getNameCount() >= 3 && p.getName(1).toString().equals("advancement"))
                    .toList();
            assertTrue(!advancements.isEmpty(), DATA.toString());
            for (Path path : advancements) {
                for (var entry : read(DATA.resolve(path)).getAsJsonObject("criteria").entrySet()) {
                    checkCriterion(entry.getValue().getAsJsonObject(), path + " / " + entry.getKey(), invalid);
                }
            }
        }
        assertTrue(invalid.isEmpty(), () -> "Legacy ItemPredicate fields: " + invalid);
    }

    private static void checkCriterion(JsonObject criterion, String location, List<String> invalid) {
        var conditions = criterion.getAsJsonObject("conditions");
        if (conditions == null) return;
        String trigger = criterion.get("trigger").getAsString();
        if (INVENTORY.equals(trigger) && conditions.has("items")) {
            for (var item : conditions.getAsJsonArray("items")) {
                checkPredicate(item.getAsJsonObject(), location, invalid);
            }
        } else if ("minecraft:consume_item".equals(trigger) && conditions.has("item")) {
            checkPredicate(conditions.getAsJsonObject("item"), location, invalid);
        }
    }

    private static void checkPredicate(JsonObject predicate, String location, List<String> invalid) {
        for (String key : List.of("tag", "item", "nbt")) {
            if (predicate.has(key)) invalid.add(location + " / " + key);
        }
    }

    @Test
    void singularityRequiresTheSingularityTag() throws IOException {
        assertInventoryTag("main/singularity.json", "#avaritia:singularity");
    }

    @Test
    void recordFragmentRequiresTheMusicDiscTag() throws IOException {
        assertInventoryTag("recipes/misc/record_fragment.json", "#c:music_discs");
    }

    private static void assertInventoryTag(String file, String expected) throws IOException {
        var criteria = read(ADVANCEMENTS.resolve(file)).getAsJsonObject("criteria");
        var inventory = criteria.entrySet().stream().map(entry -> entry.getValue().getAsJsonObject())
                .filter(c -> INVENTORY.equals(c.get("trigger").getAsString())).toList();
        assertEquals(1, inventory.size(), file);
        var predicates = inventory.getFirst().getAsJsonObject("conditions").getAsJsonArray("items");
        assertEquals(1, predicates.size(), file);
        assertEquals(new JsonPrimitive(expected), predicates.get(0).getAsJsonObject().get("items"), file);
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
