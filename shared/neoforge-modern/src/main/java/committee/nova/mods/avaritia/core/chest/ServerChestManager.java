package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.Const;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.UUID;
import java.util.regex.Pattern;

/** 绑定当前服务端实例的无限箱 {@link InfinityChestSavedData} 门面。 */
public final class ServerChestManager {
    private static final Pattern CHANNEL_FILE = Pattern.compile(
            "^([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\\.dat$");

    private static ServerChestManager instance;

    private final MinecraftServer server;
    private final InfinityChestSavedData savedData;

    private ServerChestManager(MinecraftServer server) {
        this.server = server;
        this.savedData = server.overworld().getDataStorage().computeIfAbsent(InfinityChestSavedData.TYPE);
        if (!savedData.isUnavailable()) importLegacyFiles();
    }

    public static ServerChestManager get(MinecraftServer server) {
        if (instance == null || instance.server != server) {
            if (instance != null) {
                instance.releaseResources();
            }
            instance = new ServerChestManager(server);
        }
        return instance;
    }

    public static void release(MinecraftServer server) {
        if (instance != null && instance.server == server) {
            instance.releaseResources();
            instance = null;
        }
    }

    public static @Nullable ServerChestManager getInstance() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : get(server);
    }

    /** A missing address is creatable. An unavailable address returns a removed, zero-slot handle. */
    public @Nullable ServerChestHandler findChest(UUID owner, UUID channelId) {
        return savedData.get(owner, channelId);
    }

    public ServerChestHandler getOrCreateChest(UUID owner, UUID channelId) {
        if (owner == null || channelId == null) {
            throw new IllegalArgumentException("Infinity chest owner and channel id must be non-null");
        }
        return savedData.getOrCreate(owner, channelId);
    }

    private void importLegacyFiles() {
        if (savedData.legacyImported()) {
            return;
        }
        Path root = server.getWorldPath(LevelResource.ROOT).resolve("data/avaritia/infinity_chest");
        if (Files.notExists(root)) {
            savedData.markLegacyImported();
            return;
        }

        try (var owners = Files.list(root)) {
            for (Path ownerPath : owners.toList()) {
                UUID owner;
                try {
                    owner = UUID.fromString(ownerPath.getFileName().toString());
                } catch (IllegalArgumentException ignored) {
                    continue;
                }
                importOwner(owner, ownerPath);
            }
        } catch (IOException | UncheckedIOException exception) {
            savedData.pendingImports.reserveAll();
            Const.LOGGER.error("Failed to enumerate legacy infinity chest data at {}", root, exception);
        }

        if (savedData.pendingImports.isEmpty()) {
            savedData.markLegacyImported();
        } else {
            Const.LOGGER.warn("Legacy infinity chest import remains pending; source files were left untouched");
        }
    }

    private void importOwner(UUID owner, Path ownerPath) {
        int existing = 0;
        try (var files = Files.list(ownerPath)) {
            for (Path channelPath : files.toList()) {
                var matcher = CHANNEL_FILE.matcher(channelPath.getFileName().toString());
                if (!matcher.matches()) continue;
                UUID channel = UUID.fromString(matcher.group(1));
                if (savedData.contains(owner, channel)) {
                    // The modern chest may already have legitimate transactions, even if empty.
                    existing++;
                    continue;
                }
                try {
                    if (!Files.readAttributes(channelPath, BasicFileAttributes.class).isRegularFile()) {
                        throw new IOException("Expected a regular chest file");
                    }
                    CompoundTag tag = NbtIo.readCompressed(channelPath, NbtAccounter.unlimitedHeap());
                    var decoded = LegacyChestReader.read(server, tag);
                    if (savedData.importIfAbsent(owner, channel, decoded)) {
                        Const.LOGGER.info("Imported legacy infinity chest channel {}", channelPath);
                    }
                } catch (Exception exception) {
                    savedData.pendingImports.reserve(owner, channel);
                    Const.LOGGER.error("Failed to import legacy infinity chest channel {}", channelPath, exception);
                }
            }
        } catch (IOException | UncheckedIOException exception) {
            savedData.pendingImports.reserveOwner(owner);
            Const.LOGGER.error("Failed to enumerate legacy infinity chest owner directory {}", ownerPath, exception);
        }
        if (existing > 0) {
            Const.LOGGER.warn("Kept {} existing infinity chests instead of reimporting files from {}. "
                    + "Check historical inventory discrepancies manually.", existing, ownerPath);
        }
    }

    private void releaseResources() {
        savedData.release();
    }
}
