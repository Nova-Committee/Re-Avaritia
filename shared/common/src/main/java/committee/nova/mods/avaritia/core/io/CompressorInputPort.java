package committee.nova.mods.avaritia.core.io;

import net.minecraft.world.item.ItemStack;

/** Optional extension of the sided stack handler for logistics with a separate quantity. */
public interface CompressorInputPort {
    /** Returns the accepted count. Only the identity of the supplied stack is used. */
    int insertInput(int slot, ItemStack key, long amount, boolean simulate);
}
