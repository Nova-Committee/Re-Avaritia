package committee.nova.mods.avaritia.client.screen;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class InfinityBucketLanguageTest {
    @Test
    void infinityBucketSelectedLabel() throws IOException {
        var resource = getClass().getResourceAsStream("/assets/avaritia/lang/zh_cn.json");
        assertNotNull(resource);
        try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            var language = JsonParser.parseReader(reader).getAsJsonObject();
            assertEquals("已选中", language.get("gui.avaritia.infinity_bucket.selected").getAsString());
        }
    }
}
