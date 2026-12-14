package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.util.AtomicStorageFile;
import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = Const.MOD_ID)
public final class ServerChestManager {
    private static volatile ServerChestManager instance;

    private final MinecraftServer server;
    private final Path saveDataPath;
    private final Map<UUID, Map<UUID, ServerChestHandler>> chestList = new HashMap<>();

    private ServerChestManager(MinecraftServer server) {
        this.server = server;
        this.saveDataPath = server.getWorldPath(LevelResource.ROOT).resolve("data/avaritia/infinity_chest");
        load();
    }

    @Nullable
    public static ServerChestManager getInstance() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            Const.LOGGER.warn("Infinity chest manager requested without a running server");
            return null;
        }
        ServerChestManager current = instance;
        if (current == null || current.server != server) {
            synchronized (ServerChestManager.class) {
                current = instance;
                if (current == null || current.server != server) {
                    if (current != null) {
                        current.release();
                        instance = null;
                    }
                    current = new ServerChestManager(server);
                    instance = current;
                }
            }
        }
        return current;
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        synchronized (ServerChestManager.class) {
            if (instance != null) {
                instance.release();
                instance = null;
            }
            instance = new ServerChestManager(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save event) {
        ServerChestManager current = instance;
        if (current != null && event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            current.save();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        var current = instance;
        if (current != null && current.server == event.getServer()) {
            current.save();
            current.release();
            instance = null;
        }
    }

    // Startup failure skips the ordinary stopping event. Never save a partially started world.
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        var current = instance;
        if (current != null && current.server == event.getServer()) {
            current.release();
            instance = null;
        }
    }

    private void load() {
        try {
            Files.createDirectories(saveDataPath);
            try (var owners = Files.list(saveDataPath)) {
                owners.filter(Files::isDirectory)
                        .filter(path -> path.getFileName().toString().matches(StorageUtils.OWNER_DIRECTORY_REGEX))
                        .forEach(this::loadOwner);
            }
            Const.LOGGER.debug("Loaded {} infinity chest owner directories", chestList.size());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load infinity chest data from " + saveDataPath, exception);
        }
    }

    private void loadOwner(Path ownerPath) {
        UUID owner = UUID.fromString(ownerPath.getFileName().toString());
        Map<UUID, ServerChestHandler> channels = new HashMap<>();
        boolean newlyRecognized = !ownerPath.getFileName().toString().matches(StorageUtils.UUID_REGEX);
        try (var files = Files.list(ownerPath)) {
            files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().matches(
                            "^([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\\.dat$"))
                    .forEach(path -> loadChannel(channels, path, newlyRecognized));
        } catch (IOException exception) {
            throw new RuntimeException("Failed to enumerate infinity chest owner directory " + ownerPath, exception);
        }
        chestList.put(owner, channels);
    }

    private void loadChannel(Map<UUID, ServerChestHandler> channels, Path channelPath, boolean newlyRecognized) {
        String fileName = channelPath.getFileName().toString();
        UUID channelId = UUID.fromString(fileName.substring(0, fileName.length() - 4));
        try {
            CompoundTag data = NbtIo.readCompressed(channelPath, NbtAccounter.unlimitedHeap());
            ServerChestHandler channel = new ServerChestHandler(server, data);
            // Never expose mutable storage when the manager cannot safely persist it.
            if (!channel.isLoadComplete()
                    || (newlyRecognized && !StorageUtils.preservesChestEntries(data, channel.storageItems.size()))) {
                throw new IOException("Incomplete storage data in " + channelPath);
            }
            channels.put(channelId, channel);
            Const.LOGGER.debug("Loaded infinity chest channel {}", channelPath);
        } catch (IOException | RuntimeException exception) {
            throw new RuntimeException("Failed to load infinity chest channel " + channelPath, exception);
        }
    }

    private void save() {
        chestList.forEach((owner, channels) -> channels.forEach((id, channel) -> {
            if (!channel.isDirtyForSave()) return;
            Path path = saveDataPath.resolve(owner.toString()).resolve(id + ".dat");
            try {
                AtomicStorageFile.write(path, temporary -> NbtIo.writeCompressed(channel.buildData(), temporary));
                channel.markSaved();
            } catch (IOException | RuntimeException exception) {
                Const.LOGGER.error("Failed to save chest data at {}", path, exception);
            }
        }));
    }

    public ServerChestHandler getOrCreateChest(UUID owner, UUID channelId) {
        if (owner == null || channelId == null) {
            throw new IllegalArgumentException("Infinity chest owner and channel id must be non-null");
        }
        return chestList.computeIfAbsent(owner, ignored -> new HashMap<>())
                .computeIfAbsent(channelId, ignored -> new ServerChestHandler(server));
    }

    public ServerChestHandler getChest(UUID owner, UUID channelId) {
        return getOrCreateChest(owner, channelId);
    }

    public void ensurePlacedChest(UUID owner, UUID channelId) {
        chestList.computeIfAbsent(owner, ignored -> new HashMap<>()).computeIfAbsent(channelId, ignored -> {
            var chest = new ServerChestHandler(server);
            chest.markCreated();
            return chest;
        });
    }

    public boolean tryRemoveChest(ServerPlayer player, UUID channelId) {
        Map<UUID, ServerChestHandler> channels = chestList.get(player.getUUID());
        if (channels == null) {
            return false;
        }
        ServerChestHandler channel = channels.get(channelId);
        if (channel == null || !channel.isEmpty()) {
            return false;
        }
        try {
            Files.deleteIfExists(saveDataPath.resolve(player.getUUID().toString()).resolve(channelId + ".dat"));
        } catch (IOException exception) {
            Const.LOGGER.error("Failed to delete empty chest {}", channelId, exception);
            return false;
        }
        channels.remove(channelId);
        channel.setRemoved();
        return true;
    }

    private void release() {
        chestList.values().forEach(channels -> channels.values().forEach(ServerChestHandler::setRemoved));
        chestList.clear();
    }
}
