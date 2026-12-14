package committee.nova.mods.avaritia.client.shader;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ClassicPackResourcesTest {
    @Test
    void classicArtUsesTheCurrentItemAndArmorShaders() {
        try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, List.of(
                pack("mod", ""), pack("classic", "resourcepacks/avaritia")))) {
            assertAll(
                    () -> assertSource(resources, "classic", "models/item/infinity_sword.json"),
                    () -> assertSource(resources, "classic", "textures/item/armor/chestplate/layer_0.png"),
                    () -> assertSource(resources, "classic", "textures/misc/cosmic/cosmic_0.png"),
                    () -> assertSource(resources, "mod", "shaders/core/cosmic.vsh"),
                    () -> assertSource(resources, "mod", "shaders/core/cosmic.fsh"),
                    () -> resources.getResource(Identifier.fromNamespaceAndPath("avaritia", "shaders/core/cosmic.json"))
                            .ifPresent(resource -> assertEquals("mod", resource.sourcePackId(), "cosmic.json"))
            );
        }
    }

    private static FilePackResources pack(String name, String prefix) {
        var info = new PackLocationInfo(name, Component.literal(name), PackSource.BUILT_IN, Optional.empty());
        var jar = new File(System.getProperty("avaritia.test.jar"));
        return new FilePackResources(info, new FilePackResources.SharedZipFileAccess(jar), prefix);
    }

    private static void assertSource(ResourceManager resources, String expected, String path) {
        var id = Identifier.fromNamespaceAndPath("avaritia", path);
        assertEquals(expected, resources.getResource(id).orElseThrow().sourcePackId(), path);
    }
}
