package committee.nova.mods.avaritia.init.data.provider;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TierFeedTranslationsTest {
    @Test
    void dataGenerationMatchesTheShippedFeedLabelsAndUpgradeHint() throws IOException {
        for (String locale : List.of("en_us", "zh_cn")) {
            Path file = Path.of("src/generated/resources/assets/avaritia/lang", locale + ".json");
            var shipped = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            var generated = AvaritiaLanguageProvider.buildLanguage(locale);
            assertEquals(feedEntries(shipped), feedEntries(generated), locale);
        }
    }

    private static JsonObject feedEntries(JsonObject language) {
        var entries = new JsonObject();
        for (var entry : language.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith("gui.avaritia.tier_feed.") || key.equals("tooltip.avaritia.infinity_upgrade.desc")) {
                entries.add(key, entry.getValue());
            }
        }
        return entries;
    }
}
