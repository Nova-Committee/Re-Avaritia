package committee.nova.mods.avaritia.common.crafting.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import committee.nova.mods.avaritia.api.util.java.TriFunction;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import lombok.Getter;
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

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 9:16
 * Version: 1.0
 * from <a href="https://github.com/BlakeBr0/ExtendedCrafting/blob/1.20/src/main/java/com/blakebr0/extendedcrafting/crafting/recipe/ShapedTableRecipe.java">...</a>
 */
public class ShapedTableCraftingRecipe implements ITierCraftingRecipe {
    private final ResourceLocation recipeId;
    private final NonNullList<Ingredient> inputs;
    final ItemStack output;
    private final int width;
    private final int height;
    private final int tier;
    private final TierIngredientActions actions;
    @Getter private final boolean compatible;
    private TriFunction<Integer, Integer, ItemStack, ItemStack> transformers;

    public ShapedTableCraftingRecipe(ResourceLocation recipeId, int width, int height, NonNullList<Ingredient> inputs, ItemStack output) {
        this(recipeId, width, height, inputs, output, 0, false);
    }

    public ShapedTableCraftingRecipe(ResourceLocation recipeId, int width, int height,
                                     NonNullList<Ingredient> inputs, ItemStack output,
                                     int tier, boolean compatible) {
        this(recipeId, width, height, inputs, output, tier, compatible, TierIngredientActions.NONE);
    }

    private ShapedTableCraftingRecipe(ResourceLocation recipeId, int width, int height,
                                     NonNullList<Ingredient> inputs, ItemStack output,
                                     int tier, boolean compatible, TierIngredientActions actions) {
        TierActionCodecs.validate(actions, inputs);
        this.actions = actions;
        this.recipeId = recipeId;
        this.inputs = inputs;
        this.output = output;
        this.width = width;
        this.height = height;
        this.tier = TierIngredientActions.checkedTier(tier);
        this.compatible = compatible;
    }

    private static String[] patternFromJson(JsonArray jsonArr) {
        var astring = new String[jsonArr.size()];
        for (int i = 0; i < astring.length; ++i) {
            var s = GsonHelper.convertToString(jsonArr.get(i), "pattern[" + i + "]");

            if (i > 0 && astring[0].length() != s.length()) {
                throw new JsonSyntaxException("Invalid pattern: each row must be the same width");
            }

            astring[i] = s;
        }

        return astring;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull RegistryAccess p_267052_) {
        return this.output;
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
        if (this.tier != 0 && this.tier != this.getTierFromGridSize(inventory))
            return false;
        int size = (int) Math.sqrt(inventory.getSlots());
        for (int i = 0; i <= size - this.width; i++) {
            for (int j = 0; j <= size - this.height; j++) {
                if (this.checkMatch(inventory, i, j, true)) {
                    return true;
                }

                if (this.checkMatch(inventory, i, j, false)) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public boolean matches(@NotNull Container inv, @NotNull Level level) {
        return this.matches(new ContainerItemHandler(inv));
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
        return ModRecipeSerializers.SHAPED_CRAFT_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return ModRecipeTypes.CRAFTING_TABLE_RECIPE.get();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= this.width && height >= this.height;
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull ItemHandler inventory) {
        if (actions.present()) {
            var remaining = ITierCraftingRecipe.super.getRemainingItems(inventory);
            int size = (int) Math.sqrt(inventory.getSlots());
            for (int x = 0; x <= size - width; x++) {
                for (int y = 0; y <= size - height; y++) {
                    boolean mirror = !checkMatch(inventory, x, y, false);
                    if (mirror && !checkMatch(inventory, x, y, true)) continue;
                    actions.shaped(remaining, inventory::getStackInSlot, size, x, y, width, height, mirror);
                    return remaining;
                }
            }
            return remaining;
        }
        if (this.transformers != null) {
            var remaining = NonNullList.withSize(inventory.getSlots(), ItemStack.EMPTY);
            int size = (int) Math.sqrt(inventory.getSlots());

            for (int i = 0; i <= size - this.width; i++) {
                for (int j = 0; j <= size - this.height; j++) {
                    if (this.checkMatch(inventory, i, j, true)) {
                        for (int k = 0; k < this.height; k++) {
                            for (int l = 0; l < this.width; l++) {
                                int index = (this.width - 1 - l) + i + (k + j) * size;
                                var stack = inventory.getStackInSlot(index);

                                remaining.set(index, this.transformers.apply(l, k, stack));
                            }
                        }

                        break;
                    }

                    if (this.checkMatch(inventory, i, j, false)) {
                        for (int k = 0; k < this.height; k++) {
                            for (int l = 0; l < this.width; l++) {
                                int index = l + i + (k + j) * size;
                                var stack = inventory.getStackInSlot(index);

                                remaining.set(index, this.transformers.apply(l, k, stack));
                            }
                        }

                        break;
                    }
                }
            }

            return remaining;
        }
        return ITierCraftingRecipe.super.getRemainingItems(inventory);
    }

    @Override
    public int getTier() {
        if (this.tier > 0) return this.tier;

        return this.width < 4 && this.height < 4 ? 1
                : this.width < 6 && this.height < 6 ? 2
                : this.width < 8 && this.height < 8 ? 3
                : 4;
    }

    @Override
    public boolean hasRequiredTier() {
        return this.tier > 0;
    }

    private int getTierFromGridSize(ItemHandler inv) {
        int size = inv.getSlots();
        return size < 10 ? 1
                : size < 26 ? 2
                : size < 50 ? 3
                : 4;
    }

    private boolean checkMatch(ItemHandler inventory, int x, int y, boolean mirror) {
        int size = (int) Math.sqrt(inventory.getSlots());
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                int k = i - x;
                int l = j - y;
                var ingredient = Ingredient.EMPTY;

                if (k >= 0 && l >= 0 && k < this.width && l < this.height) {
                    if (mirror) {
                        ingredient = this.inputs.get(this.width - k - 1 + l * this.width);
                    } else {
                        ingredient = this.inputs.get(k + l * this.width);
                    }
                }

                if (!ingredient.test(inventory.getStackInSlot(i + j * size))) {
                    return false;
                }
            }
        }

        return true;
    }

    public void setTransformers(TriFunction<Integer, Integer, ItemStack, ItemStack> transformers) {
        this.transformers = transformers;
    }

    public static class Serializer implements RecipeSerializer<ShapedTableCraftingRecipe> {
        @Override
        public @NotNull ShapedTableCraftingRecipe fromJson(@NotNull ResourceLocation recipeId, @NotNull JsonObject json) {
            var map = ShapedRecipe.keyFromJson(GsonHelper.getAsJsonObject(json, "key"));
            var pattern = ShapedTableCraftingRecipe.patternFromJson(GsonHelper.getAsJsonArray(json, "pattern"));
            int width = pattern[0].length();
            int height = pattern.length;
            var inputs = ShapedRecipe.dissolvePattern(pattern, map, width, height);
            var output = RecipeIngredients.resultFromJson(GsonHelper.getAsJsonObject(json, "result"));
            var compatible = GsonHelper.getAsBoolean(json, "compatible", false);
            int tier = TierActionCodecs.tier(json);
            long size = tier * 2L + 1;

            if (tier != 0 && (width > size || height > size))
                throw new JsonSyntaxException("The pattern size is larger than the specified tier can support");

            return new ShapedTableCraftingRecipe(recipeId, width, height, inputs, output, tier, compatible, TierActionCodecs.parse(json));
        }

        @Override
        public ShapedTableCraftingRecipe fromNetwork(@NotNull ResourceLocation recipeId, FriendlyByteBuf buffer) {
            int width = buffer.readVarInt();
            int height = buffer.readVarInt();
            var inputs = NonNullList.withSize(width * height, Ingredient.EMPTY);

            inputs.replaceAll(ignored -> Ingredient.fromNetwork(buffer));

            var output = buffer.readItem();
            var tier = buffer.readVarInt();
            var compatible = buffer.readBoolean();
            var actions = TierActionCodecs.read(buffer, tier);
            if (tier < 0) tier = ~tier;
            return new ShapedTableCraftingRecipe(recipeId, width, height, inputs, output, tier, compatible, actions);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, ShapedTableCraftingRecipe recipe) {
            int wireTier = recipe.actions.wireTier(recipe.tier);
            TierActionCodecs.validate(recipe.actions, recipe.inputs);
            buffer.writeVarInt(recipe.width);
            buffer.writeVarInt(recipe.height);

            for (var ingredient : recipe.inputs) {
                ingredient.toNetwork(buffer);
            }

            buffer.writeItem(recipe.output);
            buffer.writeVarInt(wireTier);
            buffer.writeBoolean(recipe.compatible);
            TierActionCodecs.write(buffer, recipe.actions);
        }
    }

}
