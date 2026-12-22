package committee.nova.mods.avaritia.compat.jei.category;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.crafting.recipe.ExtremeSmithingRecipe;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import net.minecraft.client.Minecraft;
//? if 1.21.11 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.NotNull;

public class ExtremeSmithingRecipeCategory implements IRecipeCategory<RecipeHolder<ExtremeSmithingRecipe>> {
    public static final IRecipeHolderType<ExtremeSmithingRecipe> RECIPE_TYPE = IRecipeHolderType.create(Identifier.fromNamespaceAndPath(Const.MOD_ID, "extreme_smithing"));
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Const.MOD_ID, "textures/gui/jei/extreme_smithing_jei.png");
    private final IDrawable icon;
    private final IDrawable background;

    public ExtremeSmithingRecipeCategory(IGuiHelper helper) {
        this.background = helper.createDrawable(TEXTURE, 0, 0, 170, 64);
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.extreme_smithing_table.get()));
    }

    @Override
    public @NotNull IRecipeHolderType<ExtremeSmithingRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public @NotNull Component getTitle() {
        return Component.translatable("jei.category.avaritia.extreme_smithing_table");
    }

    @Override
    public int getWidth() {
        return 170;
    }

    @Override
    public int getHeight() {
        return 64;
    }

    @Override
    //? if 1.21.11 {
    /*public void draw(@NotNull RecipeHolder<ExtremeSmithingRecipe> recipe, @NotNull IRecipeSlotsView recipeSlotsView, @NotNull GuiGraphics guiGraphics, double mouseX, double mouseY) {
    *///?} else {
    public void draw(@NotNull RecipeHolder<ExtremeSmithingRecipe> recipe, @NotNull IRecipeSlotsView recipeSlotsView, @NotNull GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
    //?}
        this.background.draw(guiGraphics);
    }

    @Override
    public @NotNull IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, @NotNull RecipeHolder<ExtremeSmithingRecipe> recipeHolder, @NotNull IFocusGroup focuses) {
        var recipe = recipeHolder.value();
        var additions = recipe.getAdditionIngredients();
        builder.addSlot(RecipeIngredientRole.INPUT, 27, 23).add(recipe.template);
        builder.addSlot(RecipeIngredientRole.INPUT, 45, 23).add(recipe.base);
        builder.addSlot(RecipeIngredientRole.INPUT, 63, 23).add(additions.get(1));
        builder.addSlot(RecipeIngredientRole.INPUT, 45, 5).add(additions.get(0));
        builder.addSlot(RecipeIngredientRole.INPUT, 45, 41).add(additions.get(2));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 117, 23).add(getResultItem(recipe));
        builder.moveRecipeTransferButton(160, 68);
    }

    public static ItemStack getResultItem(ExtremeSmithingRecipe recipe) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            throw new NullPointerException("level must not be null.");
        }
        return recipe.getResultItem(minecraft.level.registryAccess());
    }

    @Override
    public boolean isHandled(@NotNull RecipeHolder<ExtremeSmithingRecipe> recipeHolder) {
        return !recipeHolder.value().isIncomplete();
    }
}
