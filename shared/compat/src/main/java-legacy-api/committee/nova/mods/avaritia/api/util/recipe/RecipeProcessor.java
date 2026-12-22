package committee.nova.mods.avaritia.api.util.recipe;

import com.google.gson.JsonElement;
//? if <26.3 {
/*import net.minecraft.resources.ResourceLocation;
*///?} else {
import net.minecraft.resources.Identifier;
//?}

import java.util.Map;

/**
 * @author cnlimiter
 */
public class RecipeProcessor {
    //? if <26.3 {
    /*public static void processRecipes(Map<ResourceLocation, JsonElement> recipes,
                                      Map<ResourceLocation, ConfigRecipeManager.RecipeConfig> configRecipes) {
    *///?} else {
    public static void processRecipes(Map<Identifier, JsonElement> recipes,
                                      Map<Identifier, ConfigRecipeManager.RecipeConfig> configRecipes) {
    //?}
        // 按优先级处理配方
        configRecipes.entrySet().stream()
                .sorted((e1, e2) -> {
                    // 可以根据文件名或其他属性定义优先级
                    return e1.getKey().toString().compareTo(e2.getKey().toString());
                })
                .forEach(entry -> {
                    //? if <26.3 {
                    /*ResourceLocation id = entry.getKey();
                    *///?} else {
                    Identifier id = entry.getKey();
                    //?}
                    ConfigRecipeManager.RecipeConfig config = entry.getValue();

                    switch (config.action) {
                        case ADD:
                            recipes.put(id, config.recipeData);
                            break;
                        case REMOVE:
                            recipes.remove(id);
                            break;
                        case REPLACE:
                            recipes.put(id, config.recipeData);
                            break;
                    }
                });
    }
}
