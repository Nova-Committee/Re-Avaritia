package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.api.common.crafting.ITierCraftingRecipe;
import committee.nova.mods.avaritia.api.common.crafting.RecipeCodecs;
import committee.nova.mods.avaritia.api.common.crafting.ShapedRecipePatternCodecs;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import committee.nova.mods.avaritia.api.utils.java.TriFunction;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import lombok.Getter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/2 9:16
 * Version: 1.0
 * from <a href="https://github.com/BlakeBr0/ExtendedCrafting/blob/1.21/src/main/java/com/blakebr0/extendedcrafting/crafting/recipe/ShapedTableRecipe.java">...</a>
 */
public class ShapedTableCraftingRecipe implements ITierCraftingRecipe {
    public final ShapedRecipePattern pattern;
    public final ItemStackTemplate result;
    public final int tier;
    private final TierIngredientActions actions;
    @Getter
    private final boolean compatible;
    private TriFunction<Integer, Integer, ItemStack, ItemStack> transformers;

    public ShapedTableCraftingRecipe(ShapedRecipePattern pattern, ItemStack result) {
        this(pattern, ItemStackTemplate.fromNonEmptyStack(result), 0, false);
    }

    public ShapedTableCraftingRecipe(ShapedRecipePattern pattern, ItemStackTemplate result) {
        this(pattern, result, 0, false);
    }

    public ShapedTableCraftingRecipe(ShapedRecipePattern pattern, ItemStack result, int tier, boolean compatible) {
        this(pattern, ItemStackTemplate.fromNonEmptyStack(result), tier, compatible);
    }

    public ShapedTableCraftingRecipe(ShapedRecipePattern pattern, ItemStackTemplate result, int tier, boolean compatible) {
        this(pattern, result, tier, compatible, TierIngredientActions.NONE);
    }

    private ShapedTableCraftingRecipe(ShapedRecipePattern pattern, ItemStackTemplate result, int tier, boolean compatible, TierIngredientActions actions) {
        this.actions = actions;
        this.pattern = pattern;
        this.result = result;
        this.tier = TierIngredientActions.checkedTier(tier);
        this.compatible = compatible;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return this.result.create();
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull TierInput input) {
        return this.result.create();
    }

    @Override
    public boolean matches(@NotNull TierInput input, @NotNull Level level) {
        if (this.tier != 0 && this.tier != input.tier())
            return false;

        return this.pattern.matches(input) && actions.validReplacements();
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        this.pattern.ingredients().forEach(ingredient -> ingredient.ifPresent(ingredients::add));
        return ingredients;
    }

    @Override
    public @NotNull RecipeSerializer<? extends Recipe<TierInput>> getSerializer() {
        return ModRecipeSerializers.SHAPED_CRAFT_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<? extends Recipe<TierInput>> getType() {
        return ModRecipeTypes.CRAFTING_TABLE_RECIPE.get();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= this.pattern.width() && height >= this.pattern.height();
    }

    @Override
    public @NotNull PlacementInfo placementInfo() {
        return PlacementInfo.createFromOptionals(this.pattern.ingredients());
    }

    @Override
    public @NotNull List<RecipeDisplay> display() {
        return List.of(new ShapedCraftingRecipeDisplay(
                this.pattern.width(),
                this.pattern.height(),
                this.pattern.ingredients().stream().map(Ingredient::optionalIngredientToDisplay).toList(),
                new SlotDisplay.ItemStackSlotDisplay(this.result),
                new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)
        ));
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull TierInput inventory) {
        var remaining = ITierCraftingRecipe.super.getRemainingItems(inventory);

        if (actions.present()) {
            int w = pattern.width(), h = pattern.height();
            if (inventory.width() != w || inventory.height() != h) return remaining;
            boolean mirror = checkMatch(inventory, true) && !checkMatch(inventory, false);
            actions.shaped(remaining, inventory::getItem, w, 0, 0, w, h, mirror);
        } else if (this.transformers != null) {
            var width = this.pattern.width();
            var height = this.pattern.height();

            if (inventory.width() != width && inventory.height() != height)
                return remaining;

            if (this.checkMatch(inventory, true)) {
                for (int i = 0; i < height; i++) {
                    for (int j = 0; j < width; j++) {
                        int index = width - j - 1 + i * width;
                        var stack = inventory.getItem(j, i);

                        remaining.set(index, this.transformers.apply(j, i, stack));
                    }
                }
            } else if (this.checkMatch(inventory, false)) {
                for (int i = 0; i < height; i++) {
                    for (int j = 0; j < width; j++) {
                        int index = j + i * width;
                        var stack = inventory.getItem(j, i);

                        remaining.set(index, this.transformers.apply(j, i, stack));
                    }
                }
            }
        }

        return remaining;
    }

    @Override
    public int getTier() {
        if (this.tier > 0) return this.tier;
        var width = this.pattern.width();
        var height = this.pattern.height();
        return width < 4 && height < 4 ? 1
                : width < 6 && height < 6 ? 2
                : width < 8 && height < 8 ? 3
                : 4;
    }

    @Override
    public boolean hasRequiredTier() {
        return this.tier > 0;
    }

    public int getWidth() {
        return this.pattern.width();
    }

    public int getHeight() {
        return this.pattern.height();
    }

    private boolean checkMatch(TierInput inventory, boolean symmetrical) {
        var width = this.pattern.width();
        var height = this.pattern.height();
        var ingredients = this.pattern.ingredients();

        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                java.util.Optional<Ingredient> ingredient;
                if (symmetrical) {
                    ingredient = ingredients.get(width - j - 1 + i * width);
                } else {
                    ingredient = ingredients.get(j + i * width);
                }

                var stack = inventory.getItem(j, i);
                if (!Ingredient.testOptionalIngredient(ingredient, stack)) {
                    return false;
                }
            }
        }

        return true;
    }

    public void setTransformers(TriFunction<Integer, Integer, ItemStack, ItemStack> transformers) {
        this.transformers = transformers;
    }

    private DataResult<ShapedTableCraftingRecipe> validateActions() {
        return TierActionCodecs.validate(this, actions, pattern.ingredients().size(), i -> pattern.ingredients().get(i).isPresent());
    }

    public static class Serializer {
        public static final MapCodec<ShapedTableCraftingRecipe> CODEC = RecordCodecBuilder.<ShapedTableCraftingRecipe>mapCodec(builder ->
                builder.group(
                        ShapedRecipePatternCodecs.MAP_CODEC.forGetter(recipe -> recipe.pattern),
                        RecipeCodecs.LEGACY_ITEM_STACK_TEMPLATE.fieldOf("result").forGetter(recipe -> recipe.result),
                        TierActionCodecs.TIER.optionalFieldOf("tier", 0).forGetter(recipe -> recipe.tier),
                        Codec.BOOL.optionalFieldOf("compatible", false).forGetter(recipe -> recipe.compatible),
                        TierActionCodecs.FIELDS.forGetter(recipe -> recipe.actions)
                        ).apply(builder, ShapedTableCraftingRecipe::new)
        ).validate(ShapedTableCraftingRecipe::validateActions);
        public static final StreamCodec<RegistryFriendlyByteBuf, ShapedTableCraftingRecipe> STREAM_CODEC = StreamCodec.of(
                ShapedTableCraftingRecipe.Serializer::toNetwork, ShapedTableCraftingRecipe.Serializer::fromNetwork
        );
        public static final RecipeSerializer<ShapedTableCraftingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

        private static ShapedTableCraftingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            var pattern = ShapedRecipePattern.STREAM_CODEC.decode(buffer);
            var result = ItemStackTemplate.STREAM_CODEC.decode(buffer);
            int tier = buffer.readVarInt();
            var compatible = buffer.readBoolean();

            var actions = tier < 0 ? TierActionCodecs.STREAM.decode(buffer) : TierIngredientActions.NONE;
            if (tier < 0) tier = ~tier;
            return new ShapedTableCraftingRecipe(pattern, result, tier, compatible, actions).validateActions().getOrThrow();
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, ShapedTableCraftingRecipe recipe) {
            int wireTier = recipe.actions.wireTier(recipe.tier);
            recipe.validateActions().getOrThrow();
            ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.pattern);
            ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.result);
            buffer.writeVarInt(wireTier);
            buffer.writeBoolean(recipe.compatible);
            if (recipe.actions.present()) TierActionCodecs.STREAM.encode(buffer, recipe.actions);
        }
    }

}
