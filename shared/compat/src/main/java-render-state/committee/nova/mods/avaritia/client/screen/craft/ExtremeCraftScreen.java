package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if 26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class ExtremeCraftScreen extends AbstractExtremeCraftScreen {
    public ExtremeCraftScreen(TierCraftMenu container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override
    //? if 26.4 {
    protected boolean hasClickedOutside(double x, double y) {
        return super.hasClickedOutside(x, y) && !layout.wasInsideOriginal(x, y, width, height);
    //?} else {
    /*protected boolean hasClickedOutside(double x, double y, int left, int top) {
        return super.hasClickedOutside(x, y, left, top) && !layout.wasInsideOriginal(x, y, width, height);
    *///?}
    }

    @Override
    protected void renderBgs(GuiGraphicsExtractor graphics, float partialTick, int left, int top) {
        //? if 26.4 {
        layout.draw((x, y, u, v, w, h) -> graphics.blit(GuiPipeline.TEXTURED, Res.EXTREME_CRAFT_TEX,
        //?} else {
        /*layout.draw((x, y, u, v, w, h) -> graphics.blit(RenderPipelines.GUI_TEXTURED, Res.EXTREME_CRAFT_TEX,
        *///?}
                left + x, top + y, u, v, w, h, bgImgWidth, bgImgHeight));
    }

    @Override
    protected void renderLabels(GuiGraphicsExtractor stack, int mouseX, int mouseY) {
        var title = this.getTitle().getString();

        stack.text(font, title, 8, 6, LABEL_COLOR, false);
        stack.text(font, this.playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR, false);
    }
}
