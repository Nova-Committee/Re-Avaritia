package committee.nova.mods.avaritia.api.utils;

import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModeWheelPickaxeSyncTest {
    // Keyed holders avoid loading a datapack registry. The stacks, copies and menu synchronization are real.
    private final Holder<Enchantment> silk = Holder.Reference.createStandAlone(null, Enchantments.SILK_TOUCH);
    private final Holder<Enchantment> other = Holder.Reference.createStandAlone(null, Enchantments.UNBREAKING);

    private ItemStack pickaxe() {
        var stack = new ItemStack(Items.DIAMOND_PICKAXE);
        var mode = new CompoundTag();
        mode.putBoolean("infinity_pickaxe_hammer", true);
        var data = new CompoundTag();
        data.put("mode", mode);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        stack.enchant(silk, 1);
        stack.enchant(other, 3);
        return stack;
    }

    @Test
    void clearingSilkLeavesTheSharedSnapshotAndOtherComponentsAlone() {
        var stack = pickaxe();
        stack.set(DataComponents.ENCHANTMENTS, stack.getTagEnchantments().withTooltip(false));
        var before = stack.copy();
        assertSame(before.getTagEnchantments(), stack.getTagEnchantments());
        ItemUtils.clearEnchants(stack, silk);
        assertEquals(1, before.getTagEnchantments().getLevel(silk));
        assertFalse(ItemStack.matches(stack, before));
        assertEquals(0, stack.getTagEnchantments().getLevel(silk));
        assertEquals(3, stack.getTagEnchantments().getLevel(other));
        assertEquals(1, stack.getTagEnchantments().keySet().size());
        assertEquals(stack.getTagEnchantments().withTooltip(false), stack.getTagEnchantments());
        assertEquals(before.get(DataComponents.CUSTOM_DATA), stack.get(DataComponents.CUSTOM_DATA));
    }

    @Test
    void menuSendsOnlyTheChangedSlotAndOnlyWhenTheLevelChanges() {
        var menu = ChestMenu.oneRow(1, new Inventory(null));
        var held = pickaxe();
        menu.getSlot(0).set(held);
        menu.getSlot(1).set(held.copy());
        var sync = new SlotUpdates();
        menu.setSynchronizer(sync);
        menu.broadcastChanges();
        assertTrue(sync.silkLevels.isEmpty());
        ItemUtils.clearEnchants(held, silk);
        menu.broadcastChanges();
        assertEquals(List.of(0), sync.silkLevels);
        ItemUtils.clearEnchants(held, silk);
        menu.broadcastChanges();
        assertEquals(List.of(0), sync.silkLevels);
        held.enchant(silk, 1);
        menu.broadcastChanges();
        assertEquals(List.of(0, 1), sync.silkLevels);
        assertTrue(ItemStack.matches(held, menu.getSlot(1).getItem()));
    }

    @Test
    void clearingAllAlsoPreservesExistingCopies() {
        var stack = pickaxe();
        var before = stack.copy();
        ItemUtils.clearEnchants(stack);
        assertTrue(stack.getTagEnchantments().isEmpty());
        assertEquals(2, before.getTagEnchantments().keySet().size());
        assertFalse(ItemStack.matches(stack, before));
    }

    private final class SlotUpdates implements ContainerSynchronizer {
        final List<Integer> silkLevels = new ArrayList<>();

        public void sendInitialData(AbstractContainerMenu menu, NonNullList<ItemStack> items, ItemStack carried, int[] data) { }
        public void sendCarriedChange(AbstractContainerMenu menu, ItemStack carried) { }
        public void sendDataChange(AbstractContainerMenu menu, int index, int value) { }
        public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
            assertEquals(0, slot);
            assertEquals(3, stack.getTagEnchantments().getLevel(other));
            silkLevels.add(stack.getTagEnchantments().getLevel(silk));
        }
    }
}
