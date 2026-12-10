package committee.nova.mods.avaritia.util;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Replaces a complete storage file after its writer has closed successfully. */
public final class AtomicStorageFile {
    private AtomicStorageFile() {}

    public static void write(Path target, Writer writer) throws IOException {
        write(target, writer, Files::move);
    }

    static void write(Path target, Writer writer, Move move) throws IOException {
        Path directory = target.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "." + target.getFileName() + ".", ".tmp");
        try {
            writer.write(temporary);
            try (FileChannel file = FileChannel.open(temporary, java.nio.file.StandardOpenOption.WRITE)) {
                file.force(true);
            }
            try {
                move.apply(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                move.apply(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException | Error failure) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }

    @FunctionalInterface
    public interface Writer {
        void write(Path path) throws IOException;
    }

    @FunctionalInterface
    interface Move {
        void apply(Path source, Path target, CopyOption... options) throws IOException;
    }
}
