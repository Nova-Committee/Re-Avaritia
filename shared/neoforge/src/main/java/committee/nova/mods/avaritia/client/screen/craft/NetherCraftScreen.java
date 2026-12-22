package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class NetherCraftScreen extends AbstractTierCraftScreen {
    public NetherCraftScreen(TierCraftMenu container, Inventory inventory, Component title) {
        super(container, inventory, title, Res.NETHER_CRAFT_TEX, 176, 206);
    }

    @Override
    protected void renderLabels(GuiGraphics stack, int mouseX, int mouseY) {
        var title = this.getTitle().getString();

        //? if 1.21.1 {
        /*stack.drawString(font, this.playerInventoryTitle, 10, 112, 4210752, false);
        *///?} else {
        stack.drawString(font, title, 8, 6, LABEL_COLOR, false);
        stack.drawString(font, this.playerInventoryTitle, 10, 112, LABEL_COLOR, false);
        //?}
    }
}
