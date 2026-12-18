package committee.nova.mods.avaritia.init.compat.projecte;

import committee.nova.mods.avaritia.common.crafting.recipe.ExtremeSmithingRecipe;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.emc.mappers.recipe.BaseRecipeTypeMapper;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Collection;
import java.util.List;

@RecipeTypeMapper(requiredMods = "projecte")
public final class AvaritiaExtremeSmithingMapper extends BaseRecipeTypeMapper {

    @Override
    public String getName() {
        return "Avaritia Extreme Smithing";
    }

    @Override
    public String getTranslationKey() {
        return "";
    }

    @Override
    public String getDescription() {
        return "Maps Avaritia smithing recipes, including all three consumed addition slots.";
    }

    @Override
    public boolean canHandle(RecipeType<?> recipeType) {
        return recipeType == ModRecipeTypes.EXTREME_SMITHING_RECIPE.get();
    }

    @Override
    protected ItemStack getResultStack(Recipe<?> recipe, RegistryAccess registryAccess) {
        return recipe instanceof ExtremeSmithingRecipe smithingRecipe
                ? smithingRecipe.result.create()
                : super.getResultStack(recipe, registryAccess);
    }

    @Override
    protected Collection<Ingredient> getIngredients(Recipe<?> recipe) {
        return recipe instanceof ExtremeSmithingRecipe smithingRecipe
                ? List.of(smithingRecipe.template, smithingRecipe.base,
                        smithingRecipe.additions, smithingRecipe.additions, smithingRecipe.additions)
                : super.getIngredients(recipe);
    }
}
