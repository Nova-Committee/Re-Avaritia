package committee.nova.mods.avaritia.client.screen;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class InfinityBucketConfirmTest {
    @Test
    void clearMessage() throws IOException {
        assertMessage("gui.avaritia.infinity_bucket.clear.confirm.message",
                "确定清空远海鲸吞之桶中的全部流体和生物？此操作无法撤销。");
    }

    @Test
    void deleteMessage() throws IOException {
        assertMessage("gui.avaritia.infinity_bucket.delete.confirm.message",
                "确定从远海鲸吞之桶中删除「%s」？此操作无法撤销。");
    }

    private void assertMessage(String key, String expected) throws IOException {
        var resource = getClass().getResourceAsStream("/assets/avaritia/lang/zh_cn.json");
        assertNotNull(resource);
        try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            var message = JsonParser.parseReader(reader).getAsJsonObject().get(key);
            assertNotNull(message, key);
            assertEquals(expected, message.getAsString(), key);
        }
    }
}
