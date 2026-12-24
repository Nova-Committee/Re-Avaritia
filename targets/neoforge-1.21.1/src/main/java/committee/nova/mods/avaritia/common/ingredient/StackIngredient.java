package committee.nova.mods.avaritia.common.ingredient;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.init.registry.ModDataComponents;
import committee.nova.mods.avaritia.init.registry.ModIngredients;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import org.jetbrains.annotations.NotNull;

import java.util.stream.Stream;

/**
 * RawValue
 *
 * @author cnlimiter
 * @version 1.0
 * @description
 * @date 2024/6/16 下午2:02
 */
public record StackIngredient(ItemStack item) implements ICustomIngredient {
    public static final MapCodec<StackIngredient> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ItemStack.STRICT_CODEC.fieldOf("item").forGetter(StackIngredient::item)
    ).apply(instance, StackIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StackIngredient> STREAM_CODEC = ItemStack.STREAM_CODEC.map(StackIngredient::new, StackIngredient::item);
    @Override
    public boolean test(@NotNull ItemStack stack) {
        if (!ItemStack.isSameItem(stack, this.item)) return false;
        var required = item.get(ModDataComponents.SINGULARITY_ID);
        return required == null || required.equals(stack.get(ModDataComponents.SINGULARITY_ID));
    }

    @Override
    public @NotNull Stream<ItemStack> getItems() {
        return Stream.of(this.item);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public @NotNull IngredientType<?> getType() {
        return ModIngredients.STACK_ITEM.get();
    }
}
