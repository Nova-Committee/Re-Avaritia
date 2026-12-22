package committee.nova.mods.avaritia.common.crafting.recipe;

import committee.nova.mods.avaritia.common.tile.CompressorParcel;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.api.common.crafting.RecipeCodecs;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import committee.nova.mods.avaritia.common.item.resources.MatterClusterItem;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
//? if >=26.1.2 {
import net.minecraft.world.item.ItemStackTemplate;
//?}
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
//? if 1.21.11 {
/*import committee.nova.mods.avaritia.api.common.crafting.SimpleRecipeSerializer;
*///?}
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class FullMatterClusterRecipe extends ShapelessTableCraftingRecipe {
    private final String group;
    private final int count;

    public FullMatterClusterRecipe(String group, NonNullList<Ingredient> inputs, int count) {
        //? if 1.21.11 {
        /*super(inputs, new ItemStack(ModItems.full_matter_cluster.get(), count), 1);
        *///?} else {
        super(inputs, new ItemStackTemplate(ModItems.full_matter_cluster.get(), count), 1);
        //?}
        this.group = group;
        this.count = count;
    }

    @Override
    public boolean matches(@NotNull TierInput container, @NotNull Level level) {

        if (!super.matches(container, level)) {
            return false;
        }

        boolean full = false;
        for (int i = 0; i < container.size(); i++) {
            ItemStack stack = container.getItem(i);
            if (CompressorParcel.marked(stack)) return false;
            if (stack.getItem() instanceof MatterClusterItem clusterItem) {

                if (MatterClusterItem.getClusterSize(MatterClusterItem.getClusterItems(stack)) >= 4096) {
                    full = true;
                }
            }
        }
        return full;
    }

    @Override
    public @NotNull String getGroup() {
        return group;
    }


    @Override
    public @NotNull RecipeSerializer<FullMatterClusterRecipe> getSerializer() {
        return ModRecipeSerializers.FULL_MATTER_CLUSTER_SERIALIZER.get();
    }

    public static class Serializer {
        public static final MapCodec<FullMatterClusterRecipe> CODEC = RecordCodecBuilder.mapCodec(builder ->
                builder.group(
                        Codec.STRING.optionalFieldOf("group", "default").forGetter(recipe -> recipe.group),
                        RecipeCodecs.ingredientList(81, false, "Combination recipe")
                                .fieldOf("ingredients")
                                .forGetter(recipe -> recipe.inputs),
                        Codec.INT.optionalFieldOf("count", 1).forGetter(recipe -> recipe.count)
                ).apply(builder, FullMatterClusterRecipe::new)
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, FullMatterClusterRecipe> STREAM_CODEC = StreamCodec.of(
                FullMatterClusterRecipe.Serializer::toNetwork, FullMatterClusterRecipe.Serializer::fromNetwork
        );
        //? if 1.21.11 {
        /*public static final RecipeSerializer<FullMatterClusterRecipe> SERIALIZER = new SimpleRecipeSerializer<>(CODEC, STREAM_CODEC);
        *///?} else {
        public static final RecipeSerializer<FullMatterClusterRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);
        //?}

        private static FullMatterClusterRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            int size = buffer.readVarInt();
            var inputs = NonNullList.<Ingredient>createWithCapacity(size);

            for (int i = 0; i < size; ++i) {
                inputs.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }

            int count = buffer.readInt();

            return new FullMatterClusterRecipe(group, inputs, count);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, FullMatterClusterRecipe recipe) {
            buffer.writeUtf(recipe.group);
            buffer.writeVarInt(recipe.inputs.size());

            for (var ingredient : recipe.inputs) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
            }
            buffer.writeInt(recipe.count);
        }
    }
}
