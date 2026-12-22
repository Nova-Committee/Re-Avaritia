package committee.nova.mods.avaritia.core.channel;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** Index all legacy identities before decoding. A failed batch reserves even the healthy files. */
final class LegacyChannelImport {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Pattern FILE = Pattern.compile("(0|[1-9][0-9]{0,3})\\.dat");
    private final Map<ChannelInfo, Path> files = new LinkedHashMap<>();
    private final Set<UUID> incompleteOwners = new HashSet<>();
    private boolean incompleteRoot;
    private boolean ambiguous;

    boolean reserved(ChannelInfo reference) {
        return incompleteRoot || incompleteOwners.contains(reference.owner()) || files.containsKey(reference);
    }

    void run(Path root, TesseractSavedData target) {
        if (target.legacyImported()) return;
        scan(root);
        var staged = new ArrayList<StoredChannel>();
        int conflicts = 0;
        for (var entry : files.entrySet()) {
            var reference = entry.getKey();
            if (target.channels(reference.owner()).containsKey(reference.id())) {
                conflicts++;
                continue;
            }
            try {
                staged.add(LegacyChannelReader.read(reference, entry.getValue()));
            } catch (IOException failure) {
                LOGGER.error("Failed to read legacy Tesseract channel {}", entry.getValue(), failure);
            }
        }
        int missing = files.size() - conflicts;
        if (incompleteRoot || !incompleteOwners.isEmpty() || ambiguous || staged.size() != missing) {
            LOGGER.warn("Legacy Tesseract import will retry on restart. Added 0, conflicts {}, deferred {} known channels, incomplete root {}, incomplete owners {}",
                    conflicts, missing, incompleteRoot, incompleteOwners.size());
            return;
        }
        int added = 0;
        for (StoredChannel stored : staged) {
            target.importChannel(stored);
            added++;
        }
        target.markLegacyImported();
        files.clear();
        LOGGER.info("Legacy Tesseract import complete. Added {}, conflicts {}, deferred 0", added, conflicts);
    }

    void scan(Path root) {
        files.clear();
        incompleteOwners.clear();
        incompleteRoot = false;
        ambiguous = false;
        if (Files.notExists(root, LinkOption.NOFOLLOW_LINKS)) return;
        try (var owners = Files.list(root)) {
            for (Path ownerPath : owners.toList()) {
                String name = ownerPath.getFileName().toString();
                UUID owner;
                try {
                    owner = UUID.fromString(name);
                } catch (IllegalArgumentException ignored) {
                    if (Files.isRegularFile(ownerPath) && !name.endsWith(".dat")) continue;
                    if (Files.isDirectory(ownerPath)) {
                        try (var children = Files.list(ownerPath)) {
                            if (children.noneMatch(path -> path.getFileName().toString().endsWith(".dat"))) continue;
                        }
                    }
                    incompleteRoot = true;
                    LOGGER.error("Cannot identify legacy Tesseract owner at {}", ownerPath);
                    continue;
                }
                if (!owner.toString().equalsIgnoreCase(name)) {
                    incompleteOwners.add(owner);
                    LOGGER.error("Ambiguous legacy Tesseract owner at {}", ownerPath);
                    continue;
                }
                scanOwner(owner, ownerPath);
            }
        } catch (IOException | RuntimeException failure) {
            incompleteRoot = true;
            LOGGER.error("Cannot enumerate legacy Tesseract root {}", root, failure);
        }
    }

    private void scanOwner(UUID owner, Path directory) {
        try (var children = Files.list(directory)) {
            for (Path file : children.toList()) {
                String name = file.getFileName().toString();
                if (!name.endsWith(".dat")) continue;
                var match = FILE.matcher(name);
                if (!match.matches() || !Files.isRegularFile(file)) {
                    incompleteOwners.add(owner);
                    LOGGER.error("Cannot identify legacy Tesseract channel at {}", file);
                    continue;
                }
                var reference = new ChannelInfo(owner, Integer.parseInt(match.group(1)));
                Path previous = files.putIfAbsent(reference, file);
                if (previous != null) {
                    ambiguous = true;
                    LOGGER.error("Duplicate legacy Tesseract channel at {} and {}", previous, file);
                }
            }
        } catch (IOException | RuntimeException failure) {
            incompleteOwners.add(owner);
            LOGGER.error("Cannot enumerate legacy Tesseract owner {}", directory, failure);
        }
    }
}
