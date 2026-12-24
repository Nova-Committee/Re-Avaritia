package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.common.crafting.recipe.InfinityCatalystCraftRecipe;
import committee.nova.mods.avaritia.util.SingularityTemplates;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

final class CatalystRemainderChecks {
    static void check(GameTestHelper helper) {
        var ingredients = NonNullList.<Ingredient>create();
        ingredients.add(Ingredient.of(Items.WATER_BUCKET));
        var recipe = new InfinityCatalystCraftRecipe(new ResourceLocation("avaritia_gametest", "catalyst"),
                "default", ingredients, 1);
        var grid = new SimpleContainer(81);
        var singularities = SingularityTemplates.get(s -> s.getIngredient() != Ingredient.EMPTY);
        helper.assertTrue(!singularities.isEmpty(), "expected registered singularities");
        for (int i = 0; i < singularities.size(); i++) {
            grid.setItem(i, singularities.get(i).copyWithCount(2));
        }
        grid.setItem(80, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(recipe.matches(grid, helper.getLevel()), "default catalyst should match stacked inputs");
        var remaining = recipe.getRemainingItems(grid);
        helper.assertTrue(ItemStack.matches(remaining.get(80), new ItemStack(Items.BUCKET)), "lost bucket");
        for (int i = 0; i < 80; i++) {
            helper.assertTrue(remaining.get(i).isEmpty(), "unexpected catalyst remainder at slot " + i);
        }
        var scripted = new InfinityCatalystCraftRecipe(new ResourceLocation("avaritia_gametest", "scripted"),
                "default", ingredients, 1);
        scripted.setTransformers((index, stack) -> index == 0 ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY);
        helper.assertTrue(scripted.matches(grid, helper.getLevel()), "scripted catalyst should match");
        helper.assertTrue(scripted.getRemainingItems(grid).get(80).is(Items.GLASS_BOTTLE),
                "declared remainder must apply before a viewer requests ingredients");
        helper.succeed();
    }
}
