package committee.nova.mods.avaritia.common.menu;

import net.minecraft.world.inventory.Slot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InfinityBucketMenuTest {
    @Test
    void hiddenOffhandDoesNotExtendSlotGroupAbovePlayerInventory() {
        Slot sync = InfinityBucketMenu.lockedOffhandSyncSlot(null);
        assertEquals(40, sync.getContainerSlot());
        assertFalse(sync.isActive());
        assertFalse(sync.mayPlace(null));
        assertFalse(sync.mayPickup(null));
        // SlotGroup includes inactive slots and adds a one-pixel border to each.
        assertTrue(sync.y >= InfinityBucketMenu.PLAYER_INV_Y);
        assertTrue(sync.y <= InfinityBucketMenu.PLAYER_HOTBAR_Y);
        assertTrue(sync.x + 18 <= InfinityBucketMenu.PLAYER_INV_X);
    }
}
