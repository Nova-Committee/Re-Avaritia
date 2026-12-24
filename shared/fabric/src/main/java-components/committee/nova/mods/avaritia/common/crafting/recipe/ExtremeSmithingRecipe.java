package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.common.crafting.input.ExtremeSmithingRecipeInput;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2024/12/20 12:52
 * @Description:
 */
public class ExtremeSmithingRecipe implements Recipe<ExtremeSmithingRecipeInput> {
    public final Ingredient template;
    public final Ingredient base;
    private final List<Ingredient> additions;
    public final ItemStackTemplate result;

    public ExtremeSmithingRecipe(Ingredient pTemplate, Ingredient pBase, Ingredient additions, ItemStack pResult) {
        this(pTemplate, pBase, additions, ItemStackTemplate.fromNonEmptyStack(pResult));
    }

    public ExtremeSmithingRecipe(Ingredient pTemplate, Ingredient pBase, Ingredient additions, ItemStackTemplate pResult) {
        this(pTemplate, pBase, java.util.Collections.nCopies(3, additions), pResult);
    }

    public ExtremeSmithingRecipe(Ingredient pTemplate, Ingredient pBase, List<Ingredient> additions, ItemStackTemplate pResult) {
        if (additions.size() != 3) throw new IllegalArgumentException("Expected three smithing additions");
        this.template = pTemplate;
        this.base = pBase;
        this.additions = List.copyOf(additions);
        this.result = pResult;
    }

    public List<Ingredient> getAdditionIngredients() {
        return additions;
    }

    @Override
    public boolean matches(@NotNull ExtremeSmithingRecipeInput input, @NotNull Level level) {
        return this.template.test(input.getItem(0)) && this.base.test(input.getItem(1))
                && IngredientAssignment.matches(getAdditionIngredients(),
                        List.of(input.getItem(2), input.getItem(3), input.getItem(4)), Ingredient::test);
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull ExtremeSmithingRecipeInput input) {
        ItemStack itemstack = input.base().transmuteCopy(this.result.item().value(), this.result.count());
        itemstack.applyComponents(this.result.components());
        return itemstack;
    }

    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return this.result.create();
    }

    public boolean isTemplateIngredient(@NotNull ItemStack pStack) {
        return this.template.test(pStack);
    }

    public boolean isBaseIngredient(@NotNull ItemStack pStack) {
        return this.base.test(pStack);
    }

    public boolean isAdditionIngredient(@NotNull ItemStack pStack) {
        return getAdditionIngredients().stream().anyMatch(ingredient -> ingredient.test(pStack));
    }

    public @NotNull NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        ingredients.add(this.template);
        ingredients.add(this.base);
        ingredients.addAll(getAdditionIngredients());
        return ingredients;
    }

    @Override
    public @NotNull RecipeSerializer<? extends Recipe<ExtremeSmithingRecipeInput>> getSerializer() {
        return (RecipeSerializer<ExtremeSmithingRecipe>) ModRecipeSerializers.EXTREME_SMITHING_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<? extends Recipe<ExtremeSmithingRecipeInput>> getType() {
        return ModRecipeTypes.EXTREME_SMITHING_RECIPE.get();
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    @Override
    public @NotNull String group() {
        return "";
    }

    @Override
    public @NotNull PlacementInfo placementInfo() {
        return PlacementInfo.create(this.getIngredients());
    }

    @Override
    public @NotNull RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.SMITHING;
    }

    @Override
    public @NotNull List<RecipeDisplay> display() {
        ItemStack result = this.result.create();
        if (result.isEmpty()) {
            return List.of();
        }
        return List.of(new SmithingRecipeDisplay(
                this.template.display(),
                this.base.display(),
                new SlotDisplay.Composite(additions.stream().map(Ingredient::display).toList()),
                new SlotDisplay.ItemStackSlotDisplay(this.result),
                new SlotDisplay.ItemSlotDisplay(ModBlocks.extreme_smithing_table.get().asItem())
        ));
    }

    public boolean isIncomplete() {
        return getIngredients().stream().anyMatch(Ingredient::isEmpty);
    }

    // Read the three declarations before vanilla can flatten alternatives or expand a tag.
    private static final Codec<List<Ingredient>> ADDITIONS = Codec.either(
            RecipeCodecs.LEGACY_INGREDIENT.listOf(3, 3), RecipeCodecs.LEGACY_INGREDIENT).xmap(
            value -> value.map(list -> list, single -> java.util.Collections.nCopies(3, single)),
            list -> list.get(0) == list.get(1) && list.get(1) == list.get(2)
                    ? Either.right(list.get(0)) : Either.left(list));

    private static final MapCodec<ExtremeSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(
            p_340782_ -> p_340782_.group(
                            RecipeCodecs.LEGACY_INGREDIENT.fieldOf("template").forGetter(recipe -> recipe.template),
                            RecipeCodecs.LEGACY_INGREDIENT.fieldOf("base").forGetter(recipe -> recipe.base),
                            ADDITIONS.fieldOf("addition").forGetter(recipe -> recipe.additions),
                            RecipeCodecs.LEGACY_ITEM_STACK_TEMPLATE.fieldOf("result").forGetter(recipe -> recipe.result)
                    )
                    .apply(p_340782_, ExtremeSmithingRecipe::new)
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ExtremeSmithingRecipe> STREAM_CODEC = StreamCodec.of(
            ExtremeSmithingRecipe::toNetwork, ExtremeSmithingRecipe::fromNetwork
    );

    public static final RecipeSerializer<ExtremeSmithingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    private static ExtremeSmithingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
        Ingredient ingredient = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
        Ingredient ingredient1 = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
        var requirements = List.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer), Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
        ItemStackTemplate itemstack = ItemStackTemplate.STREAM_CODEC.decode(buffer);
        return new ExtremeSmithingRecipe(ingredient, ingredient1, requirements, itemstack);
    }

    private static void toNetwork(RegistryFriendlyByteBuf buffer, ExtremeSmithingRecipe recipe) {
        Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.template);
        Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.base);
        recipe.additions.forEach(ingredient -> Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient));
        ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.result);
    }
}
