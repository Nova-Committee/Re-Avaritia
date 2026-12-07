package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.api.iface.IFilterItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class ToolFilterStorage {
    private ToolFilterStorage() {
    }

    public static CompoundTag read(ItemStack tool) {
        return root(tool).getCompoundOrEmpty("filters");
    }

    public static boolean apply(ItemStack tool, ItemStack filter, int action) {
        if (!(tool.getItem() instanceof IFilterItem) || !ItemFilterTags.accepts(action, !filter.isEmpty())) {
            return false;
        }
        CompoundTag root = root(tool);
        CompoundTag current = root.getCompoundOrEmpty("filters");
        String key = action < ItemFilterTags.CLEAR ? BuiltInRegistries.ITEM.getKey(filter.getItem()).toString() : null;
        CompoundTag data = action == ItemFilterTags.ADD ? C2SItemFilterPack.encodeFilter(filter.copyWithCount(1)) : null;
        CompoundTag updated = ItemFilterTags.mutate(current, key, data, action);
        if (current.equals(updated)) {
            return false;
        }
        root.put("filters", updated);
        tool.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return true;
    }

    private static CompoundTag root(ItemStack tool) {
        return tool.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
}
