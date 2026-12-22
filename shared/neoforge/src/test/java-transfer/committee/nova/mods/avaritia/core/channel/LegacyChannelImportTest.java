package committee.nova.mods.avaritia.core.channel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LegacyChannelImportTest {
    private static final UUID OWNER = UUID.fromString("b07dc401-34d7-3f22-8339-000000000010");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0009-01ab23456789");

    @Test
    void reservationsIncludeUnreadableFilesAndLaterIdsButNotFreeSlots(@TempDir Path root) throws IOException {
        var directory = Files.createDirectory(root.resolve(OWNER.toString()));
        Files.createFile(directory.resolve("0.dat"));
        Files.createFile(directory.resolve("2.dat"));
        Files.createFile(directory.resolve("9999.dat"));
        Files.createFile(directory.resolve("1.dat.tmp"));
        var batch = new LegacyChannelImport();
        batch.scan(root);
        assertTrue(batch.reserved(new ChannelInfo(OWNER, 0)));
        assertTrue(batch.reserved(new ChannelInfo(OWNER, 2)));
        assertTrue(batch.reserved(new ChannelInfo(OWNER, 9999)));
        assertFalse(batch.reserved(new ChannelInfo(OWNER, 1)));
        assertFalse(batch.reserved(new ChannelInfo(OTHER, 0)));
    }

    @Test
    void incompleteOwnerDoesNotBlockUnrelatedPlayers(@TempDir Path root) throws IOException {
        Files.createFile(root.resolve(OWNER.toString()));
        var batch = new LegacyChannelImport();
        batch.scan(root);
        assertTrue(batch.reserved(new ChannelInfo(OWNER, 1)));
        assertFalse(batch.reserved(new ChannelInfo(OTHER, 1)));
    }

    @Test
    void unreadableRootAndAbsentRootAreDifferent(@TempDir Path root) throws IOException {
        var batch = new LegacyChannelImport();
        var path = root.resolve("tesseract");
        batch.scan(path);
        assertFalse(batch.reserved(new ChannelInfo(OWNER, 0)));
        Files.createFile(path);
        batch.scan(path);
        assertTrue(batch.reserved(new ChannelInfo(OWNER, 0)));
        assertTrue(batch.reserved(new ChannelInfo(OTHER, 5)));
    }
}
