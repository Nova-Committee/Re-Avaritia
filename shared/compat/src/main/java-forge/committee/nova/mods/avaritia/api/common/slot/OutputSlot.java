package committee.nova.mods.avaritia.api.common.slot;

import net.minecraft.world.item.ItemStack;
//? if forge {
/*import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
*///?} else {
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
//?}
import org.jetbrains.annotations.NotNull;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 15:16
 * Version: 1.0
 */
public class OutputSlot extends SlotItemHandler {
    public OutputSlot(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
        super(itemHandler, index, xPosition, yPosition);
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        return false;
    }
}
