package committee.nova.mods.avaritia.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModeWheelResourceTest {
    private static final String ROOT = "/assets/avaritia/";

    private JsonObject asset(String name) throws IOException {
        var stream = getClass().getResourceAsStream(ROOT + name + ".json");
        assertNotNull(stream, name);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void allAvailableSectorsHaveLabelsAndClockValuesAreNumeric() throws IOException {
        for (String locale : List.of("en_us", "zh_cn")) {
            var language = asset("lang/" + locale);
            for (String key : List.of("key.avaritia.mode_wheel", "gui.avaritia.mode_wheel.main_hand",
                    "gui.avaritia.mode_wheel.off_hand", "gui.avaritia.mode_wheel.no_available_mode")) {
                assertTrue(language.has(key) && !language.get(key).getAsString().isBlank(), locale + " " + key);
            }
            for (var item : ModeWheelCatalog.items().values()) {
                if (item.itemId().endsWith("_spear") && !language.has("item.avaritia.infinity_spear")) continue;
                for (var group : item.groups()) {
                    for (String mode : group.modes()) {
                        if (group.id().equals("speed")) {
                            assertTrue(ModeWheelLabels.label(mode).getString().matches("(1|4|16|64|256|512)×"), mode);
                            continue;
                        }
                        String key = ModeWheelLabels.key(mode);
                        if (key.startsWith("enchantment.minecraft.")) {
                            assertTrue(key.equals("enchantment.minecraft.fortune") || key.equals("enchantment.minecraft.silk_touch"));
                        } else {
                            assertTrue(language.has(key) && !language.get(key).getAsString().isBlank(), locale + " " + key);
                        }
                    }
                }
            }
        }
    }

    @Test
    void trackedBowAndLungingSpearHaveIdleGuiBranches() throws IOException {
        if (getClass().getResource(ROOT + "items/infinity_bow.json") == null) {
            var overrides = asset("models/item/infinity_bow").getAsJsonArray("overrides");
            assertTrue(overrides.asList().stream().map(e -> e.getAsJsonObject()).anyMatch(override ->
                    override.getAsJsonObject("predicate").has("avaritia:track")
                            && override.get("model").getAsString().equals("avaritia:item/infinity_bow_idle")));
            assertEquals("avaritia:item/tools/infinity_bow/tracer/idle",
                    asset("models/item/infinity_bow_idle").getAsJsonObject("textures").get("layer0").getAsString());
            return;
        }
        var bow = asset("items/infinity_bow").getAsJsonObject("model");
        assertEquals("infinity_bow_tracer", bow.get("key").getAsString());
        assertEquals("avaritia:item/infinity_bow/idle", bow.getAsJsonObject("on_false").getAsJsonObject("fallback").get("model").getAsString());
        assertEquals("avaritia:item/infinity_bow/tracer_idle", bow.getAsJsonObject("on_true").getAsJsonObject("fallback").get("model").getAsString());
        var cases = asset("items/infinity_spear").getAsJsonObject("model").getAsJsonArray("cases");
        var gui = cases.asList().stream().map(e -> e.getAsJsonObject())
                .filter(c -> c.getAsJsonArray("when").asList().stream().anyMatch(v -> v.getAsString().equals("gui")))
                .findFirst().orElseThrow().getAsJsonObject("model");
        assertEquals("infinity_spear_lunge", gui.get("key").getAsString());
        assertEquals("avaritia:cosmic", gui.getAsJsonObject("on_false").get("type").getAsString());
        assertEquals("avaritia:hell", gui.getAsJsonObject("on_true").get("type").getAsString());
    }
}
