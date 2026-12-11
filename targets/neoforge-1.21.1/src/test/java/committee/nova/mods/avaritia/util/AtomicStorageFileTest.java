package committee.nova.mods.avaritia.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AtomicStorageFileTest {
    @TempDir Path directory;

    @Test
    void replacesOnlyAfterTheCompleteWriterReturns() throws IOException {
        Path target = Files.writeString(directory.resolve("channel.dat"), "old record");
        AtomicStorageFile.write(target, temporary -> {
            assertEquals(target.getParent(), temporary.getParent());
            Files.writeString(temporary, "new record");
            assertEquals("old record", Files.readString(target));
        });
        assertEquals("new record", Files.readString(target));
        assertOnlyTargetRemains(target);
    }

    @Test
    void retriesWithoutAtomicMoveAndKeepsTheCompleteData() throws IOException {
        Path target = Files.writeString(directory.resolve("chest.dat"), "old record");
        AtomicInteger attempts = new AtomicInteger();
        AtomicStorageFile.write(target, temporary -> Files.writeString(temporary, "new record"),
                (source, destination, options) -> {
                    if (attempts.incrementAndGet() == 1) {
                        assertEquals(List.of(StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING), List.of(options));
                        throw new AtomicMoveNotSupportedException(source.toString(), destination.toString(), "test provider");
                    }
                    assertEquals(List.of(StandardCopyOption.REPLACE_EXISTING), List.of(options));
                    Files.move(source, destination, options);
                });
        assertEquals(2, attempts.get());
        assertEquals("new record", Files.readString(target));
        assertOnlyTargetRemains(target);
    }

    @Test
    void leavesThePreviousFileAndCleansTheTemporaryOnWriterOrMoveFailure() throws IOException {
        Path target = Files.writeString(directory.resolve("UserCache.dat"), "old record");
        assertThrows(IOException.class, () -> AtomicStorageFile.write(target, temporary -> {
            Files.writeString(temporary, "partial");
            throw new IOException("writer interrupted");
        }));
        assertThrows(IOException.class, () -> AtomicStorageFile.write(target,
                temporary -> Files.writeString(temporary, "new record"),
                (source, destination, options) -> { throw new IOException("move interrupted"); }));
        assertEquals("old record", Files.readString(target));
        assertOnlyTargetRemains(target);
    }

    private void assertOnlyTargetRemains(Path target) throws IOException {
        try (var files = Files.list(directory)) {
            assertEquals(List.of(target), files.toList());
        }
    }
}
