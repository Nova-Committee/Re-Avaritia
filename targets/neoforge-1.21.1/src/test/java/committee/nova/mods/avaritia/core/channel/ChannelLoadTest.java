package committee.nova.mods.avaritia.core.channel;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChannelLoadTest {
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
