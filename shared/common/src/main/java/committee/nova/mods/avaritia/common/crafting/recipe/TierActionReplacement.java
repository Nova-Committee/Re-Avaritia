package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.ItemStack;

//? if >=26.1.2 {
/*import net.minecraft.world.item.ItemStackTemplate;

// Item components are not bound yet while data pack recipes are being read.
record TierActionReplacement(ItemStackTemplate value) {
    static final Codec<TierActionReplacement> CODEC = ItemStackTemplate.CODEC
            .xmap(TierActionReplacement::new, TierActionReplacement::value);

    ItemStack create() {
        return value.create();
    }

    boolean valid() {
        return !create().isEmpty();
    }
}
*///?} else {
record TierActionReplacement(ItemStack value) {
    //? if >1.20.1 {
    static final Codec<TierActionReplacement> CODEC = ItemStack.CODEC
            .xmap(TierActionReplacement::new, TierActionReplacement::value)
            .validate(stack -> stack.valid() ? com.mojang.serialization.DataResult.success(stack)
                    : com.mojang.serialization.DataResult.error(() -> "Invalid replacement stack"));
    //?}

    ItemStack create() {
        return value.copy();
    }

    boolean valid() {
        return !value.isEmpty() && value.getCount() <= value.getMaxStackSize();
    }
}
//?}
