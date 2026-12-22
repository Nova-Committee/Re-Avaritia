package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 11:40
 * Version: 1.0
 */
public class ExtremeCraftScreen extends AbstractExtremeCraftScreen {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(Const.MOD_ID, "textures/gui/craft/extreme_crafting_table_gui.png");

    public ExtremeCraftScreen(TierCraftMenu container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return super.hasClickedOutside(x, y, left, top, button) && !layout.wasInsideOriginal(x, y, width, height);
    }

    @Override
    protected void renderBgs(GuiGraphics graphics, float partialTick, int left, int top) {
        layout.draw((x, y, u, v, w, h) -> graphics.blit(BACKGROUND,
                left + x, top + y, u, v, w, h, bgImgWidth, bgImgHeight));
    }

    @Override
    protected void renderLabels(GuiGraphics stack, int mouseX, int mouseY) {
        var title = this.getTitle().getString();

        stack.drawString(font, title, 8, 6, 4210752, false);
        stack.drawString(font, this.playerInventoryTitle, inventoryLabelX, inventoryLabelY, 4210752, false);
    }
}
