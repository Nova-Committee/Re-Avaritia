package committee.nova.mods.avaritia.client.screen;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static committee.nova.mods.avaritia.client.screen.TesseractOwnerTooltip.resolve;
import static org.junit.jupiter.api.Assertions.*;

class TesseractOwnerTooltipTest {
    private static final UUID A = UUID.fromString("05cb6a46-4cd2-35e9-ab58-820bf483aab6");
    private static final UUID B = UUID.fromString("9c37ca95-9f50-3bc9-a5ce-aed39139d7cf");
    private static final UUID C = UUID.fromString("c0000000-0000-0000-0000-000000000000");
    private static final UUID PUBLIC = UUID.fromString("32283731-bbef-487c-bb69-c7e32f84ed27");

    @Test
    void onlyTheDeviceOwnerMaySupplyAName() {
        var owner = resolve(A, PUBLIC, A, "ActualOwner");
        assertNull(owner.key());
        assertEquals("ActualOwner", owner.value());
        var unavailable = resolve(A, PUBLIC, null, null);
        assertEquals("gui.avaritia.owner.unavailable", unavailable.key());
        assertEquals("05cb6a46", unavailable.value());
        assertEquals(unavailable, resolve(A, PUBLIC, B, "Visitor"));
        assertEquals(unavailable, resolve(A, PUBLIC, C, "ChannelOwner"));
        assertEquals(unavailable, resolve(A, PUBLIC, A, " "));
        assertEquals(unavailable, resolve(A, PUBLIC, A, null));
    }

    @Test
    void publicAndMissingIdentitiesNeverUsePlayerNames() {
        assertEquals("gui.avaritia.owner.public", resolve(PUBLIC, PUBLIC, PUBLIC, "[Avaritia]").key());
        assertNull(resolve(PUBLIC, PUBLIC, B, "Visitor").value());
        assertEquals("gui.avaritia.owner.unknown", resolve(null, PUBLIC, B, "Visitor").key());
        assertEquals("gui.avaritia.owner.unknown", resolve(new UUID(0, 0), PUBLIC, null, null).key());
    }

    @Test
    void eachMenuAndRosterUpdateUsesItsOwnIdentity() {
        var first = resolve(A, PUBLIC, A, "Before");
        assertEquals(first, resolve(A, PUBLIC, A, "Before"));
        assertNotEquals(first, resolve(A, PUBLIC, null, null));
        assertEquals("After", resolve(A, PUBLIC, A, "After").value());
        assertEquals("Visitor", resolve(B, PUBLIC, B, "Visitor").value());
        assertEquals("9c37ca95", resolve(B, PUBLIC, A, "After").value());
    }
}
