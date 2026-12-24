package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.common.crafting.RecipeCodecs;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModRecipeSerializers;
import committee.nova.mods.avaritia.util.SingularityTemplates;
import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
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
import net.neoforged.neoforge.common.util.RecipeMatcher;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class InfinityCatalystCraftRecipe extends ShapelessTableCraftingRecipe {
    private static final Object2BooleanOpenHashMap<InfinityCatalystCraftRecipe> INGREDIENTS_LOADED = new Object2BooleanOpenHashMap<>();
    private final String group;
    private final int count;
    // 存储原始输入配料（用于非默认组）
    private final NonNullList<Ingredient> originalInputs;

    public InfinityCatalystCraftRecipe(String pGroup, NonNullList<Ingredient> inputs, int count) {
        //? if 1.21.11 {
        /*super(NonNullList.create(), new ItemStack(ModItems.infinity_catalyst.get(), count), 4);
        *///?} else {
        super(NonNullList.create(), new ItemStackTemplate(ModItems.infinity_catalyst.get(), count), 4);
        //?}
        this.group = pGroup;
        this.count = count;
        this.originalInputs = inputs;
    }

    public static void invalidate() {
        INGREDIENTS_LOADED.clear();
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        if (!INGREDIENTS_LOADED.getOrDefault(this, false)) {
            super.getIngredients().clear();
            if ("default".equals(group)) {
                super.getIngredients().addAll(originalInputs);
                SingularityTemplates.get(singularity -> singularity.hasIngredient()).stream().map(ItemStack::copy)
                        .map(Const::getStackIngredient)
                        .forEach(super.getIngredients()::add);
            } else {
                super.getIngredients().addAll(originalInputs);
            }

            INGREDIENTS_LOADED.put(this, true);
        }
        return super.getIngredients();
    }

    @Override
    public @NotNull String getGroup() {
        return this.group;
    }

    @Override
    public boolean matches(@NotNull TierInput input, @NotNull Level level) {
        if (input.tier() < getTier()) return false;
        // 如果是默认组，需要特殊处理（包含所有奇点）
        if ("default".equals(group)) {
            return matchesSingularityRecipe(input);
        } else {
            // 对于非默认组，使用标准的无形合成匹配
            return matchesStandardRecipe(input);
        }
    }

    /**
     * 处理默认组的奇点匹配逻辑
     * 要求玩家必须放置所有已注册的奇点（每个奇点只能使用一次），
     * 以及 originalInputs 中的物品
     */
    private boolean matchesSingularityRecipe(@NotNull TierInput input) {
        var templates = SingularityTemplates.get(singularity -> singularity.hasIngredient());
        int singularityCount = templates.size();
        if (singularityCount == 0 || !SingularityTemplates.hasExactCount(input.size(), input::getItem,
                singularityCount + originalInputs.size())) {
            return false;
        }
        boolean[] found = new boolean[singularityCount];

        // 检查每个输入物品：要么匹配奇点，要么匹配 originalInputs
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            boolean matched = false;

            // 首先检查是否与某个奇点匹配
            for (int i = 0; i < singularityCount; i++) {
                ItemStack singularityStack = templates.get(i);
                if (ItemStack.isSameItemSameComponents(stack, singularityStack)) {
                    // 确保每个奇点只能使用一次
                    if (!found[i]) {
                        found[i] = true;
                        matched = true;
                        break;
                    }
                }
            }

            // 如果没有匹配奇点，检查是否匹配 originalInputs
            if (!matched) {
                for (Ingredient ingredient : this.originalInputs) {
                    if (ingredient.test(stack)) {
                        matched = true;
                        break;
                    }
                }
            }

            // 如果有物品既不匹配奇点也不匹配 originalInputs，返回false
            if (!matched) {
                return false;
            }
        }

        // 验证所有奇点都被放置
        for (boolean b : found) {
            if (!b) return false;
        }

        return true;
    }

    /**
     * 处理非默认组的标准无形合成匹配逻辑
     */
    private boolean matchesStandardRecipe(@NotNull TierInput input) {
        List<ItemStack> inputs = new ArrayList<>();
        int matched = 0;

        // 收集容器中的所有非空物品
        for (int i = 0; i < input.size(); i++) {
            var stack = input.getItem(i);
            if (!stack.isEmpty()) {
                inputs.add(stack);
                matched++;
            }
        }

        // 使用RecipeMatcher进行标准匹配
        return matched == this.originalInputs.size() &&
                RecipeMatcher.findMatches(inputs, this.originalInputs) != null;
    }

    @Override
    public @NotNull RecipeSerializer<InfinityCatalystCraftRecipe> getSerializer() {
        return ModRecipeSerializers.INFINITY_CATALYST_CRAFT_SERIALIZER.get();
    }

    public static class Serializer {
        public static final MapCodec<InfinityCatalystCraftRecipe> CODEC = RecordCodecBuilder.mapCodec(builder ->
                builder.group(
                        Codec.STRING.optionalFieldOf("group", "default").forGetter(recipe -> recipe.group),
                        RecipeCodecs.ingredientList(81, false, "Combination recipe")
                                .fieldOf("ingredients")
                                .forGetter(recipe -> recipe.originalInputs),
                        Codec.INT.optionalFieldOf("count", 1).forGetter(recipe -> recipe.count)
                ).apply(builder, InfinityCatalystCraftRecipe::new)
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, InfinityCatalystCraftRecipe> STREAM_CODEC = StreamCodec.of(
                InfinityCatalystCraftRecipe.Serializer::toNetwork, InfinityCatalystCraftRecipe.Serializer::fromNetwork
        );
        //? if 1.21.11 {
        /*public static final RecipeSerializer<InfinityCatalystCraftRecipe> SERIALIZER = new SimpleRecipeSerializer<>(CODEC, STREAM_CODEC);
        *///?} else {
        public static final RecipeSerializer<InfinityCatalystCraftRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);
        //?}

        private static InfinityCatalystCraftRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            int size = buffer.readVarInt();
            var inputs = NonNullList.<Ingredient>createWithCapacity(size);

            for (int i = 0; i < size; ++i) {
                inputs.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }
            int count = buffer.readInt();
            return new InfinityCatalystCraftRecipe(group, inputs, count);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, InfinityCatalystCraftRecipe recipe) {
            buffer.writeUtf(recipe.group);
            buffer.writeVarInt(recipe.originalInputs.size());
            for (var ingredient : recipe.originalInputs) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
            }
            buffer.writeInt(recipe.count);
        }
    }
}
