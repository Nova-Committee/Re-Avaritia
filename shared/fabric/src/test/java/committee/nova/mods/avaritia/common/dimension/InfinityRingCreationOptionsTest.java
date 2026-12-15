package committee.nova.mods.avaritia.common.dimension;

import committee.nova.mods.avaritia.common.net.C2SInfinityRingPack;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InfinityRingCreationOptionsTest {
    private static final UUID OWNER = new UUID(1L, 2L);

    @Test
    void oldSettingsDefaultOnAndRoundTripIndependentChoices() {
        InfinityRingSettings legacy = InfinityRingSettings.load(new CompoundTag());
        assertTrue(legacy.generateStructures);
        assertTrue(legacy.mobSpawning);
        for (boolean structures : new boolean[]{false, true}) {
            for (boolean naturalSpawning : new boolean[]{false, true}) {
                InfinityRingSettings settings = new InfinityRingSettings();
                settings.terrain = InfinityRingSettings.Terrain.FLAT;
                settings.generateStructures = structures;
                settings.mobSpawning = naturalSpawning;
                InfinityRingSettings decoded = InfinityRingSettings.load(settings.save());
                assertEquals(InfinityRingSettings.Terrain.FLAT, decoded.terrain);
                assertEquals(structures, decoded.generateStructures);
                assertEquals(naturalSpawning, decoded.mobSpawning);
            }
        }
    }

    @Test
    void creationPacketKeepsOldPrefixAndRoundTripsBothFlags() {
        for (boolean structures : new boolean[]{false, true}) {
            for (boolean naturalSpawning : new boolean[]{false, true}) {
                C2SInfinityRingPack request = new C2SInfinityRingPack(C2SInfinityRingPack.CREATE,
                        2, 1, 1, 2, "", OWNER, structures, naturalSpawning);
                assertCreationRoundTrip(request, structures, naturalSpawning);
            }
        }
    }

    @Test
    void olderCreatePayloadDecodesAsOnAndOtherActionsHaveNoSuffix() {
        FriendlyByteBuf old = buffer();
        FriendlyByteBuf control = buffer();
        try {
            old.writeVarInt(C2SInfinityRingPack.CREATE);
            writeLegacyFields(old);
            assertCreationRoundTrip(read(old), true, true);
            assertFalse(old.isReadable());

            write(control, new C2SInfinityRingPack(C2SInfinityRingPack.SET_MODES, 2, 1, 1, 2, "", OWNER));
            assertEquals(C2SInfinityRingPack.SET_MODES, control.readVarInt());
            assertLegacyFields(control);
            assertFalse(control.isReadable());
        } finally {
            old.release();
            control.release();
        }
    }

    private static void assertCreationRoundTrip(C2SInfinityRingPack packet, boolean structures, boolean naturalSpawning) {
        FriendlyByteBuf first = buffer();
        FriendlyByteBuf second = buffer();
        try {
            write(first, packet);
            write(second, read(first));
            assertFalse(first.isReadable());
            assertEquals(C2SInfinityRingPack.CREATE, second.readVarInt());
            assertLegacyFields(second);
            assertEquals(structures, second.readBoolean());
            assertEquals(naturalSpawning, second.readBoolean());
            assertFalse(second.isReadable());
        } finally {
            first.release();
            second.release();
        }
    }

    private static void writeLegacyFields(FriendlyByteBuf buf) {
        buf.writeVarInt(2);
        buf.writeVarInt(1);
        buf.writeVarInt(1);
        buf.writeVarInt(2);
        buf.writeUtf("");
        buf.writeUUID(OWNER);
    }

    private static void assertLegacyFields(FriendlyByteBuf buf) {
        assertEquals(2, buf.readVarInt());
        assertEquals(1, buf.readVarInt());
        assertEquals(1, buf.readVarInt());
        assertEquals(2, buf.readVarInt());
        assertEquals("", buf.readUtf());
        assertEquals(OWNER, buf.readUUID());
    }

    private static FriendlyByteBuf buffer() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    private static void write(FriendlyByteBuf buf, C2SInfinityRingPack packet) {
        packet.write(buf);
    }

    private static C2SInfinityRingPack read(FriendlyByteBuf buf) {
        return new C2SInfinityRingPack(buf);
    }
}
