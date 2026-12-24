package committee.nova.mods.avaritia.compat.jei;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static committee.nova.mods.avaritia.ContractSources.MAIN_SOURCES;
import static org.junit.jupiter.api.Assertions.*;

class JeiTooltipDeduplicationTest {
    @Test
    void tooltipHookIsOnlyDeclaredOnTheClient() throws IOException {
        var path = Path.of(System.getProperty("avaritia.test.resources"), "avaritia.mixins.json");
        var config = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals("committee.nova.mods.avaritia.init.AvaritiaMixinPlugin", config.get("plugin").getAsString());
        var hook = "compat.JeiModIdHelperMixin";
        assertEquals(1, config.getAsJsonArray("client").asList().stream().filter(e -> e.getAsString().equals(hook)).count());
        assertFalse(config.getAsJsonArray("mixins").asList().stream().anyMatch(e -> e.getAsString().equals(hook)));
    }

    @Test
    void deduplicationRequiresBothItemStackAndEnabledJadeSetting() throws IOException {
        var hook = Files.readString(MAIN_SOURCES.resolve("init/mixins/compat/JeiModIdHelperMixin.java"));
        assertTrue(hook.contains("getModNameForTooltip(Lmezz/jei/api/ingredients/ITypedIngredient;)Ljava/util/Optional;"));
        assertTrue(hook.contains("JeiTooltipDeduplication.shouldSuppressItemModNameTooltip(typedIngredient)"));
        var helper = MAIN_SOURCES.resolve("compat/jei/JeiTooltipDeduplication.java");
        var source = Files.readString(helper).replaceAll("\\s+", "");
        assertTrue(source.contains("ingredient.getType()==VanillaTypes.ITEM_STACK&&IWailaConfig.get().general().showItemModNameTooltip()"));
    }
}
