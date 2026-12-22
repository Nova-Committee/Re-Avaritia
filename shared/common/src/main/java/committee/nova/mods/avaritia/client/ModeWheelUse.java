package committee.nova.mods.avaritia.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
//? if >=26.3 {
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLKeyboard;
//?}

/** Only the configured use action is suppressed. Other mappings on the same key still receive their events. */
public final class ModeWheelUse {
    private ModeWheelUse() { }

    public static void afterKey(Minecraft client, int action) {
        KeyMapping use = client.options.keyUse;
        //? if >=26.3 {
        // SDL queues synthetic KEY_UP before FOCUS_LOST. A fast switch back can even restore
        // native focus in the same pump. Leave this capture for the focus callback to resolve.
        if (action == InputConstants.RELEASE && ModeWheelClient.INTERACTION.capturedUse(use.saveString())
                && (SDLKeyboard.SDL_GetKeyboardFocus() != client.getWindow().handle()
                || SDLEvents.SDL_HasEvent(SDLEvents.SDL_EVENT_WINDOW_FOCUS_LOST))) return;
        //?}
        if (ModeWheelClient.INTERACTION.onUseKey(use.saveString(), action == InputConstants.RELEASE, client.isWindowActive())) {
            // Drain immediately: a repeat and its release can arrive between two ticks, after the wheel closed.
            while (use.consumeClick()) { }
        }
    }

    public static boolean blocksStart(KeyMapping use) {
        return ModeWheelClient.INTERACTION.blocksUse(use.saveString());
    }

    static void mouseRelease(KeyMapping use, int rawButton) {
        // The wheel consumes mouse releases too. Don't strand a press that began before it opened.
        if (InputConstants.Type.MOUSE.getOrCreate(rawButton).getName().equals(use.saveString())) use.setDown(false);
    }
}
