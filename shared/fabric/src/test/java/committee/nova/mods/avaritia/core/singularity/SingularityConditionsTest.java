package committee.nova.mods.avaritia.core.singularity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import committee.nova.mods.avaritia.api.init.data.ResourceConditions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SingularityConditionsTest {
    @Test
    void convertsOnlyLegacyModChecksAndKeepsTheOriginalDefinition() {
        String json = """
                {"conditions":[{"type":"forge:mod_loaded","modid":"first"},
                               {"type":"avaritia:and","values":[{"type":"avaritia:true"},
                                 {"type":"avaritia:not","value":{"type":"forge:mod_loaded","modid":"second"}}]},
                               {"type":"avaritia:or","values":[{"type":"forge:mod_loaded","modid":"third"}]}],
                 "ingredient":{"tag":"forge:ingots/tin"}}
                """;
        JsonObject original = JsonParser.parseString(json).getAsJsonObject();
        assertEquals(JsonParser.parseString(json.replace("forge:mod_loaded", "avaritia:mod_loaded")),
                SingularityConditions.normalize(original));
        assertEquals(JsonParser.parseString(json), original);
    }

    @Test
    void keepsNativeGatesAndRejectsUnrecognizedTypes() {
        JsonObject definition = JsonParser.parseString("""
                {"conditions":[{"type":"avaritia:not","value":{"type":"avaritia:true"}}]}
                """).getAsJsonObject();
        assertFalse(ResourceConditions.processConditions(SingularityConditions.normalize(definition)));
        for (String key : new String[]{"conditions", "avaritia:conditions"}) {
            definition.add(key, JsonParser.parseString("[{\"type\":\"forge:unknown\"}]"));
            assertThrows(JsonSyntaxException.class,
                    () -> ResourceConditions.processConditions(SingularityConditions.normalize(definition)));
        }
    }
}
