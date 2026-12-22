package committee.nova.mods.avaritia.init.compat.projecte;

import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.IRecipeTypeMapper;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

@RecipeTypeMapper(requiredMods = "projecte")
public final class AvaritiaCompressorRecipeMapper implements IRecipeTypeMapper {

    @Override
    public String getName() {
        return "Avaritia Compressor";
    }

    @Override
    public String getTranslationKey() {
        return "";
    }

    @Override
    public String getDescription() {
        return "Maps Avaritia compressor recipes with the ProjectE time-cost policy.";
    }

    @Override
    public boolean canHandle(RecipeType<?> recipeType) {
        return recipeType == ModRecipeTypes.COMPRESSOR_RECIPE.get();
    }

    @Override
    public boolean handleRecipe(IMappingCollector<NormalizedSimpleStack, Long> collector, RecipeHolder<?> recipeHolder,
                                RegistryAccess registryAccess, INSSFakeGroupManager fakeGroupManager) {
        if (!(recipeHolder.value() instanceof ICompressorRecipe recipe)) {
            return false;
        }
        ItemStack result = recipe.getResultItem(registryAccess);
        if (result.isEmpty()) {
            return false;
        }
        long amount = (long) recipe.getInputCount() * recipe.getTimeCost() / 240;
        if (amount <= 0 || amount > Integer.MAX_VALUE) {
            return false;
        }
        NSSItem output = NSSItem.createItem(result);
        boolean handled = false;
        for (Ingredient ingredient : recipe.getIngredients()) {
            for (Holder<Item> holder : ingredient.items().toList()) {
                Object2IntArrayMap<NormalizedSimpleStack> inputs = new Object2IntArrayMap<>(1);
                inputs.put(NSSItem.createItem(new ItemStack(holder)), (int) amount);
                collector.addConversion(result.getCount(), output, inputs);
                handled = true;
            }
        }
        return handled;
    }
}
