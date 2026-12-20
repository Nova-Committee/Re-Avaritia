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

    private static final double INNER_RADIUS = 56.0D;
    private static final double OUTER_RADIUS = 164.0D;
    private static final double NODE_RADIUS = (INNER_RADIUS + OUTER_RADIUS) * 0.5D;
    private static final double GAP_RADIANS = 0.018D;
    private static final int CELL_SIZE = 2;
    private static final int BACKDROP_COLOR = 0xC0080D1C;
    private static final int NORMAL_COLOR = 0xB0202942;
    private static final int ACTIVE_COLOR = 0xD02C9AA0;
    private static final int HOVER_COLOR = 0xE06F46D9;
    private static final int HUB_COLOR = 0xE0141D31;
    private static final int HUB_INNER_COLOR = 0xEE1B263E;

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
        int cx = width / 2;
        int cy = height / 2;
        ItemStack stack = minecraft.player.getItemInHand(hand);
        boolean[] active = activeModes(stack);

        graphics.fill(0, 0, width, height, 0x42000000);
        drawDisk(graphics, cx, cy, (int) OUTER_RADIUS + 10, BACKDROP_COLOR);
        drawRing(graphics, cx, cy, active);
        drawDisk(graphics, cx, cy, (int) INNER_RADIUS + 4, 0xD00B1225);
        drawDisk(graphics, cx, cy, 48, HUB_COLOR);
        drawDisk(graphics, cx, cy, 41, HUB_INNER_COLOR);

        int count = entries.size();
        for (int i = 0; i < count; i++) {
            double angle = ModeWheelMath.sectorCenterAngle(i, count);
            int x = cx + (int) Math.round(Math.cos(angle) * NODE_RADIUS);
            int y = cy + (int) Math.round(Math.sin(angle) * NODE_RADIUS);
            graphics.item(stack, x - 8, y - 23);
            graphics.centeredText(minecraft.font, label(entries.get(i).mode()), x, y + 2,
                    i == selected ? 0xFFFFFFFF : 0xFFE4E8F4);
            if (active[i]) drawCheck(graphics, minecraft, x + 14, y - 17);
        }

        graphics.centeredText(minecraft.font, Component.literal(hand == InteractionHand.MAIN_HAND ? "主手" : "副手"), cx, cy - 30, 0xFF8FF4E7);
        graphics.centeredText(minecraft.font, stack.getHoverName(), cx, cy - 16, 0xFFFFFFFF);
        int statusIndex = selected >= 0 ? selected : firstActive(active);
        Component status = statusIndex >= 0 ? label(entries.get(statusIndex).mode()) : Component.literal("未设置");
        graphics.centeredText(minecraft.font, status, cx, cy + 1, selected >= 0 ? 0xFFE6B5FF : 0xFF9DEBE0);
        graphics.centeredText(minecraft.font, Component.literal("中心取消"), cx, cy + 23, 0xFFB9C4D8);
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
        double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        selected = ModeWheelMath.sector(x, y, width / 2.0D, height / 2.0D, entries.size(), INNER_RADIUS, OUTER_RADIUS, GAP_RADIANS);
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

    private static void drawRing(GuiGraphicsExtractor graphics, int cx, int cy, boolean[] active) {
        int outer = (int) OUTER_RADIUS;
        int count = entries.size();
        for (int row = -outer; row < outer; row += CELL_SIZE) {
            int runStart = 0;
            int runColor = 0;
            for (int column = -outer; column < outer; column += CELL_SIZE) {
                double x = cx + column + CELL_SIZE * 0.5D;
                double y = cy + row + CELL_SIZE * 0.5D;
                int sector = ModeWheelMath.sector(x, y, cx, cy, count, INNER_RADIUS, OUTER_RADIUS, GAP_RADIANS);
                int color = sector < 0 ? 0 : sectorColor(sector, active);
                if (color != runColor) {
                    if (runColor != 0) graphics.fill(cx + runStart, cy + row, cx + column, cy + row + CELL_SIZE, runColor);
                    runStart = column;
                    runColor = color;
                }
            }
            if (runColor != 0) graphics.fill(cx + runStart, cy + row, cx + outer, cy + row + CELL_SIZE, runColor);
        }
    }

    private static int sectorColor(int sector, boolean[] active) {
        if (sector == selected) return HOVER_COLOR;
        return active[sector] ? ACTIVE_COLOR : NORMAL_COLOR;
    }

    private static void drawDisk(GuiGraphicsExtractor graphics, int cx, int cy, int radius, int color) {
        for (int row = -radius; row < radius; row += CELL_SIZE) {
            int half = (int) Math.sqrt(Math.max(0.0D, radius * (double) radius - (row + CELL_SIZE * 0.5D) * (row + CELL_SIZE * 0.5D)));
            graphics.fill(cx - half, cy + row, cx + half + 1, cy + row + CELL_SIZE, color);
        }
    }

    private static void drawCheck(GuiGraphicsExtractor graphics, Minecraft minecraft, int x, int y) {
        drawDisk(graphics, x, y, 7, 0xFF08161E);
        graphics.centeredText(minecraft.font, Component.literal("✓"), x, y - 5, 0xFF8FF4E7);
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
