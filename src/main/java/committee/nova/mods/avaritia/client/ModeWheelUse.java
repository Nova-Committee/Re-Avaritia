package committee.nova.mods.avaritia.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Only the configured use action is suppressed. Other mappings on the same key still receive their events. */
public final class ModeWheelUse {
    private ModeWheelUse() { }

    public static void afterKey(Minecraft client, int action) {
        KeyMapping use = client.options.keyUse;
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
