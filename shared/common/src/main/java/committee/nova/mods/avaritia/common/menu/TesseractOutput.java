package committee.nova.mods.avaritia.common.menu;

import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Deliver an already settled batch without ever creating an oversized item entity. */
final class TesseractOutput {
    private TesseractOutput() {}

    static void distribute(ItemStack template, int count, Consumer<ItemStack> destination) {
        // The destination may mutate its stack. Keep the recipe's components and count intact.
        split(count, template.getMaxStackSize(), size -> destination.accept(template.copyWithCount(size)));
    }

    static void split(int remaining, int limit, IntConsumer destination) {
        if (limit <= 0) throw new IllegalArgumentException("Invalid stack limit " + limit);
        while (remaining > 0) {
            int size = Math.min(remaining, limit);
            destination.accept(size);
            remaining -= size;
        }
    }
}
