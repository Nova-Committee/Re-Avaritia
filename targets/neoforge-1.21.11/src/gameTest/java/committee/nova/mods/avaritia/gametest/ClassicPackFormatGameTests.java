package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.handler.PackResourceHandler;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;

@EventBusSubscriber(modid = "avaritia_gametest")
public final class ClassicPackFormatGameTests {
    private static final Identifier ID = Const.rl("classic_pack_format");

    @SubscribeEvent
    public static void registerFunction(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, ID, () -> ClassicPackFormatGameTests::checkFormat);
    }

    @SubscribeEvent
    public static void registerTest(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(ID, new TestEnvironmentDefinition.AllOf());
        event.registerTest(ID, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, ID),
                new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 40, 0, true)));
    }

    private static void checkFormat(GameTestHelper helper) {
        var type = PackType.CLIENT_RESOURCES;
        var expected = SharedConstants.getCurrentVersion().packVersion(type);
        var packs = new ArrayList<Pack>();
        PackResourceHandler.addPackFinders(new AddPackFindersEvent(type, source -> source.loadPacks(packs::add), false));
        var classic = packs.stream().filter(pack -> "mod/avaritia:resourcepacks/avaritia".equals(pack.getId()))
                .findFirst().orElseThrow();
        try (var resources = classic.open()) {
            var metadata = resources.getMetadataSection(PackMetadataSection.forPackType(type));
            helper.assertTrue(metadata != null, "Missing classic resource pack metadata");
            var range = metadata.supportedFormats();
            helper.assertTrue(classic.getCompatibility().isCompatible() && expected.equals(range.minInclusive())
                            && expected.equals(range.maxInclusive()),
                    "Expected exactly client format " + expected + ", got " + range + " (" + classic.getCompatibility() + ")");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        helper.succeed();
    }
}
