package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.api.iface.IFilterItem;
import committee.nova.mods.avaritia.init.registry.ModDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class ToolFilterStorage {
    private ToolFilterStorage() {
    }

    public static CompoundTag read(ItemStack tool) {
        return tool.getOrDefault(ModDataComponents.TOOL_FILTERS.get(), new CompoundTag());
    }

    public static boolean apply(ItemStack tool, ItemStack filter, int action) {
        if (!(tool.getItem() instanceof IFilterItem) || !ItemFilterTags.accepts(action, !filter.isEmpty())) {
            return false;
        }
        CompoundTag current = read(tool);
        String key = action < ItemFilterTags.CLEAR ? BuiltInRegistries.ITEM.getKey(filter.getItem()).toString() : null;
        CompoundTag data = action == ItemFilterTags.ADD
                ? filter.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag() : null;
        CompoundTag updated = ItemFilterTags.mutate(current, key, data, action);
        if (current.equals(updated)) {
            return false;
        }
        tool.set(ModDataComponents.TOOL_FILTERS.get(), updated);
        return true;
    }
}
