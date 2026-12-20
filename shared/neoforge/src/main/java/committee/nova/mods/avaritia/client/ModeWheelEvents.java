package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.Const;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/** Input bridge for the HUD wheel, kept outside the loader-specific client classes. */
@EventBusSubscriber(modid = Const.MOD_ID, value = Dist.CLIENT)
public final class ModeWheelEvents {
    private ModeWheelEvents() {
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        ModeWheelClient.onScroll(event.getScrollDeltaY());
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        ModeWheelClient.onMouseButton(event.getButton(), event.getAction());
    }
}
