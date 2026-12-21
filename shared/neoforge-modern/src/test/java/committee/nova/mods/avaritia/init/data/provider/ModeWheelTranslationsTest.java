package committee.nova.mods.avaritia.init.data.provider;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModeWheelTranslationsTest {
    @Test
    void generatedWheelTranslationsMatchShippedLanguageFiles() throws IOException {
        for (String locale : List.of("en_us", "zh_cn", "zh_tw", "ja_jp", "uk_ua")) {
            Path file = Path.of("src/generated/resources/assets/avaritia/lang", locale + ".json");
            var shipped = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            var generated = AvaritiaLanguageProvider.buildLanguage(locale);
            for (String key : List.of("gui.avaritia.mode_wheel.normal", "gui.avaritia.mode_wheel.main_hand",
                    "gui.avaritia.mode_wheel.off_hand", "gui.avaritia.mode_wheel.no_available_mode", "key.avaritia.mode_wheel")) {
                assertTrue(generated.has(key), key);
                assertEquals(generated.get(key), shipped.get(key), locale + " " + key);
            }
        }
    }
}
