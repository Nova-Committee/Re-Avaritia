package committee.nova.mods.avaritia.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sun.jna.Pointer;
import com.sun.jna.platform.unix.X11;
import committee.nova.mods.avaritia.common.mode.ModeWheelInteraction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.Platform;
//? if >=26.3 {
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
//?} else {
/*import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeX11;
*///?}

/** A focus reset can release a mapping even though the user never released its key. */
final class ModeWheelFocus {
    private ModeWheelFocus() { }

    static void resumeUse(ModeWheelInteraction wheel, KeyMapping use) {
        if (wheel.capturedUse(use.saveString()) && !held(use)) wheel.onUseKey(use.saveString(), true, true);
    }

    static void resume(ModeWheelInteraction wheel, KeyMapping binding) {
        if (wheel.waitingForRelease()) wheel.resumeKey(held(binding));
    }

    static ModeWheelInteraction.KeyAction sample(Minecraft client, ModeWheelInteraction wheel, KeyMapping binding, boolean valid) {
        if (!client.isWindowActive()) return ModeWheelInteraction.KeyAction.NONE;
        if (wheel.takeMouseRestore() && valid && !wheel.isVisible() && !client.mouseHandler.isMouseGrabbed()) {
            client.mouseHandler.grabMouse();
        }
        //? if >=26.3 {
        // A brief focus bounce can reset SDL before auto-repeat starts. No second KEY_UP then follows.
        if (!client.options.keyUse.isDown()) resumeUse(wheel, client.options.keyUse);
        //?}
        if (!binding.isDown()) resume(wheel, binding);
        return wheel.sampleKey(binding.isDown(), valid);
    }

    private static boolean held(KeyMapping binding) {
        var key = InputConstants.getKey(binding.saveString());
        if (key.getType() == InputConstants.Type.MOUSE || key == InputConstants.UNKNOWN) return binding.isDown();
        // X11 can report the first auto-repeat as PRESS after clearing the window's cached key state.
        // Only test the configured binding on the game's own display while focused and awaiting release.
        if (Platform.get() == Platform.LINUX) {
            try {
                Boolean down = x11Held(key);
                if (down != null) return down;
            } catch (LinkageError | RuntimeException ignored) {
                // A custom window backend may not expose native X11 access.
            }
        }
        //? if >=26.3 {
        return InputConstants.isKeyDown(key.getValue());
        //?} else {
        /*return binding.isDown();
        *///?}
    }

    private static Boolean x11Held(InputConstants.Key key) {
        //? if >=26.3 {
        if (!"x11".equals(SDLVideo.SDL_GetCurrentVideoDriver())) return null;
        int properties = SDLVideo.SDL_GetWindowProperties(Minecraft.getInstance().getWindow().handle());
        long handle = SDLProperties.SDL_GetPointerProperty(properties, SDLVideo.SDL_PROP_WINDOW_X11_DISPLAY_POINTER, 0);
        //?} else {
        /*if (GLFW.Functions.GetPlatform != 0 ? GLFW.glfwGetPlatform() != GLFW.GLFW_PLATFORM_X11
                : !GLFW.glfwGetVersionString().contains("X11")) return null;
        long handle = GLFWNativeX11.glfwGetX11Display();
        *///?}
        if (handle == 0) return null;
        var display = new X11.Display();
        display.setPointer(new Pointer(handle));
        //? if >=26.3 {
        int scan = key.getValue();
        X11.KeySym symbol;
        if (scan >= InputConstants.KEY_F1 && scan <= InputConstants.KEY_F12) {
            symbol = X11.INSTANCE.XStringToKeysym("F" + (scan - InputConstants.KEY_F1 + 1));
        } else {
            int value = SDLKeyboard.SDL_GetKeyFromScancode(scan, (short) 0, false);
            if (value < 32 || value > 0xff) return null;
            symbol = new X11.KeySym(value);
        }
        int code = Byte.toUnsignedInt(X11.INSTANCE.XKeysymToKeycode(display, symbol));
        //?} else {
        /*int code = key.getType() == InputConstants.Type.SCANCODE ? key.getValue() : GLFW.glfwGetKeyScancode(key.getValue());
        *///?}
        if (code <= 0 || code >= 256) return null;
        byte[] state = new byte[32];
        if (X11.INSTANCE.XQueryKeymap(display, state) == 0) return null;
        return (state[code / 8] & (1 << (code % 8))) != 0;
    }
}
