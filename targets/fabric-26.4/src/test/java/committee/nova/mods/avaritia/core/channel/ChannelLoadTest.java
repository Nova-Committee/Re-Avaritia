package committee.nova.mods.avaritia.core.channel;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChannelLoadTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void preservesOpaqueEnergyKeysWithoutConvertingThemToFE() throws IOException {
        ServerChannel original = new ServerChannel();
        long large = 9_007_199_254_740_993L;
        assertEquals(large, original.addEnergy("legacy.RF", large));
        assertEquals(Long.MAX_VALUE, original.addEnergy("other:energy", Long.MAX_VALUE));
        CompoundTag saved = original.saveData();
        ServerChannel loaded = new ServerChannel(saved);
        ServerChannelManager.requireCompleteChannel(saved, loaded.saveData());
        assertEquals(2, loaded.getChannelSize());
        assertEquals(0, loaded.addEnergy("other:energy", 1L));
        assertEquals(0, loaded.extractEnergy(1, false));
        assertFalse(loaded.isDirtyForSave());
        assertEquals(17, loaded.receiveEnergy(17, false));
        assertEquals(17, loaded.extractEnergy(20, false));
        assertEquals(saved, loaded.saveData());
        loaded.removeEnergy("legacy.RF", 3L);
        assertEquals(large - 3, loaded.getRealEnergyAmount("legacy.RF"));
        assertEquals(0, loaded.getRealFEAmount());
    }

    @Test
    void rejectsNonpositiveEnergyWithoutCreatingEntriesOrMarkingDirty() {
        ServerChannel channel = new ServerChannel();
        for (int amount : new int[]{0, -1}) {
            assertEquals(0, channel.addEnergy(amount));
            assertEquals(0L, channel.addEnergy((long) amount));
            assertEquals(0L, channel.addEnergy("legacy.RF", amount));
        }
        assertTrue(channel.isEmpty());
        assertFalse(channel.isDirtyForSave());
    }

    @Test
    void acceptsOmittedFieldsAndEmptyGeneration() throws IOException {
        CompoundTag source = new CompoundTag();
        source.putString("name", "旧频道");
        source.putString("generation", "");
        CompoundTag energy = new CompoundTag();
        energy.putLong("avaritia:forge_energy", Long.MAX_VALUE);
        source.put("energies", energy);
        CompoundTag encoded = source.copy();
        encoded.remove("generation");
        encoded.put("items", new CompoundTag());
        encoded.put("fluids", new CompoundTag());
        ServerChannelManager.requireCompleteChannel(source, encoded);
        source.putString("generation", "existing");
        assertThrows(IOException.class, () -> ServerChannelManager.requireCompleteChannel(source, encoded));
    }

    @Test
    void namesTheMissingEntryBeforePublishingPartialStorage() {
        for (String field : List.of("items", "fluids", "energies")) {
            CompoundTag source = new CompoundTag();
            CompoundTag entries = new CompoundTag();
            entries.putLong("test:available", 19L);
            source.put(field, entries);
            CompoundTag encoded = source.copy();
            entries.putLong("test:missing", 13L);
            IOException fault = assertThrows(IOException.class,
                    () -> ServerChannelManager.requireCompleteChannel(source, encoded));
            assertTrue(fault.getMessage().contains(field + " entry test:missing"));
            entries.putString("test:missing", "13");
            assertThrows(IOException.class, () -> ServerChannelManager.requireCompleteChannel(source, encoded));
            source.putString(field, "invalid");
            assertThrows(IOException.class, () -> ServerChannelManager.requireCompleteChannel(source, encoded));
        }
    }
}
