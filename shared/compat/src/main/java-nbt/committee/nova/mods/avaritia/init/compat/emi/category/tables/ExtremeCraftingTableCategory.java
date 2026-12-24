package committee.nova.mods.avaritia.init.compat.emi.category.tables;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.crafting.recipe.*;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record ExtremeCraftingTableCategory(ITierCraftingRecipe recipe) implements EmiRecipe {
    private static final EmiTexture TEXTURE = new EmiTexture(ResourceLocation.tryBuild(Const.MOD_ID, "textures/gui/jei/tables/extreme_jei.png"), 0, 0, 189, 162);
    public static final EmiStack WORKSTATION = EmiStack.of(ModBlocks.extreme_crafting_table.get());
    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(ResourceLocation.tryBuild(Const.MOD_ID, "extreme_crafting_table"), WORKSTATION);

    @Override
    public EmiRecipeCategory getCategory() {
        return CATEGORY;
    }

    @Override
    public @NotNull ResourceLocation getId() {
        return this.recipe.getId();
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return this.recipe.getIngredients().stream().map(EmiIngredient::of).toList();
    }

    @Override
    public List<EmiStack> getOutputs() {
        var level = Minecraft.getInstance().level;
        assert level != null;
        return List.of(EmiStack.of(this.recipe.getResultItem(level.registryAccess())));
    }

    @Override
    public boolean supportsRecipeTree() {
        return true;
    }

    @Override
    public int getDisplayWidth() {
        return 191;
    }

    @Override
    public int getDisplayHeight() {
        return 164;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        ClientLevel level = Minecraft.getInstance().level;
        assert level != null;
        NonNullList<Ingredient> inputs = recipe.getIngredients();
        ItemStack output = recipe.getResultItem(level.registryAccess());
        widgets.addTexture(TEXTURE, 1, 1);
        if (recipe instanceof ShapedTableCraftingRecipe shaped) {
            int stackIndex = 0;
            int heightOffset = Math.floorDiv(9 - shaped.getHeight(), 2);
            int widthOffset = Math.floorDiv(9 - shaped.getWidth(), 2);

            for (int i = heightOffset; i < shaped.getHeight() + heightOffset; i++)
                for (int j = widthOffset; j < shaped.getWidth() + widthOffset; j++) {
                    widgets.addSlot(EmiIngredient.of(inputs.get(stackIndex)), j * 18 + 2, i * 18 + 2).drawBack(false);
                    stackIndex++;
                }
            widgets.addSlot(EmiStack.of(output), 164, 70).large(true).recipeContext(this).drawBack(false);
        } else if (recipe instanceof ShapelessTableCraftingRecipe) {
            shapelessRecipe(widgets, inputs);
            var result = widgets.addSlot(EmiStack.of(output), 164, 70).large(true).recipeContext(this).drawBack(false);
            if (recipe instanceof InfinityCatalystCraftRecipe catalyst && "default".equals(catalyst.getGroup())) {
                result.appendTooltip(Component.translatable("recipe.avaritia.return_singularities"));
            }
        }
    }

    private void shapelessRecipe(@NotNull WidgetHolder widgetHolder, NonNullList<Ingredient> inputs) {
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                int index = j + (i * 9);
                if (index < inputs.size()) {
                    var input = widgetHolder.addSlot(EmiIngredient.of(inputs.get(index)), j * 18 + 2, i * 18 + 2).drawBack(false);
                    if (recipe instanceof InfinityCatalystCraftRecipe catalyst && catalyst.returnsSingularity(index)) {
                        input.appendTooltip(Component.translatable("recipe.avaritia.return_singularities"));
                    }
                }
            }
        }
        widgetHolder.addTexture(EmiTexture.SHAPELESS, 166, 150);
    }
}
