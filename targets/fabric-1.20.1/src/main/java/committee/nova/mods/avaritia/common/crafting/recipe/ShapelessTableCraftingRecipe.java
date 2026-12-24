package committee.nova.mods.avaritia.common.crafting.recipe;

import com.google.gson.JsonObject;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import committee.nova.mods.avaritia.api.common.wrapper.ItemHandler;
import committee.nova.mods.avaritia.api.common.wrapper.ContainerItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 9:16
 * Version: 1.0
 */
public class ShapelessTableCraftingRecipe implements ITierCraftingRecipe {
    public final NonNullList<Ingredient> inputs;
    private final ResourceLocation recipeId;
    private final ItemStack output;
    private final int tier;
    private final TierIngredientActions actions;
    private BiFunction<Integer, ItemStack, ItemStack> transformers;

    public ShapelessTableCraftingRecipe(ResourceLocation recipeId, NonNullList<Ingredient> inputs, ItemStack output) {
        this(recipeId, inputs, output, 0);
    }

    public ShapelessTableCraftingRecipe(ResourceLocation recipeId, NonNullList<Ingredient> inputs, ItemStack output, int tier) {
        this(recipeId, inputs, output, tier, TierIngredientActions.NONE);
    }

    private ShapelessTableCraftingRecipe(ResourceLocation recipeId, NonNullList<Ingredient> inputs, ItemStack output, int tier, TierIngredientActions actions) {
        TierActionCodecs.validate(actions, inputs);
        this.actions = actions;
        this.recipeId = recipeId;
        this.inputs = inputs;
        this.output = output;
        this.tier = TierIngredientActions.checkedTier(tier);
    }

    protected static int getTierFromSize(int size) {
        return size < 10 ? 1
                : size < 26 ? 2
                : size < 50 ? 3
                : 4;
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull RegistryAccess p_267052_) {
        return this.output;
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        return this.inputs;
    }

    @Override
    public @NotNull ResourceLocation getId() {
        return this.recipeId;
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
    public ItemStack assemble(ItemHandler inventory) {
        return this.output.copy();
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull Container inv, @NotNull RegistryAccess p_267052_) {
        return this.output.copy();
    }

    @Override
    public boolean matches(ItemHandler inventory) {
        if (this.tier != 0 && this.tier != getTierFromSize(inventory.getSlots()))
            return false;
        var ingredients = this.getIngredients();
        if (ingredients.isEmpty()) return false;
        if (actions.present() || transformers != null) {
            return TierIngredientActions.assignment(inputs, inventory.getSlots(), inventory::getStackInSlot) != null;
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
    public boolean matches(@NotNull Container inv, @NotNull Level level) {
        return this.matches(new ContainerItemHandler(inv));
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull ItemHandler inv) {
        var remaining = ITierCraftingRecipe.super.getRemainingItems(inv);

        if (actions.present() || transformers != null) {
            var slots = TierIngredientActions.assignment(inputs, inv.getSlots(), inv::getStackInSlot);
            if (slots == null) return remaining;
            for (int i = 0; i < slots.length; i++) {
                int slot = slots[i];
                var stack = inv.getStackInSlot(slot);
                if (actions.present()) actions.apply(remaining, slot, i, stack);
                else remaining.set(slot, transformers.apply(i, stack));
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

    public void setTransformers(BiFunction<Integer, ItemStack, ItemStack> transformers) {
        this.transformers = transformers;
    }

    public static class Serializer implements RecipeSerializer<ShapelessTableCraftingRecipe> {
        @Override
        public @NotNull ShapelessTableCraftingRecipe fromJson(@NotNull ResourceLocation recipeId, @NotNull JsonObject json) {
            NonNullList<Ingredient> inputs = NonNullList.create();
            var ingredients = GsonHelper.getAsJsonArray(json, "ingredients");

            for (int i = 0; i < ingredients.size(); i++) {
                inputs.add(Ingredient.fromJson(ingredients.get(i)));
            }

            var output = RecipeIngredients.resultFromJson(GsonHelper.getAsJsonObject(json, "result"));
            int tier = TierActionCodecs.tier(json);

            return new ShapelessTableCraftingRecipe(recipeId, inputs, output, tier, TierActionCodecs.parse(json));
        }

        @Override
        public ShapelessTableCraftingRecipe fromNetwork(@NotNull ResourceLocation recipeId, FriendlyByteBuf buffer) {
            int size = buffer.readVarInt();
            var inputs = NonNullList.withSize(size, Ingredient.EMPTY);

            for (int i = 0; i < size; ++i) {
                inputs.set(i, Ingredient.fromNetwork(buffer));
            }

            var output = buffer.readItem();
            int tier = buffer.readVarInt();

            var actions = TierActionCodecs.read(buffer, tier);
            if (tier < 0) tier = ~tier;
            return new ShapelessTableCraftingRecipe(recipeId, inputs, output, tier, actions);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, ShapelessTableCraftingRecipe recipe) {
            int wireTier = recipe.actions.wireTier(recipe.tier);
            TierActionCodecs.validate(recipe.actions, recipe.inputs);
            buffer.writeVarInt(recipe.inputs.size());

            for (var ingredient : recipe.inputs) {
                ingredient.toNetwork(buffer);
            }

            buffer.writeItem(recipe.output);
            buffer.writeVarInt(wireTier);
            TierActionCodecs.write(buffer, recipe.actions);
        }
    }

}
