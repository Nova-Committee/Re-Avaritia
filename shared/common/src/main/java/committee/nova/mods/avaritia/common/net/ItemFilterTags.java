package committee.nova.mods.avaritia.common.net;

import net.minecraft.nbt.CompoundTag;

public final class ItemFilterTags {
    public static final int ADD = 0;
    public static final int REMOVE = 1;
    public static final int CLEAR = 2;
    public static final int BLACKLIST = 3;
    public static final int WHITELIST = 4;
    private static final String MODE = "Whitelist";

    private ItemFilterTags() {
    }

    public static boolean isWhitelist(CompoundTag filters) {
        return filters != null && filters.contains(MODE);
    }

    public static boolean isItemKey(String key) {
        return key != null && key.indexOf(':') > 0;
    }

    public static boolean accepts(int action, boolean hasItem) {
        return action >= ADD && action <= WHITELIST && (action >= CLEAR || hasItem);
    }

    public static CompoundTag mutate(CompoundTag currentFilters, String key, CompoundTag itemData, int action) {
        CompoundTag filters = currentFilters == null ? new CompoundTag() : currentFilters.copy();
        switch (action) {
            case ADD -> {
                if (isItemKey(key)) {
                    filters.put(key, itemData == null ? new CompoundTag() : itemData.copy());
                }
            }
            case REMOVE -> {
                if (isItemKey(key)) {
                    filters.remove(key);
                }
            }
            case CLEAR -> {
                boolean whitelist = isWhitelist(filters);
                filters = new CompoundTag();
                if (whitelist) {
                    filters.putBoolean(MODE, true);
                }
            }
            case BLACKLIST -> filters.remove(MODE);
            case WHITELIST -> filters.putBoolean(MODE, true);
        }
        return filters;
    }
}
