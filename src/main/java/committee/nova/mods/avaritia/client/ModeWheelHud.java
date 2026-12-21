package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelInteraction;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import net.minecraft.client.Minecraft;
//? if >=26.1.2 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** The menu is shared across all HUD adapters. Draw only the current page and the current hand's saved values. */
final class ModeWheelHud {
    private static final int LABEL = 0xFFE8DFF4;
    private static final int HOVER = 0xFFFFF3FF;
    private static final int CURRENT = 0xFF86E0DE;
    private static final int MUTED = 0xFFC6B8D0;
    private final Minecraft minecraft;
    private final ModeWheelInteraction interaction;
    private final ModeWheelMath.Layout layout;
    //? if >=26.1.2 {
    private final GuiGraphicsExtractor graphics;

    ModeWheelHud(GuiGraphicsExtractor graphics, Minecraft minecraft, ModeWheelInteraction interaction, ModeWheelMath.Layout layout) {
    //?} else {
    /*private final GuiGraphics graphics;

    ModeWheelHud(GuiGraphics graphics, Minecraft minecraft, ModeWheelInteraction interaction, ModeWheelMath.Layout layout) {
    *///?}
        this.graphics = graphics;
        this.minecraft = minecraft;
        this.interaction = interaction;
        this.layout = layout;
    }

    void page(ModeWheelMenu menu, ModeWheelTarget target, ItemStack stack, boolean[] saved, boolean[] active) {
        int cx = (int) layout.centerX();
        int cy = (int) layout.centerY();
        double scale = layout.textScale();
        double maxWidth = ModeWheelMath.labelWidth(layout, menu.size());
        for (int i = 0; i < menu.size(); i++) {
            var entry = menu.entry(i);
            boolean group = entry.submenu();
            boolean hover = menu.selected() == i;
            String current = group ? entry.current(saved) : null;
            double angle = ModeWheelMath.sectorCenterAngle(i, menu.size());
            int x = cx + (int) Math.round(Math.cos(angle) * layout.nodeRadius());
            int y = cy + (int) Math.round(Math.sin(angle) * layout.nodeRadius());
            int iconY = y - (int) Math.round((group ? 20 : 15) * layout.iconScale());
            ItemStack icon = group ? stack.copy() : ModeWheelPreview.icon(stack, target.item(), entry.group(), entry.mode());
            item(icon, x, iconY, layout.iconScale() * (hover ? interaction.hoverScale() : 1.0));
            Component name = group ? ModeWheelLabels.group(entry.group()) : ModeWheelLabels.label(entry.mode());
            text(name, x, y + (int) Math.round((group ? -3 : 2) * scale), animated(hover ? HOVER : LABEL), scale, maxWidth);
            if (group) {
                Component value = current == null ? Component.literal("—") : ModeWheelLabels.label(current);
                text(value, x, y + (int) Math.round(7 * scale), animated(CURRENT), scale, maxWidth);
            }
            if (active[i] || current != null) {
                int radius = Math.max(4, (int) Math.round(7 * layout.iconScale()));
                ModeWheelMarks.check(graphics::fill, x + (int) Math.round(14 * layout.iconScale()),
                        iconY - (int) Math.round(2 * layout.iconScale()), radius, animated(0xFF080510), animated(CURRENT));
            }
        }
        ModeWheelMarks.center(graphics::fill, cx, cy, layout.hubRadius(), menu.nested(), animated(MUTED));
        // Legacy predicates can initialize missing data. Never pass the live stack to a renderer.
        badge(stack.copy(), target.hand(), cx, cy);
    }

    void notice() {
        if (!interaction.hasNoAvailableModeNotice()) return;
        Component notice = Component.translatable("gui.avaritia.mode_wheel.no_available_mode");
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int y = Math.min(height - 12, (int) Math.round(layout.centerY() + layout.backdropRadius()) + 16);
        text(notice, (int) layout.centerX(), y, 0xFFE5B4FF, layout.textScale(), Math.min(width - 20, layout.backdropRadius() * 2.8));
    }

    private void badge(ItemStack stack, InteractionHand hand, int cx, int cy) {
        Component handName = Component.translatable(hand == InteractionHand.MAIN_HAND
                ? "gui.avaritia.mode_wheel.main_hand" : "gui.avaritia.mode_wheel.off_hand");
        Component itemName = stack.getHoverName();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int badgeY = cy - (int) Math.round(layout.backdropRadius()) - 16;
        double alpha = interaction.handTransitionOpacity();
        double iconScale = Math.max(0.55, layout.iconScale() * 0.72);
        int iconSize = (int) Math.round(16 * iconScale);
        double handScale = Math.max(0.65, layout.textScale() * 0.8);
        double handWidth = minecraft.font.width(handName) * handScale;
        int gap = Math.max(5, (int) Math.round(6 * layout.textScale()));
        double limit = Math.min(layout.backdropRadius() * 2.65, width - 20);
        double available = Math.max(28, Math.min(layout.backdropRadius() * 1.8, limit - iconSize - 2 * gap - handWidth));
        double itemScale = ModeWheelMath.fitTextScale(minecraft.font.width(itemName), layout.textScale(), available);
        double itemWidth = minecraft.font.width(itemName) * itemScale;
        double totalWidth = iconSize + 2 * gap + itemWidth + handWidth;
        int left = (int) Math.round(cx - totalWidth * 0.5 + interaction.handTransitionOffset());
        int iconX = left + iconSize / 2;
        int itemX = (int) Math.round(left + iconSize + gap + itemWidth * 0.5);
        int handX = (int) Math.round(left + totalWidth - handWidth * 0.5);
        int panelLeft = Math.max(4, left - 5);
        int panelRight = Math.min(width - 4, left + (int) Math.ceil(totalWidth) + 5);
        int half = Math.max(10, (int) Math.ceil(iconSize * 0.55));
        int top = badgeY - half;
        int bottom = badgeY + half + 1;
        graphics.fill(panelLeft, top, panelRight, bottom, withAlpha(0xC4080614, alpha));
        graphics.fill(panelLeft, top, panelRight, top + 1, withAlpha(0xA6452471, alpha));
        graphics.fill(panelLeft, bottom - 1, panelRight, bottom, withAlpha(0x8F231342, alpha));
        item(stack, iconX, badgeY, iconScale);
        text(itemName, itemX, badgeY - (int) Math.round(4 * itemScale), withAlpha(LABEL, alpha), itemScale, available);
        text(handName, handX, badgeY - (int) Math.round(4 * handScale), withAlpha(CURRENT, alpha), handScale, handWidth + 2);
    }

    private int animated(int color) { return withAlpha(color, interaction.overlayOpacity()); }

    private static int withAlpha(int color, double opacity) {
        return (int) Math.round((color >>> 24) * opacity) << 24 | (color & 0xffffff);
    }

    private void push(int x, int y, float scale) {
        //? if >=1.21.11 {
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0D);
        graphics.pose().scale(scale, scale, 1.0F);
        *///?}
    }

    private void pop() {
        //? if >=1.21.11 {
        graphics.pose().popMatrix();
        //?} else {
        /*graphics.pose().popPose();
        *///?}
    }

    private void item(ItemStack stack, int x, int y, double scale) {
        push(x, y, (float) scale);
        //? if >=26.1.2 {
        graphics.item(stack, -8, -8);
        //?} else {
        /*graphics.renderItem(stack, -8, -8);
        *///?}
        pop();
    }

    private void text(Component text, int x, int y, int color, double scale, double width) {
        push(x, y, (float) ModeWheelMath.fitTextScale(minecraft.font.width(text), scale, width));
        //? if >=26.1.2 {
        graphics.centeredText(minecraft.font, text, 0, 0, color);
        //?} else {
        /*graphics.drawCenteredString(minecraft.font, text, 0, 0, color);
        *///?}
        pop();
    }
}
