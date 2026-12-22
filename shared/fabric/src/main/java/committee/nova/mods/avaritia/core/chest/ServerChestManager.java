package committee.nova.mods.avaritia.core.chest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.util.AtomicStorageFile;
import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.nbt.CompoundTag;
//? if >=26.3 {
import net.minecraft.nbt.NbtAccounter;
//?}
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.UUID;

/**
 * @author cnlimiter
 */
public class ServerChestManager {
    private static final Logger LOGGER = LogManager.getLogger();

    private static volatile ServerChestManager instance;

    @Nullable
    public static ServerChestManager getInstance() {
        if (instance == null) {
            MinecraftServer server = committee.nova.mods.avaritia.core.io.StorageLifecycle.getServer();
            if (server == null) {
                LOGGER.warn("[ServerChestManager] getInstance() called but no server is running (client-side?). Returning null.");
                return null;
            }
            synchronized (ServerChestManager.class) {
                if (instance == null) {
                    instance = new ServerChestManager(server);
                }
            }
        }
        return instance;
    }

    private static void newInstance(MinecraftServer server) {
        if (instance == null) {
            synchronized (ServerChestManager.class) {
                if (instance == null) instance = new ServerChestManager(server);
            }
        }
    }

    public static void onServerLoad(MinecraftServer server) {
        newInstance(server);
    }

    private File saveDataPath;
    private boolean loadSuccess = true;
    private final MinecraftServer server;
    private final HashMap<UUID, HashMap<UUID, ServerChestHandler>> chestList = new HashMap<>();

    public void onLevelSave(MinecraftServer server) {
        save(server);
    }

    public void onServerDown(MinecraftServer server) {
        this.save(server);
        discard(server);
    }

    public static synchronized void discard(MinecraftServer server) {
        if (instance == null || instance.server != server) return;
        instance = null;
    }

    private ServerChestManager(MinecraftServer server) {
        this.server = server;
        this.load();
    }

    private void load() {
        this.saveDataPath = new File(server.getWorldPath(LevelResource.ROOT).toFile(), "data/avaritia/infinity_chest");
        File source = saveDataPath;
        try {
            if (!saveDataPath.exists()) saveDataPath.mkdirs();
            File[] channelDirs = saveDataPath.listFiles(pathname -> pathname.isDirectory() && pathname.getName()
                    .matches(StorageUtils.OWNER_DIRECTORY_REGEX));
            if (channelDirs == null) throw new IOException("Cannot list storage owners in " + saveDataPath);
            for (File dir : channelDirs) {
                UUID player = UUID.fromString(dir.getName());
                File[] channels = dir.listFiles(pathname -> pathname.isFile() && pathname.getName().matches("^([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\\.dat$"));
                if (channels == null) throw new IOException("Cannot list storage files in " + dir);
                boolean newlyRecognized = !dir.getName().matches(StorageUtils.UUID_REGEX);
                HashMap<UUID, ServerChestHandler> playerChannels = new HashMap<>();
                for (File channelFile : channels) {
                    source = channelFile;
                    UUID channelID = UUID.fromString(channelFile.getName().substring(0, channelFile.getName().lastIndexOf(".")));
                    //? if <26.3 {
                    /*CompoundTag channelDat = NbtIo.readCompressed(channelFile);
                    *///?} else {
                    CompoundTag channelDat = NbtIo.readCompressed(channelFile.toPath(), NbtAccounter.unlimitedHeap());
                    //?}
                    ServerChestHandler channel = new ServerChestHandler(channelDat);
                    if (newlyRecognized && !StorageUtils.preservesStorage(channelDat, channel.buildData())) {
                        throw new IOException("Incomplete storage data in " + channelFile);
                    }
                    playerChannels.put(channelID, channel);
                    Const.LOGGER.debug(Component.translatable("info.avaritia.infinity_chest.load_success", dir.getName(), channelID, "").getString());
                }
                chestList.put(player, playerChannels);
            }
            Const.LOGGER.debug(Component.translatable("info.avaritia.infinity_chest.load_finish").getString());

        } catch (Exception e) {
            loadSuccess = false;
            throw new IllegalStateException("Failed to load storage from " + source, e);
        }
    }

    private void save(MinecraftServer server) {
        if (this.server != server || !loadSuccess) return;
        chestList.forEach((owner, channels) -> channels.forEach((id, channel) -> {
            if (!channel.isDirtyForSave()) return;
            var path = saveDataPath.toPath().resolve(owner.toString()).resolve(id.toString() + ".dat");
            try {
                //? if <26.3 {
                /*AtomicStorageFile.write(path, temporary -> NbtIo.writeCompressed(channel.buildData(), temporary.toFile()));
                *///?} else {
                AtomicStorageFile.write(path, temporary -> NbtIo.writeCompressed(channel.buildData(), temporary));
                //?}
                channel.markSaved();
            } catch (IOException | RuntimeException exception) {
                Const.LOGGER.error("Failed to save chest data at {}", path, exception);
            }
        }));
    }

    public ServerChestHandler getChest(UUID ownerUUID, UUID chestId) {
        if (ownerUUID == null || chestId == null) {
            LOGGER.warn("[ServerChestManager] getChest() called with invalid owner or chest id. owner={}, chestId={}", ownerUUID, chestId);
            return new ServerChestHandler();
        }
        HashMap<UUID, ServerChestHandler> list = chestList.computeIfAbsent(ownerUUID, ignored -> new HashMap<>());
        return list.computeIfAbsent(chestId, ignored -> new ServerChestHandler());
    }

    public void tryAddChest(ServerPlayer player, UUID chestId) {
        UUID uuid = player.getUUID();
        HashMap<UUID, ServerChestHandler> playerChannels;
        if (chestList.containsKey(uuid)) playerChannels = chestList.get(uuid);
        else {
            playerChannels = new HashMap<>();
            chestList.put(uuid, playerChannels);
        }
        playerChannels.computeIfAbsent(chestId, ignored -> {
            var chest = new ServerChestHandler();
            chest.markCreated();
            return chest;
        });
        Const.LOGGER.debug(Component.translatable("info.avaritia.infinity_chest.add_success", uuid, chestId, "").getString());
    }



    public boolean tryRemoveChest(ServerPlayer player, UUID chestId) {
        UUID channelOwner = player.getUUID();
        if (!chestList.containsKey(channelOwner)) return false;
        HashMap<UUID, ServerChestHandler> list = chestList.get(channelOwner);
        if (!list.containsKey(chestId)) return false;
        ServerChestHandler channel = list.get(chestId);
        if (!channel.isEmpty()) return false;
        if (!loadSuccess) return false;
        try {
            Files.deleteIfExists(saveDataPath.toPath().resolve(channelOwner.toString()).resolve(chestId + ".dat"));
        } catch (IOException exception) {
            Const.LOGGER.error("Failed to delete empty chest {}", chestId, exception);
            return false;
        }
        list.remove(chestId);
        channel.setRemoved();
        return true;
    }
}
