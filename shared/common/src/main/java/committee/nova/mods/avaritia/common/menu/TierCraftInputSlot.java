package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.common.tile.TierCraftBase;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Empty tables remain ordinary ingredients, including for the extreme smithing table. */
final class TierCraftInputSlot extends Slot {
    TierCraftInputSlot(Container grid, int index, int x, int y) {
        //? if 26.4 {
        /*super(grid, index, x, y, Slot.Section.CONTAINER);
        *///?} else {
        super(grid, index, x, y);
        //?}
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !TierCraftBase.isPackedTable(stack) && super.mayPlace(stack);
    }
}
