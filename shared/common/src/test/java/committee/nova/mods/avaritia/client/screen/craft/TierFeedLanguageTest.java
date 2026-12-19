package committee.nova.mods.avaritia.client.screen.craft;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TierFeedLanguageTest {
    private static final String PREFIX = "gui.avaritia.tier_feed.";
    private static final List<String> KEYS = List.of(
            "title", "on", "off", "tab.on", "tab.off", "enable", "disable", "back", "apply", "empty", "preview",
            "more", "remember", "remember.hint", "all_one", "all_one.hint", "clear", "clear.hint", "close",
            "unlimited", "limit", "free", "block", "one", "minus", "plus", "confirm.apply", "confirm.remember",
            "confirm.clear", "cancel", "changed");

    @Test
    void bothLanguagesDescribeTheRulesAndBothUsesOfTheUpgrade() throws IOException {
        for (String locale : List.of("en_us", "zh_cn")) {
            var resource = getClass().getResourceAsStream("/assets/avaritia/lang/" + locale + ".json");
            assertNotNull(resource, locale);
            try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
                var language = JsonParser.parseReader(reader).getAsJsonObject();
                for (String suffix : KEYS) {
                    var entry = language.get(PREFIX + suffix);
                    assertNotNull(entry, locale + " " + suffix);
                    String label = entry.getAsString();
                    assertFalse(label.isBlank(), suffix);
                    assertFalse(label.contains("。") || label.endsWith(".") || label.contains("\n"), suffix);
                    int parameters = suffix.equals("limit") ? 1 : 0;
                    assertEquals(parameters, label.split("%s", -1).length - 1, suffix);
                }
                assertNotEquals(language.get(PREFIX + "on"), language.get(PREFIX + "off"));
                assertNotEquals(language.get(PREFIX + "tab.on"), language.get(PREFIX + "tab.off"));
                assertEquals(locale.equals("zh_cn") ? "自动进料" : "Auto-feed", language.get(PREFIX + "title").getAsString());
                assertEquals(locale.equals("zh_cn") ? "套用摆法 ×1" : "Apply pattern ×1", language.get(PREFIX + "apply").getAsString());
                for (String removed : List.of("select", "position", "toggle.hint", "one.hint", "free.hint", "block.hint")) {
                    assertFalse(language.has(PREFIX + removed), removed);
                }
                String upgrade = language.get("tooltip.avaritia.infinity_upgrade.desc").getAsString();
                var terms = locale.equals("zh_cn") ? List.of("收集器", "压缩机", "潜行右击", "分级工作台", "解锁", "自动进料")
                        : List.of("machines", "Sneak-right-click", "tiered table", "unlock", "auto-feed");
                for (String term : terms) assertTrue(upgrade.contains(term), term);
            }
        }
    }
}
