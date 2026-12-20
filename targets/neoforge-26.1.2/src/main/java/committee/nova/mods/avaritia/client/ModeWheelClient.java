package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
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
    private static final int LABEL_COLOR = 0xFFE8DFF4;
    private static final int HOVER_LABEL_COLOR = 0xFFFFF3FF;
    private static final int CURRENT_TEXT_COLOR = 0xFF86E0DE;
    private static final int HOVER_TEXT_COLOR = 0xFFE5B4FF;
    private static final int MUTED_TEXT_COLOR = 0xFFC6B8D0;

    public static final KeyMapping KEY = new KeyMapping("key.avaritia.mode_wheel", InputConstants.Type.KEYSYM, InputConstants.KEY_G, AvaritiaClient.KEY_CATEGORY);
    private static boolean open;
    private static boolean wasDown;
    private static InteractionHand hand = InteractionHand.MAIN_HAND;
    private static String itemId = "";
    private static List<Entry> entries = List.of();
    private static int selected = -1;

    private ModeWheelClient() {
    }

    public static void tick(Minecraft minecraft) {
        boolean down = KEY.isDown();
        if (!down && wasDown && open) confirm(minecraft);
        else if (down && !wasDown && !open) open(minecraft);
        wasDown = down;
        if (!open) return;
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null || !minecraft.isWindowActive() || escapeDown(minecraft)) {
            close(minecraft);
            return;
        }
        ItemStack stack = minecraft.player.getItemInHand(hand);
        String current = itemId(stack);
        if (stack.isEmpty() || !current.equals(itemId) || ModeWheelCatalog.item(current).isEmpty()) {
            close(minecraft);
            return;
        }
        updateSelection(minecraft);
    }

    public static void extract(Minecraft minecraft, GuiGraphicsExtractor graphics) {
        if (!open || entries.isEmpty() || minecraft.player == null) return;
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int count = entries.size();
        ModeWheelMath.Layout layout = ModeWheelMath.layout(width, height, count);
        int cx = (int) Math.round(layout.centerX());
        int cy = (int) Math.round(layout.centerY());
        ItemStack stack = minecraft.player.getItemInHand(hand);
        boolean[] active = activeModes(stack);

        graphics.fill(0, 0, width, height, OVERLAY_COLOR);
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.backdropRadius()), BACKDROP_COLOR, layout.cellSize());
        drawRing(graphics, layout, active);
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.innerRadius() + 4.0D * layout.iconScale()), 0xD0060310, layout.cellSize());
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.hubRadius()), HUB_COLOR, layout.cellSize());
        drawDisk(graphics, cx, cy, (int) Math.ceil(layout.hubInnerRadius()), HUB_INNER_COLOR, layout.cellSize());

        for (int i = 0; i < count; i++) {
            double angle = ModeWheelMath.sectorCenterAngle(i, count);
            int x = cx + (int) Math.round(Math.cos(angle) * layout.nodeRadius());
            int y = cy + (int) Math.round(Math.sin(angle) * layout.nodeRadius());
            int iconCenterY = y - Math.max(6, (int) Math.round(15.0D * layout.iconScale()));
            renderItemScaled(graphics, stack, x, iconCenterY, layout.iconScale());
            Component modeLabel = label(entries.get(i).mode());
            double labelScale = fitTextScale(minecraft, modeLabel, layout.textScale(), layout.nodeRadius() * 0.76D);
            drawCenteredScaled(graphics, minecraft, modeLabel, x, y + (int) Math.round(2.0D * layout.textScale()),
                    i == selected ? HOVER_LABEL_COLOR : LABEL_COLOR, labelScale);
            if (active[i]) drawCheck(graphics, minecraft, x + (int) Math.round(14.0D * layout.iconScale()),
                    iconCenterY - Math.max(1, (int) Math.round(2.0D * layout.iconScale())), layout);
        }

        Component handName = Component.literal(hand == InteractionHand.MAIN_HAND ? "主手" : "副手");
        drawCenteredScaled(graphics, minecraft, handName, cx, cy - (int) Math.round(layout.hubRadius() * 0.60D),
                CURRENT_TEXT_COLOR, layout.textScale());
        drawCenteredScaled(graphics, minecraft, stack.getHoverName(), cx, cy - (int) Math.round(layout.hubRadius() * 0.30D),
                LABEL_COLOR, fitTextScale(minecraft, stack.getHoverName(), layout.textScale(), layout.hubRadius() * 1.65D));
        int statusIndex = selected >= 0 ? selected : firstActive(active);
        Component status = statusIndex >= 0 ? label(entries.get(statusIndex).mode()) : Component.literal("未设置");
        drawCenteredScaled(graphics, minecraft, status, cx, cy + (int) Math.round(layout.hubRadius() * 0.02D),
                selected >= 0 ? HOVER_TEXT_COLOR : CURRENT_TEXT_COLOR,
                fitTextScale(minecraft, status, layout.textScale(), layout.hubRadius() * 1.65D));
        Component cancel = Component.literal("中心取消");
        drawCenteredScaled(graphics, minecraft, cancel, cx, cy + (int) Math.round(layout.hubRadius() * 0.48D),
                MUTED_TEXT_COLOR, fitTextScale(minecraft, cancel, layout.textScale(), layout.hubRadius() * 1.65D));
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

    public static void onScroll(double amount) {
        if (open && amount != 0.0D) {
            InteractionHand opposite = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (selectHand(Minecraft.getInstance(), opposite)) selected = -1;
        }
    }

    public static void onMouseButton(int button, int action) {
        if (open && button == 0 && action == 0) confirm(Minecraft.getInstance());
    }

    private static void open(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) return;
        if (!selectHand(minecraft, InteractionHand.MAIN_HAND) && !selectHand(minecraft, InteractionHand.OFF_HAND)) return;
        open = true;
        minecraft.mouseHandler.releaseMouse();
        updateSelection(minecraft);
    }

    private static boolean selectHand(Minecraft minecraft, InteractionHand candidate) {
        ItemStack stack = minecraft.player.getItemInHand(candidate);
        String id = itemId(stack);
        ModeWheelCatalog.ItemSpec spec = ModeWheelCatalog.item(id).orElse(null);
        if (stack.isEmpty() || spec == null) return false;
        hand = candidate;
        itemId = id;
        entries = flatten(spec);
        selected = -1;
        return !entries.isEmpty();
    }

    private static void updateSelection(Minecraft minecraft) {
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        ModeWheelMath.Layout layout = ModeWheelMath.layout(width, height, entries.size());
        double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        selected = ModeWheelMath.sector(x, y, layout.centerX(), layout.centerY(), entries.size(),
                layout.innerRadius(), layout.outerRadius(), layout.gapRadians());
    }
    private static void confirm(Minecraft minecraft) {
        if (selected >= 0 && selected < entries.size() && minecraft.player != null) {
            Entry entry = entries.get(selected);
            CompoundTag tag = new CompoundTag();
            tag.putString("type", "mode_wheel_select");
            tag.putInt("hand", hand == InteractionHand.MAIN_HAND ? 0 : 1);
            tag.putString("item", itemId);
            tag.putString("group", entry.group());
            tag.putString("mode", entry.mode());
            NetworkHandler.sendNbtDataToServer(tag);
        }
        close(minecraft);
    }

    private static void close(Minecraft minecraft) {
        if (!open) return;
        open = false;
        selected = -1;
        entries = List.of();
        itemId = "";
        if (!minecraft.mouseHandler.isMouseGrabbed()) minecraft.mouseHandler.grabMouse();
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
        if (sector == selected) return HOVER_COLOR;
        return active[sector] ? ACTIVE_COLOR : NORMAL_COLOR;
    }

    private static void drawDisk(GuiGraphicsExtractor graphics, int cx, int cy, int radius, int color, int cellSize) {
        for (int row = -radius; row < radius; row += cellSize) {
            int half = (int) Math.sqrt(Math.max(0.0D, radius * (double) radius - (row + cellSize * 0.5D) * (row + cellSize * 0.5D)));
            graphics.fill(cx - half, cy + row, cx + half + 1, cy + row + cellSize, color);
        }
    }

    private static void drawCheck(GuiGraphicsExtractor graphics, Minecraft minecraft, int x, int y, ModeWheelMath.Layout layout) {
        int radius = Math.max(4, (int) Math.round(7.0D * layout.iconScale()));
        drawDisk(graphics, x, y, radius, 0xFF080510, layout.cellSize());
        drawCenteredScaled(graphics, minecraft, Component.literal("✓"), x, y - Math.max(3, radius), CURRENT_TEXT_COLOR,
                layout.textScale(), radius * 1.8D);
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
        double textWidth = Math.max(1.0D, minecraft.font.width(text));
        double renderScale = Math.max(0.55D, Math.min(scale, maxWidth / textWidth));
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale((float) renderScale, (float) renderScale);
        graphics.centeredText(minecraft.font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    private static double fitTextScale(Minecraft minecraft, Component text, double scale, double maxWidth) {
        return Math.max(0.55D, Math.min(scale, maxWidth / Math.max(1.0D, minecraft.font.width(text))));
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

    private static boolean escapeDown(Minecraft minecraft) {
        return InputConstants.isKeyDown(minecraft.getWindow(), 256);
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

    private static Component label(String mode) {
        return Component.translatable("tooltip.avaritia.tool." + mode);
    }
}
