package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.common.crafting.input.ExtremeSmithingRecipeInput;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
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
    public final ItemStack result;

    public ExtremeSmithingRecipe(Ingredient pTemplate, Ingredient pBase, Ingredient additions, ItemStack pResult) {
        this(pTemplate, pBase, java.util.Collections.nCopies(3, additions), pResult);
    }

    public ExtremeSmithingRecipe(Ingredient pTemplate, Ingredient pBase, List<Ingredient> additions, ItemStack pResult) {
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
    public @NotNull ItemStack assemble(@NotNull ExtremeSmithingRecipeInput input, HolderLookup.@NotNull Provider registries) {
        ItemStack itemstack = input.base().transmuteCopy(this.result.getItem(), this.result.getCount());
        itemstack.applyComponents(this.result.getComponentsPatch());
        return itemstack;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return this.result;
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

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        ingredients.add(this.template);
        ingredients.add(this.base);
        ingredients.addAll(getAdditionIngredients());
        return ingredients;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.EXTREME_SMITHING_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return ModRecipeTypes.EXTREME_SMITHING_RECIPE.get();
    }

    @Override
    public boolean isIncomplete() {
        return getIngredients().stream().anyMatch(Ingredient::hasNoItems);
    }

    // Read the three declarations before vanilla can flatten alternatives or expand a tag.
    private static final Codec<List<Ingredient>> ADDITIONS = Codec.either(
            Ingredient.CODEC.listOf(3, 3), Ingredient.CODEC).xmap(
            value -> value.map(list -> list, single -> java.util.Collections.nCopies(3, single)),
            list -> list.get(0) == list.get(1) && list.get(1) == list.get(2)
                    ? Either.right(list.get(0)) : Either.left(list));

    public static class Serializer implements RecipeSerializer<ExtremeSmithingRecipe> {
        private static final MapCodec<ExtremeSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(
                p_340782_ -> p_340782_.group(
                                Ingredient.CODEC.fieldOf("template").forGetter(recipe -> recipe.template),
                                Ingredient.CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
                                ADDITIONS.fieldOf("addition").forGetter(recipe -> recipe.additions),
                                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
                        )
                        .apply(p_340782_, ExtremeSmithingRecipe::new)
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, ExtremeSmithingRecipe> STREAM_CODEC = StreamCodec.of(
                ExtremeSmithingRecipe.Serializer::toNetwork, ExtremeSmithingRecipe.Serializer::fromNetwork
        );

        @Override
        public @NotNull MapCodec<ExtremeSmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, ExtremeSmithingRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static ExtremeSmithingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            Ingredient ingredient = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            Ingredient ingredient1 = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            var requirements = List.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer), Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            ItemStack itemstack = ItemStack.STREAM_CODEC.decode(buffer);
            return new ExtremeSmithingRecipe(ingredient, ingredient1, requirements, itemstack);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, ExtremeSmithingRecipe recipe) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.template);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.base);
            recipe.additions.forEach(ingredient -> Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient));
            ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
        }
    }
}
