package committee.nova.mods.avaritia.api.common.slot;

//? if neoforge {
import committee.nova.mods.avaritia.api.utils.ItemUtils;
//?} else {
/*import committee.nova.mods.avaritia.api.util.ItemUtils;
*///?}
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2024/9/21 01:55
 * @Description:
 */
public class BlackListSlot extends Slot {
    private final ItemStack item;

    public BlackListSlot(Container pContainer, int pSlot, int pX, int pY, ItemStack item) {
        //? if 26.4 {
        super(pContainer, pSlot, pX, pY, Slot.Section.CONTAINER);
        //?} else {
        /*super(pContainer, pSlot, pX, pY);
        *///?}
        this.item = item;
    }

    @Override
    public boolean mayPickup(@NotNull Player pPlayer) {
        if (ItemUtils.areStacksSameType(item, this.getItem())) return false;
        else return super.mayPickup(pPlayer);
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        if (ItemUtils.areStacksSameType(item, this.getItem())) return false;
        else return super.mayPlace(stack);
    }
}
