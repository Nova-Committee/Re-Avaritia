package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import committee.nova.mods.avaritia.util.SortUtils;
import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

/**
 * @author cnlimiter
 */
public class InfinityChestContainer extends SimpleContainer {
    public static final int SIZE = 15 * 9;
    public static final int WIDTH = 15;
    public static final int HEIGHT = 9;

    /** 千分位精确格式化大数；MAX_VALUE 显示为 MAX */
    public static String formatExactAmount(long amount) {
        if (amount == Long.MAX_VALUE) return "MAX";
        return StorageUtils.DECIMAL_FORMAT.format(amount);
    }
    public final ArrayList<String> sortedObject = new ArrayList<>();
    public final ArrayList<String> viewingObject = new ArrayList<>();
    public final ArrayList<String> formatCount = new ArrayList<>();
    private final InfinityChestMenu menu;
    public ArrayList<String> sortedItems = new ArrayList<>();
    private double scrollTo = 0.0D;

    public InfinityChestContainer(InfinityChestMenu menu) {
        super(SIZE);
        this.menu = menu;
    }

    void clearView() {
        sortedItems.clear();
        sortedObject.clear();
        viewingObject.clear();
        formatCount.clear();
        scrollTo = 0.0D;
        clearContent();
    }

    public void onChangeItems() {
        sortedObject.clear();
        sortedObject.addAll(sortedItems);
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
        if (sortedObject.size() <= SIZE) {
            scrollTo = 0.0D;
            viewingObject.clear();
            viewingObject.addAll(sortedObject);
        } else {
            int maximumRow = (sortedObject.size() + WIDTH - 1) / WIDTH - HEIGHT;
            int row = (int) Math.round(maximumRow * scrollTo);
            if (offset != 0) {
                row = Math.max(0, Math.min(maximumRow, row + offset));
                scrollTo = (double) row / maximumRow;
            }
            int firstSlot = row * WIDTH;
            viewingObject.clear();
            viewingObject.addAll(sortedObject.subList(firstSlot, Math.min(sortedObject.size(), firstSlot + SIZE)));
        }
        updateDummySlots(true);
    }

    public double onMouseScrolled(boolean isUp) {
        if (isUp) scrollOffset(-1);
        else scrollOffset(1);
        return scrollTo;
    }

    public void refreshContainer(boolean fullUpdate) {
        if (!this.menu.level.isClientSide) return;
        if ((fullUpdate || this.menu.sortType >= 6) && !this.menu.LShifting) {
            sortedItems = new ArrayList<>(this.menu.chest.storageItems.keySet());
            if (!this.menu.filter.isEmpty()) {
                String query = this.menu.filter.toLowerCase(Locale.ROOT);
                sortedItems.removeIf(key -> !matchesFilter(key, query));
            }
            switch (this.menu.sortType) {
                case SortUtils.Sort.ID_ASCENDING -> {
                    sortedItems.sort(SortUtils::sortFromRightID);
                }
                case SortUtils.Sort.ID_DESCENDING -> {
                    sortedItems.sort(Collections.reverseOrder(SortUtils::sortFromRightID));
                }
                case SortUtils.Sort.NAMESPACE_ID_ASCENDING -> {
                    sortedItems.sort(String::compareTo);
                }
                case SortUtils.Sort.NAMESPACE_ID_DESCENDING -> {
                    sortedItems.sort(Collections.reverseOrder(String::compareTo));
                }
                case SortUtils.Sort.MIRROR_ID_ASCENDING -> {
                    sortedItems.sort(SortUtils::sortFromMirrorID);
                }
                case SortUtils.Sort.MIRROR_ID_DESCENDING -> {
                    sortedItems.sort(Collections.reverseOrder(SortUtils::sortFromMirrorID));
                }
                case SortUtils.Sort.COUNT_ASCENDING -> {
                    sortedItems.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.chest.storageItems, false));

                }
                case SortUtils.Sort.COUNT_DESCENDING -> {
                    sortedItems.sort((s1, s2) -> SortUtils.sortFromCount(s1, s2, this.menu.chest.storageItems, true));

                }
            }
            onChangeItems();
            return;
        }
        updateDummySlots(fullUpdate);
    }

    private boolean matchesFilter(String key, String query) {
        if (query.startsWith("@")) return key.contains(query.substring(1));
        if (query.startsWith("$")) {
            String tag = query.substring(1);
            return new ItemStack(StorageUtils.getItem(key)).typeHolder().tags()
                    .anyMatch(entry -> entry.location().getPath().contains(tag));
        }
        if (key.contains(query)) return true;
        ItemStack base = new ItemStack(StorageUtils.getItem(key));
        if (base.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(query)) return true;
        if (key.indexOf('#') < 0) return false;
        ItemStack variant = menu.chest.getItemTemplate(key, 1);
        return !variant.isEmpty() && variant.getDisplayName().getString().toLowerCase(Locale.ROOT).contains(query);
    }

    public void updateDummySlots(boolean fullUpdate) {
        formatCount.clear();
        for (int j = 0; j < SIZE; j++) {
            if (j < viewingObject.size() && viewingObject.get(j) != null) {
                String id = viewingObject.get(j);
                long count = menu.chest.getRealItemAmount(id);
                if (count <= 0) {
                    setItem(j, ItemStack.EMPTY);
                    formatCount.add("");
                    continue;
                }
                // Only the visible key follows sorting, filtering and scrolling. Handler slot order does not.
                if (fullUpdate) setItem(j, menu.chest.getItemTemplate(id, 1));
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

            } else this.setItem(j, ItemStack.EMPTY);
        }
    }

    @Override
    public @NotNull ItemStack getItem(int index) {
        if (index < 0 || index >= viewingObject.size()) return ItemStack.EMPTY;
        String itemId = viewingObject.get(index);
        if (itemId == null || itemId.isEmpty()) return ItemStack.EMPTY;

        // FakeSlot sets its result to one. Never hand it a mutable reference to the page template.
        int count = menu.chest.getItemAmount(itemId);
        return count > 0 ? super.getItem(index).copyWithCount(count) : ItemStack.EMPTY;
    }

    @Override
    public void setChanged() {
    }

    @Override
    public int getMaxStackSize() {
        return Integer.MAX_VALUE;
    }
}
