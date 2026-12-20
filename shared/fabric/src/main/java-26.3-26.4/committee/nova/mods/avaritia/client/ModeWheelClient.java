package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import com.mojang.blaze3d.platform.InputConstants;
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

/** HUD-only mode wheel shared by Fabric 26.3 and 26.4. */
public final class ModeWheelClient {
    private record Entry(String group, String mode) {
    }

    public static final KeyMapping KEY = new KeyMapping("key.avaritia.mode_wheel", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, AvaritiaClient.KEY_CATEGORY);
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
        if (!down && wasDown && open) confirm(minecraft);
        else if (down && !wasDown && !open) open(minecraft);
        wasDown = down;
        if (!open) return;
        if (minecraft.player == null || minecraft.level == null || minecraft.gui.screen() != null || !minecraft.isWindowActive() || escapeDown(minecraft)) {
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
        if (!open || entries.isEmpty()) return;
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int cx = width / 2;
        int cy = height / 2;
        int radius = Math.min(108, Math.max(72, Math.min(width, height) / 5));
        graphics.fill(cx - 46, cy - 16, cx + 46, cy + 16, 0xD0101018);
        graphics.centeredText(minecraft.font, Component.literal(hand == InteractionHand.MAIN_HAND ? "主手" : "副手"), cx, cy - 6, 0xFFFFFFFF);
        graphics.centeredText(minecraft.font, minecraft.player == null ? Component.empty() : minecraft.player.getItemInHand(hand).getHoverName(), cx, cy + 22, 0xFFB8C7D9);
        int count = entries.size();
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count - Math.PI / 2.0D;
            int x = cx + (int) (Math.cos(angle) * radius);
            int y = cy + (int) (Math.sin(angle) * radius);
            boolean active = i == selected;
            graphics.fill(x - 48, y - 12, x + 48, y + 12, active ? 0xE0684FD8 : 0xB0202430);
            graphics.centeredText(minecraft.font, label(entries.get(i).mode()), x, y - 4, active ? 0xFFFFFFFF : 0xFFD6DCE8);
        }
        graphics.fill(cx - 29, cy - 29, cx + 29, cy + 29, 0xB0282C36);
        graphics.centeredText(minecraft.font, Component.literal("中心取消"), cx, cy - 4, 0xFFB8C7D9);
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
        if (minecraft.player == null || minecraft.level == null || minecraft.gui.screen() != null) return;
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
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        selected = ModeWheelMath.sector(x, y, width / 2.0D, height / 2.0D, entries.size(), DEAD_ZONE);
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
        wasMouseDown = false;
        selected = -1;
        entries = List.of();
        itemId = "";
        if (!minecraft.mouseHandler.isMouseGrabbed()) minecraft.mouseHandler.grabMouse();
    }

    private static boolean escapeDown(Minecraft minecraft) {
        return InputConstants.isKeyDown(256);
    }

    private static List<Entry> flatten(ModeWheelCatalog.ItemSpec spec) {
        List<Entry> result = new ArrayList<>();
        for (ModeWheelCatalog.ModeGroup group : spec.groups()) for (String mode : group.modes()) result.add(new Entry(group.id(), mode));
        return List.copyOf(result);
    }

    private static String itemId(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    private static Component label(String mode) {
        int last = mode.lastIndexOf('_');
        String value = last >= 0 ? mode.substring(last + 1) : mode;
        return Component.literal(value.replace('_', ' '));
    }
}
