package committee.nova.mods.avaritia.common.container;

import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.util.SortUtils;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.StorageUtils.ViewType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import committee.nova.mods.avaritia.core.io.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2025/2/28 03:26
 * @Description:
 */
public class DummyChannelContainer extends SimpleContainer {
    public final ArrayList<String[]> sortedObject = new ArrayList<>();
    public final ArrayList<String[]> viewingObject = new ArrayList<>();
    public final HashMap<Integer, FluidStack> fluidStacks = new HashMap<>();
    public final ArrayList<String> formatCount = new ArrayList<>();
    private final TesseractMenu menu;
    protected ArrayList<String> sortedItems = new ArrayList<>();
    protected ArrayList<String> sortedFluids = new ArrayList<>();
    protected ArrayList<String> sortedEnergies = new ArrayList<>();
    private double scrollTo = 0.0D;

    public DummyChannelContainer(TesseractMenu menu) {
        super(99);
        this.menu = menu;
    }

    public void onChangeViewType() {
        sortedObject.clear();
        switch (this.menu.viewType) {
            case ViewType.ALL -> {
                sortedItems.forEach(s -> sortedObject.add(new String[]{"item", s}));
                sortedFluids.forEach(s -> sortedObject.add(new String[]{"fluid", s}));
                sortedEnergies.forEach(s -> sortedObject.add(new String[]{"energy", s}));
            }
            case ViewType.Items -> sortedItems.forEach(s -> sortedObject.add(new String[]{"item", s}));
            case ViewType.Fluids -> {
                sortedFluids.forEach(s -> sortedObject.add(new String[]{"fluid", s}));
                sortedEnergies.forEach(s -> sortedObject.add(new String[]{"energy", s}));
            }
        }
        scrollOffset(0);
    }

    public void onScrollTo(double scrollTo) {
        this.scrollTo = scrollTo;
        scrollOffset(0);
    }

    public double getScrollOn() {
        return scrollTo;
    }

    public void scrollOffset(int offset) {
        if (sortedObject.size() <= (this.menu.craftingMode ? 77 : 99)) {
            viewingObject.clear();
            viewingObject.addAll(sortedObject);
        } else {
            int i = (int) Math.ceil(sortedObject.size() / 11.0D);
            i -= this.menu.craftingMode ? 7 : 9;
            int j = Math.round(i * (float) scrollTo);
            if (offset != 0) {
                j += offset;
                j = Math.max(0, Math.min(i, j));
                scrollTo = (double) j / (double) i;
            }
            viewingObject.clear();
            viewingObject.addAll(sortedObject.subList(j * 11, Math.min(sortedObject.size(), j * 11 + (this.menu.craftingMode ? 77 : 99))));
        }
        updateDummySlots(true);
    }

    public double onMouseScrolled(boolean isUp) {
        if (isUp) scrollOffset(-1);
        else scrollOffset(1);
        return scrollTo;
    }

    public void onFilterChanged() {
        // Reset before rebuilding so scrollOffset never projects a page of the old results.
        scrollTo = 0.0D;
        refreshContainer(true);
    }

    public void refreshContainer(boolean fullUpdate) {
        if (!this.menu.level.isClientSide()) return;
        if ((fullUpdate || this.menu.sortType >= 6) && !this.menu.LShifting) {
            sortedItems = new ArrayList<>(this.menu.channel.storageItems.keySet());
            sortedFluids = new ArrayList<>(this.menu.channel.storageFluids.keySet());
            // Custom energy keys count toward capacity but have no item icon or FE action.
            sortedEnergies.clear();
            if (this.menu.channel.getRealFEAmount() > 0) sortedEnergies.add("avaritia:forge_energy");
            String filter = this.menu.filter.toLowerCase(Locale.ROOT);
            if (!filter.isEmpty()) {
                ArrayList<String> temp = new ArrayList<>();
                ArrayList<String> temp1 = new ArrayList<>();
                ArrayList<String> temp2 = new ArrayList<>();
                char head = filter.charAt(0);
                if (head == '*') {
                    String s = filter.substring(1);
                    for (String itemName : sortedItems) if (itemName.contains(s)) temp.add(itemName);
                    for (String fluidName : sortedFluids) if (fluidName.contains(s)) temp1.add(fluidName);
                    for (String energyName : sortedEnergies) if (energyName.contains(s)) temp2.add(energyName);
                } else if (head == '$') {
                    String s = filter.substring(1);
                    for (String itemName : sortedItems) {
                        ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemName));
                        ArrayList<String> tags = new ArrayList<>();
                        BuiltInRegistries.ITEM.wrapAsHolder(itemStack.getItem()).tags()
                                .forEach(itemTagKey -> tags.add(itemTagKey.location().getPath()));
                        for (String tag : tags) {
                            if (tag.contains(s)) {
                                temp.add(itemName);
                                break;
                            }
                        }
                    }
                } else {
                    for (String itemName : sortedItems) {
                        if (itemName.contains(filter)) temp.add(itemName);
                        else {
                            ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemName));
                            if (itemStack.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(filter))
                                temp.add(itemName);
                        }
                    }
                    for (String fluidName : sortedFluids) {
                        if (fluidName.contains(filter)) temp1.add(fluidName);
                        else {
                            FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(fluidName), 1);
                            if (fluidStack.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(filter))
                                temp1.add(fluidName);
                        }
                    }
                    for (String energyName : sortedEnergies) {
                        if (energyName.contains(filter)) temp2.add(energyName);
                        else {
                            ItemStack itemStack = new ItemStack(StorageUtils.getItem(energyName));
                            if (itemStack.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(filter))
                                temp2.add(energyName);
                        }
                    }
                }
                sortedItems = temp;
                sortedFluids = temp1;
                sortedEnergies = temp2;
            }
            switch (this.menu.sortType) {
                case SortUtils.Sort.ID_ASCENDING -> {
                    sortedItems.sort(SortUtils::sortFromRightID);
                    sortedFluids.sort(SortUtils::sortFromRightID);
                    sortedEnergies.sort(SortUtils::sortFromRightID);
                }
                case SortUtils.Sort.ID_DESCENDING -> {
                    sortedItems.sort(Collections.reverseOrder(SortUtils::sortFromRightID));
                    sortedFluids.sort(Collections.reverseOrder(SortUtils::sortFromRightID));
                    sortedEnergies.sort(Collections.reverseOrder(SortUtils::sortFromRightID));
                }
                case SortUtils.Sort.NAMESPACE_ID_ASCENDING -> {
                    sortedItems.sort(String::compareTo);
                    sortedFluids.sort(String::compareTo);
                    sortedEnergies.sort(String::compareTo);
                }
                case SortUtils.Sort.NAMESPACE_ID_DESCENDING -> {
                    sortedItems.sort(Collections.reverseOrder(String::compareTo));
                    sortedFluids.sort(Collections.reverseOrder(String::compareTo));
                    sortedEnergies.sort(Collections.reverseOrder(String::compareTo));
                }
                case SortUtils.Sort.MIRROR_ID_ASCENDING -> {
                    sortedItems.sort(SortUtils::sortFromMirrorID);
                    sortedFluids.sort(SortUtils::sortFromMirrorID);
                    sortedEnergies.sort(SortUtils::sortFromMirrorID);
                }
                case SortUtils.Sort.MIRROR_ID_DESCENDING -> {
                    sortedItems.sort(Collections.reverseOrder(SortUtils::sortFromMirrorID));
                    sortedFluids.sort(Collections.reverseOrder(SortUtils::sortFromMirrorID));
                    sortedEnergies.sort(Collections.reverseOrder(SortUtils::sortFromMirrorID));
                }
                case SortUtils.Sort.COUNT_ASCENDING -> {
                    sortedItems.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.channel.storageItems, false));
                    sortedFluids.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.channel.storageFluids, false));
                    sortedEnergies.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.channel.storageEnergies, false));
                }
                case SortUtils.Sort.COUNT_DESCENDING -> {
                    sortedItems.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.channel.storageItems, true));
                    sortedFluids.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.channel.storageFluids, true));
                    sortedEnergies.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.channel.storageEnergies, true));
                }
            }
            onChangeViewType();
            return;
        }
        updateDummySlots(fullUpdate);
    }


    public void updateDummySlots(boolean fullUpdate) {
        formatCount.clear();
        if (fullUpdate) fluidStacks.clear();
        for (int j = 0; j < (this.menu.craftingMode ? 77 : 99); j++) {
            if (j < viewingObject.size() && viewingObject.get(j) != null) {
                String id = viewingObject.get(j)[1];
                if (viewingObject.get(j)[0].equals("fluid")) {
                    if (fullUpdate) {
                        //? if 26.3 {
                        /*this.setItem(j, new ItemStack(StorageUtils.getFluid(id).getBucket()));
                        *///?} else {
                        this.setItem(j, new ItemStack(BuiltInRegistries.ITEM.getValue(StorageUtils.getFluid(id).getBucket())));
                        //?}
                        fluidStacks.put(j, new FluidStack(StorageUtils.getFluid(id), 1));
                    }
                    if (!this.menu.channel.storageFluids.containsKey(id)) {
                        formatCount.add(j, "§c0");
                        continue;
                    }
                    long count = this.menu.channel.storageFluids.get(id);
                    if (count < 1000L) formatCount.add(j, count + "mB");
                    else if (count < Long.MAX_VALUE) {
                        String stringCount = StorageUtils.DECIMAL_FORMAT.format(count);
                        stringCount = stringCount.substring(0, 4);
                        if (stringCount.endsWith(",")) stringCount = stringCount.substring(0, 3);
                        stringCount = stringCount.replace(",", ".");
                        if (count < 1000000L) stringCount += "";
                        else if (count < 1000000000L) stringCount += "K";
                        else if (count < 1000000000000L) stringCount += "M";
                        else if (count < 1000000000000000L) stringCount += "G";
                        else if (count < 1000000000000000000L) stringCount += "T";
                        else stringCount += "P";
                        formatCount.add(j, stringCount);
                    } else formatCount.add(j, "MAX");
                } else {
                    //叠堆数为1避开原版的数字渲染
                    if (fullUpdate) this.setItem(j, new ItemStack(StorageUtils.getItem(id)));
                    long count;
                    if (viewingObject.get(j)[0].equals("item")) {
                        if (this.menu.channel.storageItems.containsKey(id)) {
                            count = this.menu.channel.storageItems.get(id);
                        } else {
                            formatCount.add(j, "§c0");
                            continue;
                        }
                    } else {
                        if (this.menu.channel.storageEnergies.containsKey(id)) {
                            count = this.menu.channel.storageEnergies.get(id);
                        } else {
                            formatCount.add(j, "§c0");
                            continue;
                        }
                    }
                    if (count < 1000L) formatCount.add(j, String.valueOf(count));
                    else if (count < Long.MAX_VALUE) {
                        String stringCount = StorageUtils.DECIMAL_FORMAT.format(count);
                        stringCount = stringCount.substring(0, 4);
                        if (stringCount.endsWith(",")) stringCount = stringCount.substring(0, 3);
                        stringCount = stringCount.replace(",", ".");
                        if (count < 1000000L) stringCount += "K";
                        else if (count < 1000000000L) stringCount += "M";
                        else if (count < 1000000000000L) stringCount += "G";
                        else if (count < 1000000000000000L) stringCount += "T";
                        else if (count < 1000000000000000000L) stringCount += "P";
                        else stringCount += "E";
                        formatCount.add(j, stringCount);
                        // 9,223,372,036,854,775,807L
                        // e  p   t   g   m   k
                    } else formatCount.add(j, "MAX");
                }
            } else this.setItem(j, ItemStack.EMPTY);
        }
    }

    public enum Kind {
        EMPTY, ITEM, FLUID, ENERGY
    }

    public record Entry(Kind kind, ItemStack item, FluidStack fluid, long amount, String displayName, String identifier) {
        public static final Entry EMPTY = new Entry(Kind.EMPTY, ItemStack.EMPTY, FluidStack.EMPTY, 0L, "", "");
    }

    /** 将当前可见视图第 index 格解析为类型化条目；空位返回 Entry.EMPTY */
    public Entry entry(int index) {
        if (index < 0 || index >= this.viewingObject.size()) return Entry.EMPTY;
        String[] parts = this.viewingObject.get(index);
        if (parts == null || parts.length < 2) return Entry.EMPTY;
        String kind = parts[0];
        String id = parts[1];
        if ("fluid".equals(kind)) {
            FluidStack fluid = this.fluidStacks.get(index);
            if (fluid == null) return Entry.EMPTY;
            return new Entry(Kind.FLUID, ItemStack.EMPTY, fluid,
                    this.menu.channel.storageFluids.getOrDefault(id, 0L),
                    fluid.getDisplayName().getString(), id);
        }
        ItemStack stack = this.getItem(index);
        if ("item".equals(kind)) {
            return new Entry(Kind.ITEM, stack, FluidStack.EMPTY,
                    this.menu.channel.storageItems.getOrDefault(id, 0L),
                    stack.getDisplayName().getString(), id);
        }
        return new Entry(Kind.ENERGY, stack, FluidStack.EMPTY,
                this.menu.channel.storageEnergies.getOrDefault(id, 0L),
                stack.getDisplayName().getString(), id);
    }

    public long amount(int index) {
        return this.entry(index).amount();
    }

    @Override
    public void setChanged() {
    }

    @Override
    public int getMaxStackSize() {
        return Integer.MAX_VALUE;
    }

}
