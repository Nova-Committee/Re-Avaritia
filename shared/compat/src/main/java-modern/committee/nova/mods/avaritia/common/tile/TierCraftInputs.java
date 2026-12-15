package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Only input slots travel. The item component preserves holes and each stack's component patch. */
final class TierCraftInputs {
    private TierCraftInputs() {}

    static boolean hasContents(ItemStack stack) {
        return !stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).equals(ItemContainerContents.EMPTY);
    }

    static void pack(ItemStack stack, NonNullList<ItemStack> inputs) {
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inputs));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    static void restore(TierCraftBase table, ItemContainerContents contents) {
        var inputs = NonNullList.withSize(table.tier.size * table.tier.size, ItemStack.EMPTY);
        contents.copyInto(inputs);
        table.restoreInputs(inputs);
    }
}
