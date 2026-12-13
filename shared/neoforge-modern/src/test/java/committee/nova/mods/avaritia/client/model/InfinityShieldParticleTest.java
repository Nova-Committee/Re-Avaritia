package committee.nova.mods.avaritia.client.model;

import com.google.gson.JsonParser;
import net.minecraft.client.resources.model.ModelDiscovery;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.UnbakedModelParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.*;

class InfinityShieldParticleTest {
    private static final String SPRITE = "item/tools/infinity_shield/infinity_shield_model";
    private static final List<String> MODES = List.of("defending", "definite_defending", "float");

    @Test
    void packagedShieldModesUseTheShieldSpriteForParticles() throws IOException {
        try (var jar = new JarFile(System.getProperty("avaritia.test.jar"))) {
            var models = loadShieldModels(jar);
            try (var png = open(jar, "textures/" + SPRITE + ".png")) {
                assertNotNull(ImageIO.read(png), SPRITE);
            }

            // Resolve both parent chains with the game's own texture slot resolver.
            var discovery = new ModelDiscovery(models, new UnbakedModel() {});
            discovery.addRoot(resolver -> models.keySet().forEach(resolver::markDependency));
            var resolved = discovery.resolve();
            assertAll(models.keySet().stream().map(id -> () -> {
                var model = resolved.get(id);
                assertNotNull(model, id.toString());
                assertNotSame(discovery.missingModel(), model, id.toString());
                var slots = model.getTopTextureSlots();
                var layer = slots.getMaterial("layer0");
                assertNotNull(layer, id.toString());
                assertEquals(layer, slots.getMaterial("particle"), id + " particle");
            }));
        }
    }

    private static Map<Identifier, UnbakedModel> loadShieldModels(JarFile jar) throws IOException {
        var condition = JsonParser.parseString(read(jar, "items/infinity_shield.json")).getAsJsonObject().getAsJsonObject("model");
        assertEquals("minecraft:using_item", condition.get("property").getAsString());
        var models = new HashMap<Identifier, UnbakedModel>();
        for (String branch : List.of("on_false", "on_true")) {
            var dispatch = condition.getAsJsonObject(branch);
            assertEquals("avaritia:shield_mode", dispatch.get("property").getAsString());
            assertEquals("minecraft:special", dispatch.getAsJsonObject("fallback").get("type").getAsString());
            var entries = dispatch.getAsJsonArray("entries");
            assertEquals(MODES.size(), entries.size());
            String suffix = branch.equals("on_true") ? "_blocking" : "";
            for (int i = 0; i < MODES.size(); i++) {
                var entry = entries.get(i).getAsJsonObject();
                assertEquals(i + 1, entry.get("threshold").getAsDouble());
                var id = Identifier.parse(entry.getAsJsonObject("model").get("model").getAsString());
                assertEquals("avaritia:item/infinity_shield_" + MODES.get(i) + suffix, id.toString());
                String json = read(jar, "models/" + id.getPath() + ".json");
                var model = UnbakedModelParser.parse(new StringReader(json));
                var textures = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
                if (textures != null && textures.has("layer0")) {
                    assertEquals("avaritia:" + SPRITE, textures.get("layer0").getAsString(), id.toString());
                }
                models.put(id, model);
            }
        }
        return models;
    }

    private static String read(JarFile jar, String path) throws IOException {
        try (var input = open(jar, path)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static InputStream open(JarFile jar, String path) throws IOException {
        var file = jar.getJarEntry("assets/avaritia/" + path);
        assertNotNull(file, path);
        return jar.getInputStream(file);
    }
}
