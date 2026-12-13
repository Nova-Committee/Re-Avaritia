package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.api.client.screen.BaseContainerScreen;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

abstract class AbstractExtremeCraftScreen extends BaseContainerScreen<TierCraftMenu> {
    protected ExtremeCraftLayout layout = ExtremeCraftLayout.FULL;

    protected AbstractExtremeCraftScreen(TierCraftMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, null, ExtremeCraftLayout.FULL.width, ExtremeCraftLayout.FULL.height, 512, 512);
    }

    @Override
    protected void init() {
        layout = ExtremeCraftLayout.forHeight(height);
        imageWidth = layout.width;
        imageHeight = layout.height;
        inventoryLabelX = layout.inventoryX;
        inventoryLabelY = layout.inventoryY - 12;
        // Keep the menu's actual slots so every vanilla input path sees the same positions.
        // 26.4 also snapshots these positions into widgets during super.init().
        layout.placePlayerSlots((id, x, y) -> {
            var slot = menu.getSlot(id);
            slot.x = x;
            slot.y = y;
        });
        super.init();
    }
}
