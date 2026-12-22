package committee.nova.mods.avaritia.client;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class NeutronHorseArmorTextureTest {
    @Test
    void packagedHorseLayerUsesTheOriginalHorseTexture() throws IOException {
        try (var jar = new ZipFile(System.getProperty("avaritia.test.jar"));
             var reader = new InputStreamReader(jar.getInputStream(jar.getEntry("assets/avaritia/equipment/infinity_armor.json")),
                     StandardCharsets.UTF_8)) {
            var layer = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("layers")
                    .getAsJsonArray("horse_body").get(0).getAsJsonObject();
            var id = layer.get("texture").getAsString().split(":", 2);
            var path = "assets/" + id[0] + "/textures/entity/equipment/horse_body/" + id[1] + ".png";
            assertNotNull(jar.getEntry(path), path);
            var original = "assets/avaritia/textures/entity/horse/armor/horse_armor_infinity_horse_armor.png";
            assertArrayEquals(jar.getInputStream(jar.getEntry(original)).readAllBytes(), jar.getInputStream(jar.getEntry(path)).readAllBytes());
        }
    }
}
