package committee.nova.mods.avaritia.init.compat.projecte;

import committee.nova.mods.avaritia.common.crafting.recipe.ITierCraftingRecipe;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.emc.mappers.recipe.BaseRecipeTypeMapper;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Collection;

@RecipeTypeMapper(requiredMods = "projecte")
public final class AvaritiaExtremeRecipeMapper extends BaseRecipeTypeMapper {

    @Override
    public String getName() {
        return "Avaritia Extreme";
    }

    @Override
    public String getTranslationKey() {
        return "";
    }

    @Override
    public String getDescription() {
        return "Maps Avaritia tiered shaped and shapeless recipes.";
    }

    @Override
    public boolean canHandle(RecipeType<?> recipeType) {
        return recipeType == ModRecipeTypes.CRAFTING_TABLE_RECIPE.get();
    }

    @Override
    protected ItemStack getResultStack(Recipe<?> recipe, RegistryAccess registryAccess) {
        return recipe instanceof ITierCraftingRecipe tierRecipe
                ? tierRecipe.getResultItem(registryAccess)
                : super.getResultStack(recipe, registryAccess);
    }

    @Override
    protected Collection<Ingredient> getIngredients(Recipe<?> recipe) {
        return recipe instanceof ITierCraftingRecipe tierRecipe
                ? tierRecipe.getIngredients()
                : super.getIngredients(recipe);
    }
}
