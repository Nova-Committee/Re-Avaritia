package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;

/** Only input slots travel. The item component preserves holes and each stack's component patch. */
final class TierCraftInputs {
    private TierCraftInputs() {}

    static boolean hasContents(ItemStack stack) {
        if (!stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).equals(ItemContainerContents.EMPTY)) return true;
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(TierCraftFeed.KEY);
    }

    static void pack(ItemStack stack, NonNullList<ItemStack> inputs, TierCraftFeed feed) {
        if (feed.unlocked()) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.put(TierCraftFeed.KEY, feed.save()));
        }
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inputs));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    static void restore(TierCraftBase table, ItemContainerContents contents, CustomData data) {
        var inputs = NonNullList.withSize(table.tier.size * table.tier.size, ItemStack.EMPTY);
        contents.copyInto(inputs);
        table.restoreInputs(inputs, data != null && data.copyTag().get(TierCraftFeed.KEY) instanceof CompoundTag settings ? settings : null);
    }
}
