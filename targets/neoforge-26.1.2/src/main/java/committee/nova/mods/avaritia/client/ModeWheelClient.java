package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import committee.nova.mods.avaritia.common.mode.ModeWheelInteraction;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** HUD-only radial mode wheel shared by Fabric 26.3 and 26.4. */
public final class ModeWheelClient {
    private static final int OVERLAY_COLOR = 0x5202050C;
    private static final ModeWheelSurface SURFACE = new ModeWheelSurface();
    public static final KeyMapping KEY = new KeyMapping("key.avaritia.mode_wheel", InputConstants.Type.KEYSYM, InputConstants.KEY_G, AvaritiaClient.KEY_CATEGORY);
    private static final ModeWheelInteraction INTERACTION = new ModeWheelInteraction();
    private static long lastFrameNanos;
    private static ModeWheelTarget target;
    private static ModeWheelMenu menu;
    private static int selected = -1;

    private ModeWheelClient() {
    }

    public static void tick(Minecraft minecraft) {
        boolean inGame = inGame(minecraft);
        boolean valid = inGame && (!INTERACTION.isInteractive() || sameTarget(minecraft));
        ModeWheelInteraction.KeyAction action = ModeWheelFocus.sample(minecraft, INTERACTION, KEY, valid);
        if (INTERACTION.isFinished() || (!inGame && INTERACTION.isVisible())) finishClose(minecraft);
        if (action == ModeWheelInteraction.KeyAction.OPEN) open(minecraft, false);
        else if (action == ModeWheelInteraction.KeyAction.CONFIRM) confirm(minecraft, false);
        else if (action == ModeWheelInteraction.KeyAction.REARM) menu.newKeyPress();
        else if (INTERACTION.isInteractive()) updateSelection(minecraft);
    }

    public static void onWindowFocus(Minecraft minecraft, boolean focused) {
        if (focused) {
            ModeWheelFocus.resume(INTERACTION, KEY);
        } else {
            INTERACTION.loseFocus(KEY.isDown());
            if (INTERACTION.isVisible()) finishClose(minecraft);
        }
    }

    public static boolean onEscape() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.screen == null && INTERACTION.onEscape();
    }

    private static boolean inGame(Minecraft minecraft) {
        return minecraft.player != null && minecraft.level != null && minecraft.screen == null && minecraft.isWindowActive();
    }

    public static void onExternalSwap() {
        if (!INTERACTION.isInteractive()) return;
        target = null;
        INTERACTION.beginCancel();
    }

    private static boolean sameTarget(Minecraft minecraft) {
        return target != null && target.equals(ModeWheelTarget.read(minecraft, target.hand()));
    }

    private static boolean canInteract(Minecraft minecraft) {
        if (!INTERACTION.isInteractive()) return false;
        if (inGame(minecraft) && sameTarget(minecraft)) return true;
        INTERACTION.beginCancel();
        return false;
    }

    public static void extract(Minecraft minecraft, GuiGraphicsExtractor graphics) {
        if (!INTERACTION.isVisible() || menu == null || minecraft.player == null) return;
        advanceAnimation();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int count = menu.size();
        ModeWheelMath.Layout layout = ModeWheelMath.layout(width, height, count);
        int cx = (int) Math.round(layout.centerX());
        int cy = (int) Math.round(layout.centerY());
        if (!sameTarget(minecraft)) return;
        ItemStack stack = minecraft.player.getItemInHand(target.hand());
        boolean[] saved = ModeWheelSavedState.read(target.item(), stack);
        boolean[] active = menu.active(saved);
        var hud = new ModeWheelHud(graphics, minecraft, INTERACTION, layout);
        graphics.fill(0, 0, width, height, animatedColor(OVERLAY_COLOR));
        applyWheelTransform(graphics, cx, cy, INTERACTION.wheelScale());
        drawSurface(graphics, cx, cy, minecraft.getWindow().getGuiScale(), layout, active);
        hud.page(menu, target, stack, saved, active);
        popWheelTransform(graphics);
        hud.notice();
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
        Minecraft minecraft = Minecraft.getInstance();
        if (!canInteract(minecraft)) return true;
        InteractionHand opposite = target.opposite();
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
        if (!canInteract(minecraft)) return true;
        InteractionHand opposite = target.opposite();
        ModeWheelInteraction.Event event = INTERACTION.onMouseButton(button, action, hasUsableHand(minecraft, opposite));
        if (event.switchHand()) {
            if (selectHand(minecraft, opposite)) {
                selected = -1;
                INTERACTION.selectionChanged();
            } else {
                INTERACTION.showNoAvailableModeNotice();
            }
        }
        if (button == ModeWheelInteraction.MOUSE_LEFT && action == ModeWheelInteraction.MOUSE_PRESS) menu.press();
        if (event.confirm()) confirm(minecraft, true);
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
        ModeWheelTarget next = ModeWheelTarget.read(minecraft, candidate);
        if (next == null) return false;
        target = next;
        menu = new ModeWheelMenu(next.item());
        selected = -1;
        INTERACTION.selectionChanged();
        return true;
    }

    private static void updateSelection(Minecraft minecraft) {
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        ModeWheelMath.Layout layout = ModeWheelMath.layout(width, height, menu.size());
        double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        int nextSelected = menu.point(x, y, layout);
        if (nextSelected != selected) INTERACTION.selectionChanged();
        selected = nextSelected;
    }

    private static void confirm(Minecraft minecraft, boolean click) {
        if (!canInteract(minecraft)) return;
        updateSelection(minecraft);
        var action = menu.activate(click);
        if (action == ModeWheelMenu.Action.PAGE) {
            selected = -1;
            INTERACTION.selectionChanged();
        } else if (action == ModeWheelMenu.Action.CANCEL) {
            INTERACTION.beginCancel();
        }
        if (action != ModeWheelMenu.Action.SELECT) return;
        var entry = menu.entry(menu.selected());
        CompoundTag tag = new CompoundTag();
        tag.putString("type", "mode_wheel_select");
        tag.putInt("hand", target.hand() == InteractionHand.MAIN_HAND ? 0 : 1);
        tag.putString("item", target.item().itemId());
        tag.putString("group", entry.group());
        tag.putString("mode", entry.mode());
        NetworkHandler.sendNbtDataToServer(tag);
        INTERACTION.beginConfirm();
    }

    private static void finishClose(Minecraft minecraft) {
        INTERACTION.finishClose();
        selected = -1;
        menu = null;
        target = null;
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
        ModeWheelTarget next = ModeWheelTarget.read(minecraft, candidate);
        return next != null;
    }

    private static void drawSurface(GuiGraphicsExtractor graphics, int cx, int cy, double guiScale,
                                    ModeWheelMath.Layout layout, boolean[] active) {
        float pixel = (float) (1.0D / guiScale);
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) cx, (float) cy);
        graphics.pose().scale(pixel, pixel);
        SURFACE.draw(graphics::fill, layout, guiScale, active, selected, INTERACTION.overlayOpacity());
        popWheelTransform(graphics);
    }

    private static boolean isShiftDown(Minecraft minecraft) {
        return InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_RSHIFT);
    }

}
