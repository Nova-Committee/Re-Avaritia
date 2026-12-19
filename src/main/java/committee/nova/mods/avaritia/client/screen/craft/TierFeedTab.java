package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.client.screen.element.GuiElementAccess;
//? if >=26.1.2 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;

/** Use the compressor's tab sprites and JEI exclusion, without its side configuration action. */
final class TierFeedTab extends Button implements GuiElementAccess {
    private Boolean enabled;

    TierFeedTab(ScreenRectangle bounds, OnPress action) {
        super(bounds.left(), bounds.top(), bounds.width(), bounds.height(), Component.empty(), action, DEFAULT_NARRATION);
    }

    void update(boolean enabled) {
        if (this.enabled != null && this.enabled == enabled) return;
        this.enabled = enabled;
        setMessage(TierFeedScreen.text(enabled ? "on" : "off"));
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    public Rect2i getElementArea() {
        return new Rect2i(getX(), getY(), getWidth(), getHeight());
    }

    @Override
    //? if >=26.4 {
    /*public void extractContents(GuiGraphicsExtractor graphics) {
    *///?} else if >=26.1.2 {
    /*public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tick) {
    *///?} else if >=1.21.11 {
    /*public void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
    *///?} else {
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
    //?}
        int v = isHovered() || isFocused() ? 24 : 0;
        graphics.blit(
                //? if >=26.4 {
                /*net.minecraft.client.gui.GuiPipeline.TEXTURED,
                *///?} else if >=1.21.11 {
                /*net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                *///?}
                Res.SIDE_CONFIG_TEX, getX(), getY(), 156, v, getWidth(), getHeight(), 256, 256);
        if (Boolean.TRUE.equals(enabled)) {
            graphics.fill(getX() + 4, getY() + 19, getX() + 16, getY() + 21, 0xFF54F2CF);
        }
    }
}
