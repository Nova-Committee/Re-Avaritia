package committee.nova.mods.avaritia.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.text.DecimalFormat;
import java.util.HashMap;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2024/11/21 12:49
 * @Description:
 */
public class StorageUtils {
    public static final class Action {
        public static final int LEFT_CLICK_DUMMY_SLOT = 0;
        public static final int Right_CLICK_DUMMY_SLOT = 1;
        public static final int LEFT_SHIFT_DUMMY_SLOT = 2;
        public static final int Right_SHIFT_DUMMY_SLOT = 3;
        public static final int THROW_ONE = 4;
        public static final int THROW_STICK = 5;
        public static final int LEFT_DRAG = 6;
        public static final int RIGHT_DRAG = 7;
        public static final int CLONE = 8;
        public static final int DRAG_CLONE = 9;
    }

    public static class ViewType {
        public static final byte ALL = 0;
        public static final byte Items = 1;
        public static final byte Fluids = 2;
    }

    public static final String UUID_REGEX = "^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$";
    // Owner paths are written by UUID.toString(), including non-RFC player IDs.
    public static final String OWNER_DIRECTORY_REGEX = "^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$";
    public static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat(",###");
    private static final HashMap<Item, String> ITEM_ID_MAP = new HashMap<>();
    private static final HashMap<String, Item> ID_ITEM_MAP = new HashMap<>();
    private static final HashMap<Fluid, String> FLUID_ID_MAP = new HashMap<>();
    private static final HashMap<String, Fluid> ID_FLUID_MAP = new HashMap<>();


    // A lenient decoder can drop an entire map. Check newly discovered files before publishing them.
    public static boolean preservesStorage(CompoundTag source, CompoundTag encoded) {
        if (!source.contains("items")) return false;
        for (String key : source.getAllKeys()) {
            // Old unversioned channels may write an empty generation. Saving omits that default.
            if (key.equals("generation") && !encoded.contains(key) && StringTag.valueOf("").equals(source.get(key))) continue;
            if (!source.get(key).equals(encoded.get(key))) return false;
        }
        return true;
    }

    // Legacy chests upgrade item keys and tags, so their serialized form can change.
    public static boolean preservesChestEntries(CompoundTag source, int loaded) {
        if (source.get("items") instanceof ListTag items) {
            if (source.size() != 1 || items.size() != loaded) return false;
            for (Tag entry : items) {
                if (!(entry instanceof CompoundTag item) || !item.contains("realCount", Tag.TAG_LONG)) return false;
            }
            return true;
        }
        if (!(source.get("items") instanceof CompoundTag items) || items.size() != loaded) return false;
        for (String key : items.getAllKeys()) {
            if (!items.contains(key, Tag.TAG_LONG)) return false;
        }
        if (!source.contains("nbtData")) return source.size() == 1;
        if (source.size() != 2 || !(source.get("nbtData") instanceof CompoundTag tags)) return false;
        for (String key : tags.getAllKeys()) {
            if (!items.contains(key) || !(tags.get(key) instanceof CompoundTag)) return false;
        }
        return true;
    }

    public static String getItemId(ItemStack item) {
        return getItemId(item.getItem());
    }

    public static String getItemId(Item item) {
        if (ITEM_ID_MAP.containsKey(item)) return ITEM_ID_MAP.get(item);
        else {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            ITEM_ID_MAP.put(item, id);
            ID_ITEM_MAP.put(id, item);
            return id;
        }
    }

    public static Item getItem(String id) {
        if (ID_ITEM_MAP.containsKey(id)) return ID_ITEM_MAP.get(id);
        else {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(id));
            if (item == null || item.equals(Items.AIR)) return Items.AIR;
            ID_ITEM_MAP.put(id, item);
            ITEM_ID_MAP.put(item, id);
            return item;
        }
    }

    public static String getFluidId(Fluid fluid) {
        if (FLUID_ID_MAP.containsKey(fluid)) return FLUID_ID_MAP.get(fluid);
        else {
            String id = BuiltInRegistries.FLUID.getKey(fluid).toString();
            FLUID_ID_MAP.put(fluid, id);
            ID_FLUID_MAP.put(id, fluid);
            return id;
        }
    }

    public static Fluid getFluid(String id) {
        if (ID_FLUID_MAP.containsKey(id)) return ID_FLUID_MAP.get(id);
        else {
            Fluid fluid = BuiltInRegistries.FLUID.get(ResourceLocation.tryParse(id));
            if (fluid == null) return Fluids.EMPTY;
            ID_FLUID_MAP.put(id, fluid);
            FLUID_ID_MAP.put(fluid, id);
            return fluid;
        }
    }
}
