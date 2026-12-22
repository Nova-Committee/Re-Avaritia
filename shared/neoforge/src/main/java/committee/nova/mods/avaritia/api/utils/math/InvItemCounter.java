package committee.nova.mods.avaritia.api.utils.math;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.TreeSet;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2025/2/28 12:13
 * @Description:
 */
public class InvItemCounter {
    private final HashMap<Item, Integer> invItemAmount = new HashMap<>();
    private final TreeSet<Integer> nbtItemIndex = new TreeSet<>();
    private final TreeSet<Integer> noNbtItemIndex = new TreeSet<>();
    private final NonNullList<ItemStack> itemList;
    private final Integer[] nbtItemIndexArray;
    private final Integer[] noNbtItemIndexArray;

    public InvItemCounter(Inventory inventory) {
        //? if 1.21.1 {
        /*itemList = inventory.items;
        *///?} else {
        itemList = NonNullList.withSize(Inventory.INVENTORY_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < itemList.size(); i++) {
            itemList.set(i, inventory.getItem(i));
        }
        //?}
        for (int i = 9; i < itemList.size(); i++) add(i);
        for (int i = 0; i < 9; i++) add(i);
        nbtItemIndexArray = nbtItemIndex.toArray(new Integer[]{});
        noNbtItemIndexArray = noNbtItemIndex.toArray(new Integer[]{});
    }

    private void add(int i) {
        ItemStack invItem = itemList.get(i);
        if (invItem.isEmpty()) return;
        //? if 1.21.1 {
        /*if (!invItem.isComponentsPatchEmpty()) nbtItemIndex.add(i);
        *///?} else {
        if (!invItem.getComponents().isEmpty()) nbtItemIndex.add(i);
        //?}
        else {
            if(invItemAmount.containsKey(invItem.getItem())) invItemAmount.replace(invItem.getItem(), invItemAmount.get(invItem.getItem()) + invItem.getCount());
            else invItemAmount.put(invItem.getItem(), invItem.getCount());
            noNbtItemIndex.add(i);
        }
    }

    public int getCount(Item item) {
        return invItemAmount.getOrDefault(item, 0);
    }

    public int getCount(ItemStack itemStack) {
        int count = 0;
        //? if 1.21.1 {
        /*if (!itemStack.isComponentsPatchEmpty()) {
        *///?} else {
        if (!itemStack.getComponents().isEmpty()) {
        //?}
            for (Integer itemIndex : nbtItemIndex) {
                ItemStack itemStack1 = itemList.get(itemIndex);
                if (ItemStack.isSameItemSameComponents(itemStack, itemStack1)) {
                    //? if 1.21.1 {
                    /*count += itemStack1.getCount();
                    *///?} else {
                    count += itemStack.getCount();
                    //?}
                }
            }
            return count;
        }
        else return getCount(itemStack.getItem());
    }

    public Integer[] getNbtItemIndex() {
        return nbtItemIndexArray;
    }

    public Integer[] getNoNbtItemIndex() {
        return noNbtItemIndexArray;
    }
}
