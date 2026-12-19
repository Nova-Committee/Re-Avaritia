package committee.nova.mods.avaritia.api.init.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecipeConditionsTest {
    @Test
    void leavesForeignConditionsToTheirOwner() {
        JsonObject recipe = JsonParser.parseString("""
                {"conditions":[{"type":"forge:mod_loaded","modid":"absent"},
                               {"type":"other:gate"},{"type":{}},{"condition":"minecraft:random_chance"}],
                 "fabric:load_conditions":[{"condition":"fabric:all_mods_loaded","values":["other"]}]}
                """).getAsJsonObject();
        JsonObject original = recipe.deepCopy();
        assertTrue(ResourceConditions.processRecipeConditions(recipe));
        assertEquals(original, recipe);
    }

    @Test
    void keepsLegacyAvaritiaGatesAndExplicitPrecedence() {
        JsonObject recipe = JsonParser.parseString("""
                {"conditions":[{"type":"forge:mod_loaded","modid":"absent"},
                               {"type":"avaritia:true"},{"type":"avaritia:false"}]}
                """).getAsJsonObject();
        assertFalse(ResourceConditions.processRecipeConditions(recipe));
        recipe.add("avaritia:conditions", JsonParser.parseString("[{\"type\":\"avaritia:true\"}]"));
        assertTrue(ResourceConditions.processRecipeConditions(recipe));
        recipe.add("avaritia:conditions", JsonParser.parseString("[{\"type\":\"avaritia:false\"}]"));
        assertFalse(ResourceConditions.processRecipeConditions(recipe));
    }

    @Test
    void stillReportsInvalidAvaritiaGates() {
        for (String json : new String[]{
                "{\"conditions\":[{\"type\":\"avaritia:typo\"}]}",
                "{\"avaritia:conditions\":[{\"type\":\"forge:mod_loaded\",\"modid\":\"minecraft\"}]}",
                "{\"avaritia:conditions\":[{\"type\":\"other:typo\"}]}"}) {
            JsonObject recipe = JsonParser.parseString(json).getAsJsonObject();
            assertThrows(JsonSyntaxException.class, () -> ResourceConditions.processRecipeConditions(recipe));
        }
    }
}
