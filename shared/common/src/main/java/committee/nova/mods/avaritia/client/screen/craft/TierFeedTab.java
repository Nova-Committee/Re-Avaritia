package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.Const;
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

/** The table has its own 2 x 2 sheet. Keep the same tab bounds for recipe viewer exclusion. */
final class TierFeedTab extends Button implements GuiElementAccess {
    //? if >=1.21.11 {
    /*private static final net.minecraft.resources.Identifier TEXTURE = Const.rl("textures/gui/machine/tier_feed_tab.png");
    *///?} else {
    private static final net.minecraft.resources.ResourceLocation TEXTURE = Const.rl("textures/gui/machine/tier_feed_tab.png");
    //?}
    private Boolean enabled;

    TierFeedTab(ScreenRectangle bounds, OnPress action) {
        super(bounds.left(), bounds.top(), bounds.width(), bounds.height(), Component.empty(), action, DEFAULT_NARRATION);
    }

    void update(boolean enabled) {
        if (this.enabled != null && this.enabled == enabled) return;
        this.enabled = enabled;
        setMessage(TierFeedScreen.text(enabled ? "tab.on" : "tab.off"));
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
                TEXTURE, getX(), getY(), Boolean.TRUE.equals(enabled) ? 20 : 0, v, getWidth(), getHeight(), 40, 48);
    }
}
