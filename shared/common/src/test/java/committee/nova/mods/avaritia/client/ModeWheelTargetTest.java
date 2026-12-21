package committee.nova.mods.avaritia.client;

import com.google.gson.JsonParser;
import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelInteraction;
import net.minecraft.world.InteractionHand;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ModeWheelTargetTest {
    private static ModeWheelTarget shield(int slot, InteractionHand hand) {
        return ModeWheelTarget.resolve(slot, hand, "avaritia", "infinity_shield");
    }

    @Test
    void allCataloguePathsRequireTheActualNamespace() {
        for (var hand : InteractionHand.values()) {
            for (String path : ModeWheelCatalog.items().keySet()) {
                assertNotNull(ModeWheelTarget.resolve(0, hand, "avaritia", path));
                assertNull(ModeWheelTarget.resolve(0, hand, "othermod", path));
            }
            assertNull(ModeWheelTarget.resolve(0, hand, "avaritia", "unknown"));
        }
    }

    @Test
    void changingSlotCancelsEvenOffHandAndEvenOnTheReleaseTick() {
        for (var hand : InteractionHand.values()) {
            var target = shield(0, hand);
            var wheel = new ModeWheelInteraction();
            wheel.sampleKey(true, true);
            wheel.beginOpen(true);
            wheel.advance(110);
            if (hand == InteractionHand.OFF_HAND) wheel.beginHandSwitch();
            assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, target.equals(shield(1, hand))));
            assertEquals(ModeWheelInteraction.Phase.CANCELLING, wheel.phase());
            assertFalse(wheel.onMouseButton(0, 0, true).confirm());
        }
    }

    @Test
    void reReadingTheSameTargetSurvivesSyncAndAnInternalHandSwitchRebinds() {
        var main = shield(5, InteractionHand.MAIN_HAND);
        var off = shield(5, main.opposite());
        assertNotEquals(main, off);
        assertNotEquals(main, ModeWheelTarget.resolve(5, main.hand(), "avaritia", "infinity_pickaxe"));
        assertEquals(main, shield(5, off.opposite()));
        var wheel = new ModeWheelInteraction();
        wheel.sampleKey(true, true);
        wheel.beginOpen(true);
        wheel.advance(110);
        assertTrue(wheel.onMouseButton(1, 1, true).switchHand());
        assertEquals(ModeWheelInteraction.KeyAction.CONFIRM, wheel.sampleKey(false, off.equals(shield(5, off.hand()))));
    }

    @Test
    void wheelInputHooksAreRegisteredExactlyOnceOnTheClient() throws IOException {
        var stream = getClass().getResourceAsStream("/avaritia.mixins.json");
        assertNotNull(stream);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var config = JsonParser.parseReader(reader).getAsJsonObject();
            for (String hook : new String[]{"ModeWheelSwapMixin", "ModeWheelFocusMixin", "ModeWheelKeyboardMixin", "ModeWheelUseMixin"}) {
                assertEquals(1, config.getAsJsonArray("client").asList().stream()
                        .filter(e -> e.getAsString().endsWith(hook)).count(), hook);
                assertFalse(config.getAsJsonArray("mixins").asList().stream()
                        .anyMatch(e -> e.getAsString().endsWith(hook)), hook);
            }
        }
    }
}
