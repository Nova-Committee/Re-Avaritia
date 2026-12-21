package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import committee.nova.mods.avaritia.common.mode.ModeWheelInteraction;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;

/** HUD-only radial mode wheel shared by Fabric 26.3 and 26.4. */
public final class ModeWheelClient {
    private record Entry(String group, String mode) {
    }

    private static final int OVERLAY_COLOR = 0x5202050C;
    private static final int BACKDROP_COLOR = 0xB30A0618;
    private static final int NORMAL_COLOR = 0xC0180D2C;
    private static final int ACTIVE_COLOR = 0xD02E8E94;
    private static final int HOVER_COLOR = 0xE06A2ED0;
    private static final int HUB_COLOR = 0xE00C071A;
    private static final int HUB_INNER_COLOR = 0xF0190D2E;
    private static final int EDGE_COLOR = 0xA72B124C;
    private static final int LABEL_COLOR = 0xFFE8DFF4;
    private static final int HOVER_LABEL_COLOR = 0xFFFFF3FF;
    private static final int CURRENT_TEXT_COLOR = 0xFF86E0DE;
    private static final int HOVER_TEXT_COLOR = 0xFFE5B4FF;
    private static final int MUTED_TEXT_COLOR = 0xFFC6B8D0;

    public static final KeyMapping KEY = new KeyMapping("key.avaritia.mode_wheel", InputConstants.Type.KEYSYM, InputConstants.KEY_G, AvaritiaClient.KEY_CATEGORY);
    private static final ModeWheelInteraction INTERACTION = new ModeWheelInteraction();
    private static long lastFrameNanos;
    private static InteractionHand hand = InteractionHand.MAIN_HAND;
    private static String itemId = "";
    private static List<Entry> entries = List.of();
    private static int selected = -1;

    private ModeWheelClient() {
    }

    public static void tick(Minecraft minecraft) {
        boolean inGame = inGame(minecraft);
        boolean valid = inGame && (!INTERACTION.isInteractive() || sameItem(minecraft));
        ModeWheelInteraction.KeyAction action = INTERACTION.sampleKey(KEY.isDown(), valid);
        if (INTERACTION.isFinished() || (!inGame && INTERACTION.isVisible())) finishClose(minecraft);
        if (action == ModeWheelInteraction.KeyAction.OPEN) open(minecraft, false);
        else if (action == ModeWheelInteraction.KeyAction.CONFIRM) confirm(minecraft);
        else if (INTERACTION.isInteractive()) updateSelection(minecraft);
    }

    public static boolean onEscape() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.screen == null && INTERACTION.onEscape();
    }

    private static boolean inGame(Minecraft minecraft) {
        return minecraft.player != null && minecraft.level != null && minecraft.screen == null && minecraft.isWindowActive();
    }

    private static boolean sameItem(Minecraft minecraft) {
        return itemId.equals(itemId(minecraft.player.getItemInHand(hand)));
    }

    public static void extract(Minecraft minecraft, GuiGraphicsExtractor graphics) {
        if (!INTERACTION.isVisible() || entries.isEmpty() || minecraft.player == null) return;
        advanceAnimation();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int count = entries.size();
        ModeWheelMath.Layout layout = ModeWheelMath.layout(width, height, count);
        int cx = (int) Math.round(layout.centerX());
        int cy = (int) Math.round(layout.centerY());
        ItemStack stack = minecraft.player.getItemInHand(hand);
        boolean[] active = activeModes(stack);
        graphics.fill(0, 0, width, height, animatedColor(OVERLAY_COLOR));
        applyWheelTransform(graphics, cx, cy, INTERACTION.wheelScale());
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.backdropRadius()), animatedColor(BACKDROP_COLOR), 1);
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.outerRadius() + 1.0D), animatedColor(EDGE_COLOR), 1);
        drawRing(graphics, layout, active);
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.innerRadius() + 4.0D * layout.iconScale()), animatedColor(0xD0060310), 1);
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.hubRadius()), animatedColor(HUB_COLOR), 1);
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.hubInnerRadius()), animatedColor(HUB_INNER_COLOR), 1);

        for (int i = 0; i < count; i++) {
            double angle = ModeWheelMath.sectorCenterAngle(i, count);
            int x = cx + (int) Math.round(Math.cos(angle) * layout.nodeRadius());
            int y = cy + (int) Math.round(Math.sin(angle) * layout.nodeRadius());
            int iconCenterY = y - Math.max(6, (int) Math.round(15.0D * layout.iconScale()));
            Entry entry = entries.get(i);
            ItemStack modeIcon = modeIcon(stack, entry);
            renderItemScaled(graphics, modeIcon, x, iconCenterY, layout.iconScale() * (i == selected ? INTERACTION.hoverScale() : 1.0D));
            Component modeLabel = ModeWheelLabels.label(entry.mode());
            double labelScale = fitTextScale(minecraft, modeLabel, layout.textScale(), layout.nodeRadius() * 0.76D);
            drawCenteredScaled(graphics, minecraft, modeLabel, x, y + (int) Math.round(2.0D * layout.textScale()),
                    animatedColor(i == selected ? HOVER_LABEL_COLOR : LABEL_COLOR), labelScale);
            if (active[i]) drawCheck(graphics, minecraft, x + (int) Math.round(14.0D * layout.iconScale()),
                    iconCenterY - Math.max(1, (int) Math.round(2.0D * layout.iconScale())), layout);
        }

        drawCenteredScaled(graphics, minecraft, Component.literal("×"), cx, cy,
                animatedColor(MUTED_TEXT_COLOR), Math.max(0.85D, layout.textScale() * 1.55D),
                layout.hubRadius() * 1.05D);
        drawHandBadge(graphics, minecraft, stack, layout, cx, cy);
        popWheelTransform(graphics);
        if (INTERACTION.hasNoAvailableModeNotice()) {
            Component notice = Component.translatable("gui.avaritia.mode_wheel.no_available_mode");
            int noticeY = Math.min(height - 12, cy + (int) Math.round(layout.backdropRadius()) + 16);
            drawCenteredScaled(graphics, minecraft, notice, cx, noticeY,
                    HOVER_TEXT_COLOR, fitTextScale(minecraft, notice, layout.textScale(), layout.backdropRadius() * 1.8D));
        }
    }
    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        extract(Minecraft.getInstance(), graphics);
    }

    public static void registerHud() {
        try {
            Class<?> hudElement = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement");
            Object element = java.lang.reflect.Proxy.newProxyInstance(
                    ModeWheelClient.class.getClassLoader(),
                    new Class<?>[]{hudElement},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        if ("extractRenderState".equals(name) && args != null && args.length > 0 && args[0] instanceof GuiGraphicsExtractor graphics) {
                            extract(Minecraft.getInstance(), graphics);
                        } else if ("toString".equals(name)) {
                            return "AvaritiaModeWheelHud";
                        } else if ("hashCode".equals(name)) {
                            return System.identityHashCode(proxy);
                        } else if ("equals".equals(name)) {
                            return proxy == (args == null ? null : args[0]);
                        }
                        return null;
                    });
            Class<?> registry = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry");
            registry.getMethod("addLast", net.minecraft.resources.Identifier.class, hudElement)
                    .invoke(null, committee.nova.mods.avaritia.Const.rl("mode_wheel"), element);
        } catch (ReflectiveOperationException ignored) {
            // The target's Fabric API still exposes the HUD registry, but its callback shape differs by 26.x patch line.
        }
    }

    public static boolean onScroll(double amount) {
        if (!INTERACTION.isVisible() || amount == 0.0D) return false;
        if (!INTERACTION.isInteractive()) return true;
        Minecraft minecraft = Minecraft.getInstance();
        InteractionHand opposite = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (selectHand(minecraft, opposite)) {
            selected = -1;
            INTERACTION.beginHandSwitch();
        } else {
            INTERACTION.showNoAvailableModeNotice();
        }
        return true;
    }

    public static boolean onMouseButton(int rawButton, int action) {
        int button = ModeWheelInteraction.mouseButton(rawButton, InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOUSE_BUTTON_RIGHT);
        Minecraft minecraft = Minecraft.getInstance();
        if (!INTERACTION.isVisible()) {
            if (button == ModeWheelInteraction.MOUSE_RIGHT && action == ModeWheelInteraction.MOUSE_PRESS && isShiftDown(minecraft)) {
                return open(minecraft, true);
            }
            return false;
        }
        InteractionHand opposite = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ModeWheelInteraction.Event event = INTERACTION.onMouseButton(button, action, hasUsableHand(minecraft, opposite));
        if (event.switchHand()) {
            if (selectHand(minecraft, opposite)) {
                selected = -1;
                INTERACTION.selectionChanged();
            } else {
                INTERACTION.showNoAvailableModeNotice();
            }
        }
        if (event.confirm()) confirm(minecraft);
        return event.consumed();
    }

    private static boolean open(Minecraft minecraft, boolean shiftRightStartup) {
        if (!inGame(minecraft) || INTERACTION.isVisible()) return false;
        if (!selectHand(minecraft, InteractionHand.MAIN_HAND) && !selectHand(minecraft, InteractionHand.OFF_HAND)) return false;
        if (!INTERACTION.beginOpen(true, shiftRightStartup)) return false;
        lastFrameNanos = System.nanoTime();
        minecraft.mouseHandler.releaseMouse();
        updateSelection(minecraft);
        return true;
    }

    private static boolean selectHand(Minecraft minecraft, InteractionHand candidate) {
        ItemStack stack = minecraft.player.getItemInHand(candidate);
        String id = itemId(stack);
        ModeWheelCatalog.ItemSpec spec = ModeWheelCatalog.item(id).orElse(null);
        if (stack.isEmpty() || spec == null) return false;
        List<Entry> candidateEntries = flatten(spec);
        if (candidateEntries.isEmpty()) return false;
        hand = candidate;
        itemId = id;
        entries = candidateEntries;
        selected = -1;
        INTERACTION.selectionChanged();
        return true;
    }

    private static void updateSelection(Minecraft minecraft) {
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        ModeWheelMath.Layout layout = ModeWheelMath.layout(width, height, entries.size());
        double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        int nextSelected = ModeWheelMath.sector(x, y, layout.centerX(), layout.centerY(), entries.size(),
                layout.innerRadius(), layout.outerRadius(), layout.gapRadians());
        if (nextSelected != selected) INTERACTION.selectionChanged();
        selected = nextSelected;
    }

    private static void confirm(Minecraft minecraft) {
        if (!INTERACTION.isInteractive() || !inGame(minecraft) || !sameItem(minecraft)) {
            INTERACTION.beginCancel();
            return;
        }
        updateSelection(minecraft);
        if (selected < 0 || selected >= entries.size()) {
            INTERACTION.beginCancel();
            return;
        }
        Entry entry = entries.get(selected);
        CompoundTag tag = new CompoundTag();
        tag.putString("type", "mode_wheel_select");
        tag.putInt("hand", hand == InteractionHand.MAIN_HAND ? 0 : 1);
        tag.putString("item", itemId);
        tag.putString("group", entry.group());
        tag.putString("mode", entry.mode());
        NetworkHandler.sendNbtDataToServer(tag);
        INTERACTION.beginConfirm();
    }

    private static void finishClose(Minecraft minecraft) {
        INTERACTION.finishClose();
        selected = -1;
        entries = List.of();
        itemId = "";
        lastFrameNanos = 0L;
        if (inGame(minecraft) && !minecraft.mouseHandler.isMouseGrabbed()) minecraft.mouseHandler.grabMouse();
    }

    private static void applyWheelTransform(GuiGraphicsExtractor graphics, int cx, int cy, double scale) {
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) cx, (float) cy);
        graphics.pose().scale((float) scale, (float) scale);
        graphics.pose().translate((float) -cx, (float) -cy);
    }

    private static void popWheelTransform(GuiGraphicsExtractor graphics) {
        graphics.pose().popMatrix();
    }

    private static void drawHandBadge(GuiGraphicsExtractor graphics, Minecraft minecraft, ItemStack stack,
                                      ModeWheelMath.Layout layout, int cx, int cy) {
        Component handName = Component.translatable(hand == InteractionHand.MAIN_HAND
                ? "gui.avaritia.mode_wheel.main_hand" : "gui.avaritia.mode_wheel.off_hand");
        Component itemName = stack.getHoverName();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int badgeY = cy - (int) Math.round(layout.backdropRadius()) - 16;
        double offset = INTERACTION.handTransitionOffset();
        double alpha = INTERACTION.handTransitionOpacity();
        if (badgeY < 18) badgeY = cy + (int) Math.round(layout.backdropRadius()) + 16;

        double iconScale = Math.max(0.55D, layout.iconScale() * 0.72D);
        int iconSize = Math.max(8, (int) Math.round(16.0D * iconScale));
        double handScale = Math.max(0.55D, layout.textScale() * 0.70D);
        double handWidth = Math.max(1.0D, minecraft.font.width(handName)) * handScale;
        double maxItemWidth = Math.max(28.0D, Math.min(layout.backdropRadius() * 1.35D, width - 28.0D));
        double itemScale = fitTextScale(minecraft, itemName, layout.textScale(), maxItemWidth);
        double itemWidth = Math.max(1.0D, minecraft.font.width(itemName)) * itemScale;
        int gap = Math.max(5, (int) Math.round(6.0D * layout.textScale()));
        double maxTotalWidth = Math.max(iconSize + handWidth + 56.0D,
                Math.min(layout.backdropRadius() * 1.95D, width - 20.0D));
        if (iconSize + gap + itemWidth + gap + handWidth > maxTotalWidth) {
            itemScale = fitTextScale(minecraft, itemName, layout.textScale(),
                    Math.max(28.0D, maxTotalWidth - iconSize - gap * 2.0D - handWidth));
            itemWidth = Math.max(1.0D, minecraft.font.width(itemName)) * itemScale;
        }

        double totalWidth = iconSize + gap + itemWidth + gap + handWidth;
        int left = (int) Math.round(cx - totalWidth * 0.5D + offset);
        int iconX = left + iconSize / 2;
        int itemX = (int) Math.round(left + iconSize + gap + itemWidth * 0.5D);
        int handX = (int) Math.round(left + iconSize + gap + itemWidth + gap + handWidth * 0.5D);
        int panelLeft = Math.max(4, left - 5);
        int panelRight = Math.min(width - 4, left + (int) Math.ceil(totalWidth) + 5);
        int panelHalfHeight = Math.max(10, (int) Math.ceil(iconSize * 0.55D));
        int panelTop = badgeY - panelHalfHeight;
        int panelBottom = badgeY + panelHalfHeight + 1;
        graphics.fill(panelLeft, panelTop, panelRight, panelBottom, withAlpha(0xC4080614, alpha));
        graphics.fill(panelLeft, panelTop, panelRight, panelTop + 1, withAlpha(0xA6452471, alpha));
        graphics.fill(panelLeft, panelBottom - 1, panelRight, panelBottom, withAlpha(0x8F231342, alpha));
        renderItemScaled(graphics, stack, iconX, badgeY, iconScale);
        drawCenteredScaled(graphics, minecraft, itemName, itemX, badgeY,
                withAlpha(LABEL_COLOR, alpha), itemScale, maxItemWidth);
        drawCenteredScaled(graphics, minecraft, handName, handX, badgeY,
                withAlpha(CURRENT_TEXT_COLOR, alpha), handScale, handWidth + 2.0D);
    }

    private static void advanceAnimation() {
        long now = System.nanoTime();
        if (lastFrameNanos == 0L) lastFrameNanos = now;
        double deltaMs = Math.max(0.0D, Math.min(50.0D, (now - lastFrameNanos) / 1_000_000.0D));
        lastFrameNanos = now;
        INTERACTION.advance(deltaMs);
    }

    private static int animatedColor(int color) {
        return withAlpha(color, INTERACTION.overlayOpacity());
    }

    private static int withAlpha(int color, double opacity) {
        int alpha = (int) Math.round(((color >>> 24) & 0xFF) * Math.max(0.0D, Math.min(1.0D, opacity)));
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static boolean hasUsableHand(Minecraft minecraft, InteractionHand candidate) {
        if (minecraft.player == null) return false;
        ItemStack stack = minecraft.player.getItemInHand(candidate);
        ModeWheelCatalog.ItemSpec spec = ModeWheelCatalog.item(itemId(stack)).orElse(null);
        return !stack.isEmpty() && spec != null && !flatten(spec).isEmpty();
    }

    private static void drawRing(GuiGraphicsExtractor graphics, ModeWheelMath.Layout layout, boolean[] active) {
        int cx = (int) Math.round(layout.centerX());
        int cy = (int) Math.round(layout.centerY());
        int outer = (int) Math.ceil(layout.outerRadius());
        int cellSize = layout.cellSize();
        int count = entries.size();
        for (int row = -outer; row < outer; row += cellSize) {
            int runStart = 0;
            int runColor = 0;
            for (int column = -outer; column < outer; column += cellSize) {
                double x = cx + column + cellSize * 0.5D;
                double y = cy + row + cellSize * 0.5D;
                int sector = ModeWheelMath.sector(x, y, layout.centerX(), layout.centerY(), count,
                        layout.innerRadius(), layout.outerRadius(), layout.gapRadians());
                int color = sector < 0 ? 0 : sectorColor(sector, active);
                if (color != runColor) {
                    if (runColor != 0) graphics.fill(cx + runStart, cy + row, cx + column, cy + row + cellSize, runColor);
                    runStart = column;
                    runColor = color;
                }
            }
            if (runColor != 0) graphics.fill(cx + runStart, cy + row, cx + outer, cy + row + cellSize, runColor);
        }
    }

    private static int sectorColor(int sector, boolean[] active) {
        if (sector == selected) return animatedColor(HOVER_COLOR);
        return animatedColor(active[sector] ? ACTIVE_COLOR : NORMAL_COLOR);
    }

    private static void drawDisk(GuiGraphicsExtractor graphics, int cx, int cy, int radius, int color, int cellSize) {
        for (int row = -radius; row < radius; row += cellSize) {
            int half = (int) Math.sqrt(Math.max(0.0D, radius * (double) radius - (row + cellSize * 0.5D) * (row + cellSize * 0.5D)));
            graphics.fill(cx - half, cy + row, cx + half + 1, cy + row + cellSize, color);
        }
    }

    private static void drawCheck(GuiGraphicsExtractor graphics, Minecraft minecraft, int x, int y, ModeWheelMath.Layout layout) {
        int radius = Math.max(4, (int) Math.round(7.0D * layout.iconScale()));
        drawDisk(graphics, x, y, radius, animatedColor(0xFF080510), layout.cellSize());
        drawCenteredScaled(graphics, minecraft, Component.literal("✓"), x, y - Math.max(3, radius), animatedColor(CURRENT_TEXT_COLOR),
                layout.textScale(), radius * 1.8D);
    }

    private static ItemStack modeIcon(ItemStack source, Entry entry) {
        ModeWheelCatalog.IconSpec spec = ModeWheelCatalog.icon(itemId, entry.mode());
        if (!spec.itemState()) return fallbackIcon(source, spec.fallbackItemId());
        ItemStack icon = source.copy();
        CompoundTag root = icon.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag mode = root.getCompoundOrEmpty("mode");
        for (String modeId : ModeWheelCatalog.item(itemId).orElseThrow().modes()) mode.putBoolean(modeId, false);
        mode.putBoolean(entry.mode(), true);
        root.put("mode", mode);
        icon.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return icon;
    }

    private static ItemStack fallbackIcon(ItemStack source, String fallbackItemId) {
        net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryParse(fallbackItemId);
        net.minecraft.world.item.Item item = id == null
                ? null
                : BuiltInRegistries.ITEM.getOptional(id).orElse(net.minecraft.world.item.Items.AIR);
        return item == null || item == net.minecraft.world.item.Items.AIR ? source.copy() : new ItemStack(item);
    }

    private static void renderItemScaled(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, double scale) {
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale((float) scale, (float) scale);
        graphics.item(stack, -8, -8);
        graphics.pose().popMatrix();
    }

    private static void drawCenteredScaled(GuiGraphicsExtractor graphics, Minecraft minecraft, Component text, int x, int y,
                                           int color, double scale) {
        drawCenteredScaled(graphics, minecraft, text, x, y, color, scale, Double.POSITIVE_INFINITY);
    }

    private static void drawCenteredScaled(GuiGraphicsExtractor graphics, Minecraft minecraft, Component text, int x, int y,
                                           int color, double scale, double maxWidth) {
        double renderScale = fitTextScale(minecraft, text, scale, maxWidth);
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale((float) renderScale, (float) renderScale);
        graphics.centeredText(minecraft.font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    private static double fitTextScale(Minecraft minecraft, Component text, double scale, double maxWidth) {
        return ModeWheelMath.fitTextScale(minecraft.font.width(text), scale, maxWidth);
    }


    private static boolean[] activeModes(ItemStack stack) {
        boolean[] result = new boolean[entries.size()];
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return result;
        CompoundTag root = data.copyTag();
        CompoundTag mode = root.getCompoundOrEmpty("mode");
        for (int i = 0; i < entries.size(); i++) result[i] = mode.getBooleanOr(entries.get(i).mode(), false);
        return result;
    }

    private static int firstActive(boolean[] active) {
        for (int i = 0; i < active.length; i++) if (active[i]) return i;
        return -1;
    }

    private static boolean isShiftDown(Minecraft minecraft) {
        return InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_RSHIFT);
    }

    private static List<Entry> flatten(ModeWheelCatalog.ItemSpec spec) {
        List<Entry> result = new ArrayList<>();
        for (ModeWheelCatalog.ModeGroup group : spec.groups()) {
            for (String mode : group.modes()) result.add(new Entry(group.id(), mode));
        }
        return List.copyOf(result);
    }

    private static String itemId(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }
}
