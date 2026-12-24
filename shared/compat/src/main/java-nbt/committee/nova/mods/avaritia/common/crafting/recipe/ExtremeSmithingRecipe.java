package committee.nova.mods.avaritia.common.crafting.recipe;

import com.google.gson.JsonObject;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2024/12/20 12:52
 * @Description:
 */
public class ExtremeSmithingRecipe implements SmithingRecipe {
    private final ResourceLocation id;
    public final Ingredient template;
    public final Ingredient base;
    private final List<Ingredient> additions;
    private final Optional<Potion> potion;
    public final ItemStack result;

    public ExtremeSmithingRecipe(ResourceLocation pId, Ingredient pTemplate, Ingredient pBase, Ingredient additions, ItemStack pResult) {
        this(pId, pTemplate, pBase, java.util.Collections.nCopies(3, additions), pResult);
    }

    public ExtremeSmithingRecipe(ResourceLocation pId, Ingredient pTemplate, Ingredient pBase, List<Ingredient> additions, ItemStack pResult) {
        this(pId, pTemplate, pBase, additions, pResult, Optional.empty());
    }

    private ExtremeSmithingRecipe(ResourceLocation pId, Ingredient pTemplate, Ingredient pBase, List<Ingredient> additions, ItemStack pResult,
                                  Optional<Potion> potion) {
        this.potion = potion;
        if (additions.size() != 3) throw new IllegalArgumentException("Expected three smithing additions");
        this.id = pId;
        this.template = pTemplate;
        this.base = pBase;
        this.additions = List.copyOf(additions);
        this.result = pResult;
    }

    public List<Ingredient> getAdditionIngredients() {
        return additions;
    }

    /** The optional potion constraint belongs to the first declaration, regardless of physical slot. */
    public ItemStack potionAddition() {
        return potion.map(value -> PotionUtils.setPotion(new ItemStack(Items.POTION), value)).orElse(ItemStack.EMPTY);
    }

    private boolean accepts(int index, ItemStack stack) {
        if (!additions.get(index).test(stack)) return false;
        if (index != 0 || potion.isEmpty()) return true;
        return stack.is(Items.POTION) && PotionUtils.getPotion(stack) == potion.get()
                && PotionUtils.getCustomEffects(stack).isEmpty();
    }

    @Override
    public boolean matches(Container pContainer, @NotNull Level pLevel) {
        return this.template.test(pContainer.getItem(0)) && this.base.test(pContainer.getItem(1))
                && IngredientAssignment.matches(List.of(0, 1, 2),
                        List.of(pContainer.getItem(2), pContainer.getItem(3), pContainer.getItem(4)), this::accepts);
    }

    @Override
    public @NotNull ItemStack assemble(Container pContainer, @NotNull RegistryAccess pRegistryAccess) {
        ItemStack itemstack = this.result.copy();
        CompoundTag compoundtag = pContainer.getItem(1).getTag();
        if (compoundtag != null) {
            itemstack.setTag(compoundtag.copy());
        }

        return itemstack;
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull RegistryAccess pRegistryAccess) {
        return this.result;
    }

    @Override
    public boolean isTemplateIngredient(@NotNull ItemStack pStack) {
        return this.template.test(pStack);
    }

    @Override
    public boolean isBaseIngredient(@NotNull ItemStack pStack) {
        return this.base.test(pStack);
    }

    @Override
    public boolean isAdditionIngredient(@NotNull ItemStack pStack) {
        return accepts(0, pStack) || accepts(1, pStack) || accepts(2, pStack);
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
    public @NotNull ResourceLocation getId() {
        return this.id;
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
        //? if forge {
        /*return getIngredients().stream().anyMatch(net.minecraftforge.common.ForgeHooks::hasNoElements);
        *///?} else {
        return getIngredients().stream().anyMatch(ingredient -> ingredient.getItems().length == 0);
        //?}
    }

    public static class Serializer implements RecipeSerializer<ExtremeSmithingRecipe> {
        @Override
        public @NotNull ExtremeSmithingRecipe fromJson(@NotNull ResourceLocation pRecipeId, @NotNull JsonObject pSerializedRecipe) {
            Ingredient ingredient = Ingredient.fromJson(GsonHelper.getNonNull(pSerializedRecipe, "template"));
            Ingredient ingredient1 = Ingredient.fromJson(GsonHelper.getNonNull(pSerializedRecipe, "base"));
            var addition = GsonHelper.getNonNull(pSerializedRecipe, "addition");
            List<Ingredient> requirements;
            if (addition.isJsonArray() && addition.getAsJsonArray().size() == 3) {
                var slots = addition.getAsJsonArray();
                requirements = List.of(Ingredient.fromJson(slots.get(0)), Ingredient.fromJson(slots.get(1)),
                        Ingredient.fromJson(slots.get(2)));
            } else {
                requirements = java.util.Collections.nCopies(3, Ingredient.fromJson(addition));
            }
            //? if forge {
            /*ItemStack itemstack = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(pSerializedRecipe, "result"));
            *///?} else {
            ItemStack itemstack = RecipeIngredients.resultFromJson(GsonHelper.getAsJsonObject(pSerializedRecipe, "result"));
            //?}
            Optional<Potion> potion = Optional.empty();
            if (pSerializedRecipe.has("potion")) {
                ResourceLocation key = new ResourceLocation(GsonHelper.getAsString(pSerializedRecipe, "potion"));
                potion = BuiltInRegistries.POTION.getOptional(key);
                if (potion.isEmpty()) throw new com.google.gson.JsonSyntaxException("Unknown potion: " + key);
            }
            return new ExtremeSmithingRecipe(pRecipeId, ingredient, ingredient1, requirements, itemstack, potion);
        }

        @Override
        public ExtremeSmithingRecipe fromNetwork(@NotNull ResourceLocation pRecipeId, @NotNull FriendlyByteBuf pBuffer) {
            Ingredient ingredient = Ingredient.fromNetwork(pBuffer);
            Ingredient ingredient1 = Ingredient.fromNetwork(pBuffer);
            var requirements = List.of(Ingredient.fromNetwork(pBuffer), Ingredient.fromNetwork(pBuffer),
                    Ingredient.fromNetwork(pBuffer));
            ItemStack itemstack = pBuffer.readItem();
            return new ExtremeSmithingRecipe(pRecipeId, ingredient, ingredient1, requirements, itemstack,
                    pBuffer.readOptional(buf -> buf.readById(BuiltInRegistries.POTION)));
        }

        @Override
        public void toNetwork(@NotNull FriendlyByteBuf pBuffer, ExtremeSmithingRecipe pRecipe) {
            pRecipe.template.toNetwork(pBuffer);
            pRecipe.base.toNetwork(pBuffer);
            pRecipe.additions.forEach(ingredient -> ingredient.toNetwork(pBuffer));
            pBuffer.writeItem(pRecipe.result);
            pBuffer.writeOptional(pRecipe.potion, (buf, value) -> buf.writeId(BuiltInRegistries.POTION, value));
        }
    }
}
