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
    void eachShippedLocaleCoversControlsNamesAndAllItsSectors() throws IOException {
        boolean modern = getClass().getResource(ROOT + "items/infinity_bow.json") != null;
        String category = modern ? "key.category.avaritia.categories" : "key.avaritia.categories";
        for (String locale : List.of("en_us", "zh_cn", "zh_tw", "ja_jp", "uk_ua")) {
            if (locale.equals("uk_ua") && getClass().getResource(ROOT + "lang/uk_ua.json") == null) continue;
            var language = asset("lang/" + locale);
            for (String key : List.of(category, "key.avaritia.mode_wheel", "gui.avaritia.mode_wheel.main_hand",
                    "gui.avaritia.mode_wheel.off_hand", "gui.avaritia.mode_wheel.no_available_mode")) {
                translated(language, locale, key);
            }
            int modes = 0;
            for (var item : ModeWheelCatalog.items().values()) {
                if (!modern && item.itemId().endsWith("_spear")) continue;
                translated(language, locale, "item.avaritia." + item.itemId());
                assertNotNull(getClass().getResource(ROOT + (modern ? "items/" : "models/item/") + item.itemId() + ".json"));
                var labels = new java.util.HashSet<String>();
                var root = new ModeWheelMenu(item);
                for (int i = 0; i < root.size(); i++) {
                    var entry = root.entry(i);
                    if (entry.submenu()) translated(language, locale, "gui.avaritia.mode_wheel.group." + entry.group());
                }
                for (var group : item.groups()) {
                    for (String mode : group.modes()) {
                        modes++;
                        String name;
                        if (group.id().equals("speed")) {
                            name = ModeWheelLabels.label(mode).getString();
                            assertEquals(mode.substring("infinity_clock_".length(), mode.length() - 1) + "×", name);
                        } else {
                            name = translated(language, locale, ModeWheelLabels.key(mode));
                            if (locale.equals("en_us")) assertTrue(name.length() <= 10, name);
                            if (locale.equals("zh_cn")) assertTrue(name.length() <= 4, name);
                        }
                        assertTrue(labels.add(name), locale + " duplicate sector name " + mode);
                    }
                }
            }
            assertEquals(modern ? 60 : 52, modes);
        }
    }

    private static String translated(JsonObject language, String locale, String key) {
        assertTrue(language.has(key), locale + " " + key);
        String name = language.get(key).getAsString();
        assertFalse(name.isBlank() || name.equals(key) || name.contains("%s"), locale + " " + key);
        boolean chinese = name.chars().anyMatch(c -> c >= 0x4e00 && c <= 0x9fff);
        if (locale.equals("zh_cn") || locale.equals("zh_tw")) assertTrue(chinese, name);
        if (locale.equals("en_us")) assertFalse(chinese, name);
        return name;
    }

    @Test
    void compactNamesDescribeTheClockSwitchAndAvoidLongTooltipSentences() throws IOException {
        var zh = asset("lang/zh_cn");
        assertEquals("时序", zh.get(ModeWheelLabels.key("infinity_clock_normal")).getAsString());
        assertEquals("超频", zh.get(ModeWheelLabels.key("infinity_clock_up")).getAsString());
        assertEquals("范围破坏", zh.get(ModeWheelLabels.key("infinity_shovel_destroyer")).getAsString());
        var en = asset("lang/en_us");
        assertEquals("Ultimate", en.get(ModeWheelLabels.key("infinity_shield_definite_defending")).getAsString());
        if (en.has("item.avaritia.infinity_spear")) {
            assertEquals("Long Jab", en.get(ModeWheelLabels.key("infinity_spear_long_range")).getAsString());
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
