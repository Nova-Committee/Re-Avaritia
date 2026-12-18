package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.api.common.crafting.ITierCraftingRecipe;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import lombok.Getter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import org.jetbrains.annotations.NotNull;

import java.util.function.BiFunction;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/2 9:16
 * Version: 1.0
 */
public class ShapelessTableCraftingRecipe implements ITierCraftingRecipe {
    @Getter
    public final NonNullList<Ingredient> inputs;
    public final ItemStack result;
    public final int tier;
    private final TierIngredientActions actions;
    private BiFunction<Integer, ItemStack, ItemStack> transformer;

    public ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStack result) {
        this(inputs, result, 0);
    }

    public ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStack result, int tier) {
        this(inputs, result, tier, TierIngredientActions.NONE);
    }

    private ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStack result, int tier, TierIngredientActions actions) {
        this.actions = actions;
        this.inputs = inputs;
        this.result = result;
        this.tier = TierIngredientActions.checkedTier(tier);
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return this.result;
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        return this.inputs;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SHAPELESS_CRAFT_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return ModRecipeTypes.CRAFTING_TABLE_RECIPE.get();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= this.inputs.size();
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull TierInput input, HolderLookup.@NotNull Provider registries) {
        return this.result.copy();
    }
    @Override
    public boolean matches(@NotNull TierInput input, @NotNull Level level) {
        if (this.tier != 0 && this.tier != input.tier())
            return false;

        if (this.inputs.size() != input.ingredientCount())
            return false;

        if (actions.present() || transformer != null) {
            return TierIngredientActions.assignment(inputs, input.size(), input::getItem) != null;
        }
        var inputs = NonNullList.<ItemStack>create();
        int matched = 0;

        for (var i = 0; i < input.size(); i++) {
            var item = input.getItem(i);
            if (!item.isEmpty()) {
                inputs.add(item);
                matched++;
            }
        }

        return matched == this.inputs.size() && RecipeMatcher.findMatches(inputs, this.inputs) != null;
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull TierInput inventory) {
        var remaining = ITierCraftingRecipe.super.getRemainingItems(inventory);

        if (actions.present() || transformer != null) {
            var slots = TierIngredientActions.assignment(inputs, inventory.size(), inventory::getItem);
            if (slots == null) return remaining;
            for (int i = 0; i < slots.length; i++) {
                int slot = slots[i];
                var stack = inventory.getItem(slot);
                if (actions.present()) actions.apply(remaining, slot, i, stack);
                else remaining.set(slot, transformer.apply(i, stack));
            }
        }

        return remaining;
    }

    @Override
    public int getTier() {
        if (this.tier > 0) return this.tier;
        var size = this.inputs.size();
        return size < 10 ? 1
                : size < 26 ? 2
                : size < 50 ? 3
                : 4;
    }

    @Override
    public boolean hasRequiredTier() {
        return this.tier > 0;
    }

    public void setTransformers(BiFunction<Integer, ItemStack, ItemStack> transformer) {
        this.transformer = transformer;
    }

    private DataResult<ShapelessTableCraftingRecipe> validateActions() {
        return TierActionCodecs.validate(this, actions, inputs.size(), i -> !inputs.get(i).isEmpty());
    }

    public static class Serializer implements RecipeSerializer<ShapelessTableCraftingRecipe> {
        public static final MapCodec<ShapelessTableCraftingRecipe> CODEC = RecordCodecBuilder.<ShapelessTableCraftingRecipe>mapCodec(builder ->
                builder.group(
                        Ingredient.CODEC_NONEMPTY
                                .listOf()
                                .fieldOf("ingredients")
                                .flatXmap(
                                        field -> {
                                            var max = 81;
                                            var ingredients = field.toArray(Ingredient[]::new);
                                            if (ingredients.length == 0) {
                                                return DataResult.error(() -> "No ingredients for Combination recipe");
                                            } else {
                                                return ingredients.length > max
                                                        ? DataResult.error(() -> "Too many ingredients for Combination recipe. The maximum is: %s".formatted(max))
                                                        : DataResult.success(NonNullList.of(Ingredient.EMPTY, ingredients));
                                            }
                                        },
                                        DataResult::success
                                )
                                .forGetter(recipe -> recipe.inputs),
                        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                        TierActionCodecs.TIER.optionalFieldOf("tier", 0).forGetter(recipe -> recipe.tier),
                        TierActionCodecs.FIELDS.forGetter(recipe -> recipe.actions)
                ).apply(builder, ShapelessTableCraftingRecipe::new)
        ).validate(ShapelessTableCraftingRecipe::validateActions);
        public static final StreamCodec<RegistryFriendlyByteBuf, ShapelessTableCraftingRecipe> STREAM_CODEC = StreamCodec.of(
                ShapelessTableCraftingRecipe.Serializer::toNetwork, ShapelessTableCraftingRecipe.Serializer::fromNetwork
        );
        @Override
        public @NotNull MapCodec<ShapelessTableCraftingRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, ShapelessTableCraftingRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static ShapelessTableCraftingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            int size = buffer.readVarInt();
            var inputs = NonNullList.withSize(size, Ingredient.EMPTY);

            for (int i = 0; i < size; ++i) {
                inputs.set(i, Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }

            var result = ItemStack.STREAM_CODEC.decode(buffer);
            int tier = buffer.readVarInt();

            var actions = tier < 0 ? TierActionCodecs.STREAM.decode(buffer) : TierIngredientActions.NONE;
            if (tier < 0) tier = ~tier;
            return new ShapelessTableCraftingRecipe(inputs, result, tier, actions).validateActions().getOrThrow();
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, ShapelessTableCraftingRecipe recipe) {
            int wireTier = recipe.actions.wireTier(recipe.tier);
            recipe.validateActions().getOrThrow();
            buffer.writeVarInt(recipe.inputs.size());

            for (var ingredient : recipe.inputs) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
            }

            ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
            buffer.writeVarInt(wireTier);
            if (recipe.actions.present()) TierActionCodecs.STREAM.encode(buffer, recipe.actions);
        }
    }

}
