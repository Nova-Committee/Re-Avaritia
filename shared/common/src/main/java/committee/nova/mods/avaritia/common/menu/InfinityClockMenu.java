package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class InfinityClockMenu extends AbstractContainerMenu {
    private final Container container;

    public InfinityClockMenu(int id, Inventory playerInventory) {
        super(ModMenus.infinity_clock_menu.get(), id);
        this.container = new SimpleContainer(0);


        int slotIndex = 9;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(createSlot(playerInventory, slotIndex, 8 + col * 18, 84 + row * 18, false));
                slotIndex++;
            }
        }

        // 添加玩家热键栏 (0~8)
        for (int col = 0; col < 9; col++) {
            this.addSlot(createSlot(playerInventory, col, 8 + col * 18, 142, true));
        }
    }

    /** 26.4 起 Slot 需要 Section 参数；旧版本仍使用四参构造器。 */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Slot createSlot(Container container, int index, int x, int y, boolean hotbar) {
        try {
            Class<?> sectionClass = Class.forName("net.minecraft.world.inventory.Slot$Section");
            Object section = Enum.valueOf((Class<? extends Enum>) sectionClass.asSubclass(Enum.class),
                    hotbar ? "HOTBAR" : "INVENTORY");
            return Slot.class.getConstructor(Container.class, int.class, int.class, int.class, sectionClass)
                    .newInstance(container, index, x, y, section);
        } catch (ReflectiveOperationException modern) {
            try {
                return Slot.class.getConstructor(Container.class, int.class, int.class, int.class)
                        .newInstance(container, index, x, y);
            } catch (ReflectiveOperationException legacy) {
                throw new IllegalStateException("Unable to create slot", legacy);
            }
        }
    }

    // CREDIT GOES TO: diesieben07 | https://github.com/diesieben07/SevenCommons
    // must assign a slot number to each of the slots used by the GUI.
    // For this container, we can see both the tile inventory's slots as well as the player inventory slots and the hotbar.
    // Each time we add a Slot to the container, it automatically increases the slotIndex, which means
    //  0 - 8 = hotbar slots (which will map to the InventoryPlayer slot numbers 0 - 8)
    //  9 - 35 = player inventory slots (which map to the InventoryPlayer slot numbers 9 - 35)
    //  36 - 44 = TileInventory slots, which map to our TileEntity slot numbers 0 - 8)
    private static final int HOTBAR_SLOT_COUNT = 9;
    private static final int PLAYER_INVENTORY_ROW_COUNT = 3;
    private static final int PLAYER_INVENTORY_COLUMN_COUNT = 9;
    private static final int PLAYER_INVENTORY_SLOT_COUNT = PLAYER_INVENTORY_COLUMN_COUNT * PLAYER_INVENTORY_ROW_COUNT;
    private static final int VANILLA_SLOT_COUNT = HOTBAR_SLOT_COUNT + PLAYER_INVENTORY_SLOT_COUNT;
    private static final int VANILLA_FIRST_SLOT_INDEX = 0;
    private static final int TE_INVENTORY_FIRST_SLOT_INDEX = VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT;

    private static final int TE_INVENTORY_SLOT_COUNT = 0;

    @Override
    public ItemStack quickMoveStack(Player playerIn, int pIndex) {
        Slot sourceSlot = slots.get(pIndex);
        if (sourceSlot == null || !sourceSlot.hasItem()) return ItemStack.EMPTY;  //EMPTY_ITEM
        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copyOfSourceStack = sourceStack.copy();


        if (pIndex < VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT) {

            if (!moveItemStackTo(sourceStack, TE_INVENTORY_FIRST_SLOT_INDEX, TE_INVENTORY_FIRST_SLOT_INDEX
                    + TE_INVENTORY_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else if (pIndex < TE_INVENTORY_FIRST_SLOT_INDEX + TE_INVENTORY_SLOT_COUNT) {

            if (!moveItemStackTo(sourceStack, VANILLA_FIRST_SLOT_INDEX, VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            System.out.println("Invalid slotIndex:" + pIndex);
            return ItemStack.EMPTY;
        }

        if (sourceStack.getCount() == 0) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(playerIn, sourceStack);
        return copyOfSourceStack;
    }

    public static boolean canSetTime(Player player, int time) {
        return time >= 0 && time < 24000
                && player.containerMenu instanceof InfinityClockMenu menu && menu.stillValid(player);
    }

    @Override
    public boolean stillValid(Player player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(ModItems.infinity_clock.get())) {
                return true;
            }
        }
        return false;
    }
}
