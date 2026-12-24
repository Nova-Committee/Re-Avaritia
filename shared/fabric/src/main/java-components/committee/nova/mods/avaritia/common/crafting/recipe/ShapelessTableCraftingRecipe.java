package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.api.common.crafting.ISpecialRecipe;
import committee.nova.mods.avaritia.api.common.crafting.ITierRecipe;
import committee.nova.mods.avaritia.api.common.wrapper.ItemHandler;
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
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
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
    public final ItemStackTemplate result;
    public final int tier;
    private final TierIngredientActions actions;
    private BiFunction<Integer, ItemStack, ItemStack> transformer;

    public ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStack result) {
        this(inputs, ItemStackTemplate.fromNonEmptyStack(result), 0);
    }

    public ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStackTemplate result) {
        this(inputs, result, 0);
    }

    public ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStack result, int tier) {
        this(inputs, ItemStackTemplate.fromNonEmptyStack(result), tier);
    }

    public ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStackTemplate result, int tier) {
        this(inputs, result, tier, TierIngredientActions.NONE);
    }

    private ShapelessTableCraftingRecipe(NonNullList<Ingredient> inputs, ItemStackTemplate result, int tier, TierIngredientActions actions) {
        this.actions = actions;
        this.inputs = inputs;
        this.result = result;
        this.tier = TierIngredientActions.checkedTier(tier);
    }

    public ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return this.result.create();
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        return this.inputs;
    }

    @Override
    public @NotNull RecipeSerializer<? extends Recipe<CraftingInput>> getSerializer() {
        return (RecipeSerializer<ShapelessTableCraftingRecipe>) ModRecipeSerializers.SHAPELESS_CRAFT_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<? extends Recipe<CraftingInput>> getType() {
        return ModRecipeTypes.CRAFTING_TABLE_RECIPE.get();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= this.inputs.size();
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull ItemHandler inventory) {
        return this.result.create();
    }

    @Override
    public boolean matches(@NotNull ItemHandler inventory) {
        if (this.tier != 0 && this.tier != getTierFromSize(inventory.getSlots()))
            return false;
        var ingredients = this.getIngredients();
        if (ingredients.isEmpty()) return false;
        if (actions.present() || transformer != null) {
            return TierIngredientActions.assignment(inputs, inventory.getSlots(), inventory::getStackInSlot) != null && actions.validReplacements();
        }
        List<ItemStack> inputs = new ArrayList<>();
        int matched = 0;

        for (int i = 0; i < inventory.getSlots(); i++) {
            var stack = inventory.getStackInSlot(i);

            if (!stack.isEmpty()) {
                inputs.add(stack);

                matched++;
            }
        }

        return matched == ingredients.size() && RecipeIngredients.matches(inputs, ingredients);
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull ItemHandler inv) {
        var remaining = ITierCraftingRecipe.super.getRemainingItems(inv);

        if (actions.present() || transformer != null) {
            var slots = TierIngredientActions.assignment(inputs, inv.getSlots(), inv::getStackInSlot);
            if (slots == null) return remaining;
            for (int i = 0; i < slots.length; i++) {
                int slot = slots[i];
                var stack = inv.getStackInSlot(slot);
                if (actions.present()) actions.apply(remaining, slot, i, stack);
                else remaining.set(slot, transformer.apply(i, stack));
            }
        }

        return remaining;
    }

    @Override
    public int getTier() {
        if (this.tier > 0) return this.tier;
        return getTierFromSize(this.inputs.size());
    }

    @Override
    public boolean hasRequiredTier() {
        return this.tier > 0;
    }

    protected static int getTierFromSize(int size) {
        return size < 10 ? 1
                : size < 26 ? 2
                : size < 50 ? 3
                : 4;
    }

    @Override
    public @NotNull PlacementInfo placementInfo() {
        return PlacementInfo.create(this.getIngredients());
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
    public @NotNull RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public @NotNull List<RecipeDisplay> display() {
        return List.of(new ShapelessCraftingRecipeDisplay(
                this.inputs.stream().map(Ingredient::display).toList(),
                new SlotDisplay.ItemStackSlotDisplay(this.result),
                new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)
        ));
    }

    public void setTransformers(BiFunction<Integer, ItemStack, ItemStack> transformer) {
        this.transformer = transformer;
    }

    private DataResult<ShapelessTableCraftingRecipe> validateActions() {
        return TierActionCodecs.validate(this, actions, inputs.size(), i -> true);
    }

    public static class Serializer {
        public static final MapCodec<ShapelessTableCraftingRecipe> CODEC = RecordCodecBuilder.<ShapelessTableCraftingRecipe>mapCodec(builder ->
                builder.group(
                        RecipeCodecs.ingredientList(81, false, "Combination recipe")
                                .fieldOf("ingredients")
                                .forGetter(recipe -> recipe.inputs),
                        RecipeCodecs.LEGACY_ITEM_STACK_TEMPLATE.fieldOf("result").forGetter(recipe -> recipe.result),
                        TierActionCodecs.TIER.optionalFieldOf("tier", 0).forGetter(recipe -> recipe.tier),
                        TierActionCodecs.FIELDS.forGetter(recipe -> recipe.actions)
                ).apply(builder, ShapelessTableCraftingRecipe::new)
        ).validate(ShapelessTableCraftingRecipe::validateActions);
        public static final StreamCodec<RegistryFriendlyByteBuf, ShapelessTableCraftingRecipe> STREAM_CODEC = StreamCodec.of(
                ShapelessTableCraftingRecipe.Serializer::toNetwork, ShapelessTableCraftingRecipe.Serializer::fromNetwork
        );
        public static final RecipeSerializer<ShapelessTableCraftingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

        private static ShapelessTableCraftingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            int size = buffer.readVarInt();
            var inputs = NonNullList.<Ingredient>createWithCapacity(size);

            for (int i = 0; i < size; ++i) {
                inputs.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }

            var result = ItemStackTemplate.STREAM_CODEC.decode(buffer);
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

            ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.result);
            buffer.writeVarInt(wireTier);
            if (recipe.actions.present()) TierActionCodecs.STREAM.encode(buffer, recipe.actions);
        }
    }

}
