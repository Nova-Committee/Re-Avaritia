package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;

/** Do not let BlockItem load these slots as arbitrary block entity NBT. */
final class TierCraftInputs {
    private static final String KEY = "AvaritiaCraftingGrid";

    private TierCraftInputs() {}

    static boolean hasContents(ItemStack stack) {
        return stack.getTagElement(KEY) != null;
    }

    static void pack(ItemStack stack, NonNullList<ItemStack> inputs) {
        stack.addTagElement(KEY, ContainerHelper.saveAllItems(new CompoundTag(), inputs));
    }

    static void restore(TierCraftBase table, ItemStack stack) {
        var tag = stack.getTagElement(KEY);
        if (tag == null) return;
        var inputs = NonNullList.withSize(table.tier.size * table.tier.size, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, inputs);
        table.restoreInputs(inputs);
    }
}
