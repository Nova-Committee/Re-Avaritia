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
        return !stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).equals(ItemContainerContents.EMPTY);
    }

    static void pack(ItemStack stack, NonNullList<ItemStack> inputs, TierCraftFeed feed) {
        if (feed.configured()) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.put(TierCraftFeed.KEY, feed.save()));
        }
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inputs));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    static void restore(TierCraftBase table, ItemContainerContents contents, CustomData data) {
        if (data != null && data.copyTag().get(TierCraftFeed.KEY) instanceof CompoundTag settings) {
            table.feed.load(settings);
        }
        var inputs = NonNullList.withSize(table.tier.size * table.tier.size, ItemStack.EMPTY);
        contents.copyInto(inputs);
        table.restoreInputs(inputs);
    }
}
