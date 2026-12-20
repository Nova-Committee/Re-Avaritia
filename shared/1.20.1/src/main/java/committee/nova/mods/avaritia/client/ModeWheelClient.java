package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** HUD-only mode wheel shared by Forge and Fabric 1.20.1 clients. */
public final class ModeWheelClient {
    private record Entry(String group, String mode) {
    }

    private static final String CATEGORY = "key.avaritia.categories";
    public static final KeyMapping KEY = new KeyMapping("key.avaritia.mode_wheel", InputConstants.KEY_G, CATEGORY);
    private static final double DEAD_ZONE = 28.0D;

    private static boolean open;
    private static boolean wasDown;
    private static boolean wasMouseDown;
    private static InteractionHand hand = InteractionHand.MAIN_HAND;
    private static String itemId = "";
    private static List<Entry> entries = List.of();
    private static int selected = -1;

    private ModeWheelClient() {
    }

    public static void tick(Minecraft minecraft) {
        boolean down = KEY.isDown();
        if (!down && wasDown && open) {
            confirm(minecraft);
        } else if (down && !wasDown && !open) {
            open(minecraft);
        }
        wasDown = down;

        if (!open) return;
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null || !minecraft.isWindowActive() || escapeDown(minecraft)) {
            cancel(minecraft);
            return;
        }
        ItemStack stack = minecraft.player.getItemInHand(hand);
        String currentId = itemId(stack);
        if (stack.isEmpty() || !currentId.equals(itemId) || !ModeWheelCatalog.item(currentId).isPresent()) {
            cancel(minecraft);
            return;
        }
        updateSelection(minecraft);
    }

    public static void render(Minecraft minecraft, GuiGraphics graphics) {
        if (!open || entries.isEmpty()) return;
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int cx = width / 2;
        int cy = height / 2;
        int radius = Math.min(108, Math.max(72, Math.min(width, height) / 5));

        graphics.fill(cx - 46, cy - 16, cx + 46, cy + 16, 0xD0101018);
        graphics.drawCenteredString(minecraft.font, Component.literal(hand == InteractionHand.MAIN_HAND ? "主手" : "副手"), cx, cy - 6, 0xFFFFFFFF);
        graphics.drawCenteredString(minecraft.font, minecraft.player == null ? Component.empty() : minecraft.player.getItemInHand(hand).getHoverName(), cx, cy + 22, 0xFFB8C7D9);

        int count = entries.size();
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i / count) - Math.PI / 2.0D;
            int x = cx + (int) (Math.cos(angle) * radius);
            int y = cy + (int) (Math.sin(angle) * radius);
            boolean active = i == selected;
            graphics.fill(x - 48, y - 12, x + 48, y + 12, active ? 0xE0684FD8 : 0xB0202430);
            graphics.drawCenteredString(minecraft.font, label(entries.get(i).mode()), x, y - 4, active ? 0xFFFFFFFF : 0xFFD6DCE8);
        }
        graphics.fill(cx - 29, cy - 29, cx + 29, cy + 29, 0xB0282C36);
        graphics.drawCenteredString(minecraft.font, Component.literal("中心取消"), cx, cy - 4, 0xFFB8C7D9);
    }

    public static void onScroll(double amount) {
        if (!open || amount == 0.0D) return;
        InteractionHand opposite = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        Minecraft minecraft = Minecraft.getInstance();
        if (selectHand(minecraft, opposite)) selected = -1;
    }

    public static void onMouseButton(int button, int action) {
        if (open && button == 0 && action == 0) confirm(Minecraft.getInstance());
    }

    private static void open(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) return;
        if (!selectHand(minecraft, InteractionHand.MAIN_HAND) && !selectHand(minecraft, InteractionHand.OFF_HAND)) return;
        open = true;
        wasMouseDown = false;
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
        ItemStack stack = minecraft.player.getItemInHand(hand);
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        double x = minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getWidth();
        double y = minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getHeight();
        selected = ModeWheelMath.sector(x, y, width / 2.0D, height / 2.0D, entries.size(), DEAD_ZONE);
        if (selected < 0) return;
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

    private static void cancel(Minecraft minecraft) {
        close(minecraft);
    }

    private static void close(Minecraft minecraft) {
        if (!open) return;
        open = false;
        wasMouseDown = false;
        selected = -1;
        entries = List.of();
        itemId = "";
        if (minecraft.mouseHandler.isMouseGrabbed()) return;
        minecraft.mouseHandler.grabMouse();
    }

    private static boolean escapeDown(Minecraft minecraft) {
        return InputConstants.isKeyDown(minecraft.getWindow().getWindow(), 256);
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
        String value = mode;
        int last = value.lastIndexOf('_');
        if (last >= 0 && last + 1 < value.length()) value = value.substring(last + 1);
        return Component.literal(value.replace('_', ' '));
    }
}
