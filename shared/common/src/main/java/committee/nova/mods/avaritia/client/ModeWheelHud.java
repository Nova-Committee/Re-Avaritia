package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.Const;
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
    private static final int LABEL = 0xFF192B43;
    private static final int HOVER = 0xFF39275D;
    private static final int CURRENT = 0xFF005861;
    private static final int MUTED = 0xFF30415A;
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
        var surface = menu.surface();
        surface.advance(menu.selected(), System.nanoTime());
        drawSurface(surface, active, cx, cy);
        for (int i = 0; i < menu.size(); i++) {
            double offset = surface.offset(layout, i);
            double angle = ModeWheelMath.sectorCenterAngle(i, menu.size());
            if (offset != 0) push(offset * Math.cos(angle), offset * Math.sin(angle), 1);
            var entry = menu.entry(i);
            boolean group = entry.submenu();
            boolean hover = menu.selected() == i;
            String current = group ? entry.current(saved) : null;
            boolean checked = active[i] || current != null;
            var node = ModeWheelMath.node(layout, menu.size(), i, group, checked);
            ItemStack icon = group ? stack.copy() : ModeWheelPreview.icon(stack, target.item(), entry.group(), entry.mode());
            item(icon, node.iconX(), node.iconY(), layout.iconScale() * (hover ? interaction.hoverScale() : 1.0));
            Component name = group ? ModeWheelLabels.group(entry.group()) : ModeWheelLabels.label(entry.mode());
            label(name, node, group, node.labelY(), animated(hover ? HOVER : LABEL));
            if (group) {
                Component value = current == null ? Component.literal("—") : ModeWheelLabels.label(current);
                label(value, node, true, node.valueY(), animated(CURRENT));
            }
            if (checked) {
                ModeWheelMarks.check(graphics::fill, node.checkX(), node.iconY(), node.checkRadius(),
                        animated(0xFFC1F5F3), animated(CURRENT));
            }
            if (offset != 0) pop();
        }
        ModeWheelMarks.center(graphics::fill, cx, cy, layout.hubRadius(), menu.nested(), animated(MUTED));
        // Legacy predicates can initialize missing data. Never pass the live stack to a renderer.
        badge(stack.copy(), target.hand(), cx);
    }

    private void drawSurface(ModeWheelSurface surface, boolean[] active, int cx, int cy) {
        var texture = Const.rl("textures/gui/mode_wheel_" + active.length + ".png");
        int tint = animated(0xFFFFFFFF);
        if ((tint >>> 24) == 0) return;
        push(cx, cy, (float) (layout.outerRadius() / ModeWheelSurface.RADIUS));
        //? if <1.21.11 {
        /*float[] previous = com.mojang.blaze3d.systems.RenderSystem.getShaderColor().clone();
        boolean blending = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, (tint >>> 24) / 255f);
        *///?}
        try {
            surface.draw((angle, x, y, u, v, width, height) -> {
                //? if >=1.21.11 {
                graphics.pose().pushMatrix();
                graphics.pose().rotate(angle);
                //?} else {
                /*graphics.pose().pushPose();
                graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotation(angle));
                *///?}
                try {
                    graphics.blit(
                            //? if >=26.4 {
                            /*net.minecraft.client.gui.GuiPipeline.TEXTURED,
                            *///?} else if >=1.21.11 {
                            net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                            //?}
                            texture, x, y, (float) u, (float) v, width, height, ModeWheelSurface.WIDTH, ModeWheelSurface.HEIGHT
                            //? if >=1.21.11 {
                            , tint
                            //?}
                    );
                } finally {
                    pop();
                }
            }, active);
        } finally {
            //? if <1.21.11 {
            /*graphics.setColor(previous[0], previous[1], previous[2], previous[3]);
            if (!blending) com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            *///?}
            pop();
        }
    }

    void notice() {
        if (!interaction.hasNoAvailableModeNotice()) return;
        Component notice = Component.translatable("gui.avaritia.mode_wheel.no_available_mode");
        var header = ModeWheelMath.header(layout);
        int cx = (int) layout.centerX();
        double scale = layout.textScale();
        int halfWidth = (int) Math.ceil((minecraft.font.width(notice) / 2.0 + 5) * scale);
        graphics.fill(cx - halfWidth, header.noticeTop(), cx + halfWidth, header.noticeBottom(), 0xED15233A);
        text(notice, cx, header.noticeTextY(), 0xFFF2F8FF, scale, 2 * halfWidth);
    }

    private void badge(ItemStack stack, InteractionHand hand, int cx) {
        Component handName = Component.translatable(hand == InteractionHand.MAIN_HAND
                ? "gui.avaritia.mode_wheel.main_hand" : "gui.avaritia.mode_wheel.off_hand");
        // Preserve the actual localized or custom name, using the panel's ink for contrast.
        Component itemName = Component.literal(stack.getHoverName().getString());
        int width = minecraft.getWindow().getGuiScaledWidth();
        var header = ModeWheelMath.header(layout);
        int badgeY = header.badgeY();
        double alpha = interaction.handTransitionOpacity();
        double iconScale = layout.iconScale();
        int iconSize = (int) Math.round(16 * iconScale);
        double handScale = layout.textScale();
        double handWidth = minecraft.font.width(handName) * handScale;
        int gap = Math.max(5, (int) Math.round(6 * layout.textScale()));
        double limit = Math.min(layout.backdropRadius() * 3.6, width - 32);
        double available = Math.max(28, limit - iconSize - 2 * gap - handWidth);
        double itemScale = ModeWheelMath.fitTextScale(minecraft.font.width(itemName), layout.textScale(), available);
        double itemWidth = minecraft.font.width(itemName) * itemScale;
        double totalWidth = iconSize + 2 * gap + itemWidth + handWidth;
        int left = (int) Math.round(cx - totalWidth * 0.5 + interaction.handTransitionOffset());
        int iconX = left + iconSize / 2;
        int itemX = (int) Math.round(left + iconSize + gap + itemWidth * 0.5);
        int handX = (int) Math.round(left + totalWidth - handWidth * 0.5);
        int panelLeft = Math.max(4, left - 5);
        int panelRight = Math.min(width - 4, left + (int) Math.ceil(totalWidth) + 5);
        int half = header.halfHeight();
        int top = badgeY - half;
        int bottom = badgeY + half + 1;
        graphics.fill(panelLeft, top, panelRight, bottom, withAlpha(0xFF283951, alpha));
        graphics.fillGradient(panelLeft + 1, top + 1, panelRight - 1, bottom - 1,
                withAlpha(0xFFFBFDFF, alpha), withAlpha(0xFFC9DDF1, alpha));
        int divider = (int) Math.round(left + totalWidth - handWidth - gap / 2.0);
        graphics.fill(divider, badgeY - half / 2, divider + 1, badgeY + half / 2, withAlpha(0xFF8098B9, alpha));
        item(stack, iconX, badgeY, iconScale);
        text(itemName, itemX, badgeY - (int) Math.round(4 * itemScale), withAlpha(LABEL, alpha), itemScale, available);
        text(handName, handX, badgeY - (int) Math.round(4 * handScale), withAlpha(CURRENT, alpha), handScale, handWidth + 2);
    }

    private int animated(int color) { return withAlpha(color, interaction.overlayOpacity()); }

    private static int withAlpha(int color, double opacity) {
        return (int) Math.round((color >>> 24) * opacity) << 24 | (color & 0xffffff);
    }

    private void push(double x, double y, float scale) {
        push(x, y, scale, scale);
    }

    private void push(double x, double y, float scaleX, float scaleY) {
        //? if >=1.21.11 {
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scaleX, scaleY);
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0D);
        graphics.pose().scale(scaleX, scaleY, 1.0F);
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

    private void label(Component text, ModeWheelMath.Node node, boolean group, int y, int color) {
        if ((color >>> 24) < 4) return;
        int length = minecraft.font.width(text);
        var line = ModeWheelMath.label(layout, node, group, y, length);
        push(line.anchorX(), y, (float) line.scaleX(), (float) line.scaleY());
        drawCentered(text, length, color);
        pop();
    }

    private void text(Component text, int x, int y, int color, double scale, double width) {
        if ((color >>> 24) < 4) return;
        int length = minecraft.font.width(text);
        push(x, y, (float) ModeWheelMath.fitTextScale(length, scale, width));
        drawCentered(text, length, color);
        pop();
    }

    private void drawCentered(Component text, int length, int color) {
        //? if >=26.1.2 {
        graphics.text(minecraft.font, text, -length / 2, 0, color, false);
        //?} else {
        /*graphics.drawString(minecraft.font, text, -length / 2, 0, color, false);
        *///?}
    }
}
