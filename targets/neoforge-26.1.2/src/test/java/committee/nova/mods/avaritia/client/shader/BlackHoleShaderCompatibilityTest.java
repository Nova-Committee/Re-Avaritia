package committee.nova.mods.avaritia.client.shader;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Black hole shader compatibility")
class BlackHoleShaderCompatibilityTest {
    private static final String SHADER_PATH = "assets/avaritia/shaders/core/black_hole.fsh";
    private static final String DISK_PATH = "assets/minecraft/shaders/include/avaritia_black_hole_disk.glsl";
    private static final Pattern BUILT_IN_NOISE_DECLARATION = Pattern.compile(
            "\\b(?:float|vec[234])\\s+noise[1-4]\\s*\\("
    );

    @Test
    @DisplayName("does not overload GLSL built-in noise functions")
    void avoidsBuiltInNoiseFunctionNames() throws IOException {
        String fragment = loadShader(SHADER_PATH);
        String disk = loadShader(DISK_PATH);

        assertAll(
                () -> assertTrue(fragment.contains("<minecraft:avaritia_black_hole_disk.glsl>"),
                        "the fragment stage must include the packaged disk shader"),
                () -> assertFalse(BUILT_IN_NOISE_DECLARATION.matcher(fragment + disk).find(),
                        "GLSL noise1-noise4 are built-ins and cannot be overloaded with a different return type")
        );
    }

    private static String loadShader(String path) throws IOException {
        try (InputStream stream = BlackHoleShaderCompatibilityTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(stream, "missing shader resource: " + path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
