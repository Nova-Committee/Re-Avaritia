package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
//? if neoforge {
import committee.nova.mods.avaritia.api.common.crafting.RecipeCodecs;
//?}
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/2 17:40
 * Version: 1.0
 */
public class CompressorRecipe implements ICompressorRecipe {
    private final Ingredient input;
    private final ItemStackTemplate result;
    private final int inputCount;
    private final int timeCost;

    public CompressorRecipe(Ingredient input, ItemStack result, int inputCount, int timeCost) {
        this(input, ItemStackTemplate.fromNonEmptyStack(result), inputCount, timeCost);
    }

    public CompressorRecipe(Ingredient input, ItemStackTemplate result, int inputCount, int timeCost) {
        this.input = input;
        this.result = result;
        this.inputCount = inputCount;
        this.timeCost = timeCost;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    public @NotNull ItemStack getResultItem() {
        return this.result.create();
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return this.result.create();
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        //? if fabric {
        /*NonNullList<Ingredient> ingredients = NonNullList.createWithCapacity(1);
        ingredients.add(this.input);
        return ingredients;
        *///?} else {
        return NonNullList.copyOf(List.of(this.input));
        //?}
    }

    @Override
    public @NotNull Ingredient getInput() {
        return this.input;
    }

    @Override
    public int getTimeCost() {
        //? if fabric {
        /*return this.timeCost;
        *///?} else {
        return timeCost;
        //?}
    }

    @Override
    //? if fabric {
    /*public @NotNull RecipeSerializer<? extends ICompressorRecipe> getSerializer() {
        return (RecipeSerializer<CompressorRecipe>) ModRecipeSerializers.COMPRESSOR_SERIALIZER.get();
    *///?} else {
    public @NotNull RecipeSerializer<CompressorRecipe> getSerializer() {
        return ModRecipeSerializers.COMPRESSOR_SERIALIZER.get();
    //?}
    }

    @Override
    //? if fabric {
    /*public @NotNull RecipeType<? extends ICompressorRecipe> getType() {
    *///?} else {
    public @NotNull RecipeType<ICompressorRecipe> getType() {
    //?}
        return ModRecipeTypes.COMPRESSOR_RECIPE.get();
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input) {
        return this.result.create();
    }
    @Override
    public boolean matches(@NotNull CraftingInput inv, @NotNull Level level) {
        if (inv.size() != 1) return false;
        var craftInput = inv.getItem(0);
        if (craftInput.isEmpty()) return false;  // 明确检查空物品
        return this.input.test(craftInput);
    }

    @Override
    public int getInputCount() {
        return this.inputCount;
    }

    @Override
    public @NotNull List<RecipeDisplay> display() {
        ItemStack result = this.result.create();
        if (result.isEmpty()) {
            return List.of();
        }
        return List.of(new FurnaceRecipeDisplay(
                this.input.display(),
                SlotDisplay.Empty.INSTANCE,
                new SlotDisplay.ItemStackSlotDisplay(this.result),
                new SlotDisplay.ItemSlotDisplay(ModBlocks.neutron_compressor.get().asItem()),
                this.timeCost,
                0.0F
        ));
    }

    public static class Serializer {
        public static final MapCodec<CompressorRecipe> CODEC = RecordCodecBuilder.mapCodec(builder ->
                builder.group(
                        RecipeCodecs.LEGACY_INGREDIENT
                                .fieldOf("ingredient").forGetter(recipe -> recipe.input),
                        RecipeCodecs.LEGACY_ITEM_STACK_TEMPLATE.fieldOf("result").forGetter(recipe -> recipe.result),
                        Codec.INT.optionalFieldOf("inputCount", 1000).forGetter(recipe -> recipe.inputCount),
                        Codec.INT.fieldOf("timeCost").forGetter(recipe -> recipe.timeCost)
                ).apply(builder, CompressorRecipe::new)
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, CompressorRecipe> STREAM_CODEC = StreamCodec.of(
                CompressorRecipe.Serializer::toNetwork, CompressorRecipe.Serializer::fromNetwork
        );
        public static final RecipeSerializer<CompressorRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

        private static CompressorRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            var ingredient = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            var output = ItemStackTemplate.STREAM_CODEC.decode(buffer);
            int inputCount = buffer.readVarInt();
            int timeCost = buffer.readVarInt();

            return new CompressorRecipe(ingredient, output, inputCount, timeCost);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, CompressorRecipe recipe) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input);
            ItemStackTemplate.STREAM_CODEC.encode(buffer, recipe.result);
            buffer.writeVarInt(recipe.inputCount);
            buffer.writeVarInt(recipe.timeCost);
        }
    }
}
