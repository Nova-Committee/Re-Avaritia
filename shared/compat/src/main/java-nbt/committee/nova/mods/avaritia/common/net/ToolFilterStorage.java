package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.api.iface.IFilterItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class ToolFilterStorage {
    private ToolFilterStorage() {
    }

    public static CompoundTag read(ItemStack tool) {
        CompoundTag tag = tool.getTag();
        return tag == null ? new CompoundTag() : tag.getCompound("filters");
    }

    public static boolean apply(ItemStack tool, ItemStack filter, int action) {
        if (!(tool.getItem() instanceof IFilterItem) || !ItemFilterTags.accepts(action, !filter.isEmpty())) {
            return false;
        }
        CompoundTag current = read(tool);
        String key = action < ItemFilterTags.CLEAR ? BuiltInRegistries.ITEM.getKey(filter.getItem()).toString() : null;
        CompoundTag data = action == ItemFilterTags.ADD ? filter.copyWithCount(1).save(new CompoundTag()) : null;
        CompoundTag updated = ItemFilterTags.mutate(current, key, data, action);
        if (current.equals(updated)) {
            return false;
        }
        tool.getOrCreateTag().put("filters", updated);
        return true;
    }
}
