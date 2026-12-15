package committee.nova.mods.avaritia.core.name;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.util.AtomicStorageFile;
import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;
import java.io.IOException;

/**
 * @author cnlimiter
 */
public class NameCacheManager {
    private static volatile NameCacheManager instance;

    public static NameCacheManager getInstance() {
        if (instance == null) {
            synchronized (NameCacheManager.class) {
                if (instance == null) {
                    instance = new NameCacheManager(committee.nova.mods.avaritia.core.io.StorageLifecycle.getServer());
                }
            }
        }
        return instance;
    }

    private static void newInstance(MinecraftServer server) {
        if (instance == null) {
            synchronized (NameCacheManager.class) {
                if (instance == null) instance = new NameCacheManager(server);
            }
        }
    }

    public static void onServerLoad(MinecraftServer server) {
        newInstance(server);
    }



    private CompoundTag userCache;
    private boolean dirtyForSave;
    private File saveDataPath;
    private boolean loadSuccess = true;
    private final MinecraftServer server;

    private NameCacheManager(MinecraftServer server) {
        this.server = server;
        this.load();
    }

    public void onLevelSave(MinecraftServer server) {
        save();
    }

    public void onServerDown(MinecraftServer server) {
        this.save();
        discard(server);
    }

    public static synchronized void discard(MinecraftServer server) {
        if (instance == null || instance.server != server) return;
        instance = null;
    }

    public void onPlayerJoin(ServerPlayer player) {
        CompoundTag names = userCache.getCompoundOrEmpty("nameCache");
        String id = player.getUUID().toString();
        String name = player.getGameProfile().name();
        boolean changed = !name.equals(names.getStringOr(id, ""));
        if (changed) {
            names.putString(id, name);
            dirtyForSave = true;
        }
        CompoundTag snapshot = userCache.copy();
        sendNames(player, snapshot);
        if (changed) {
            for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
                if (recipient != player) sendNames(recipient, snapshot);
            }
        }
        if (!loadSuccess) player.sendSystemMessage(Component.translatable("info.avaritia.channel.load_error"));
    }

    private void sendNames(ServerPlayer recipient, CompoundTag snapshot) {
        NetworkHandler.CHANNEL.sendTo(recipient, new S2CChannelStatePack(ChannelState.NAME, snapshot));
        NetworkHandler.CHANNEL.sendTo(recipient, new S2CInfinityChestStatePack(ChannelState.NAME, snapshot));
    }

    private void load() {
        this.saveDataPath = new File(server.getWorldPath(LevelResource.ROOT).toFile(), "data/avaritia");
        try {
            if (!saveDataPath.exists()) saveDataPath.mkdirs();

            File userCacheFile = new File(saveDataPath, "UserCache.dat");
            if (userCacheFile.exists() && userCacheFile.isFile()) {
                this.userCache = NbtIo.readCompressed(userCacheFile.toPath(), NbtAccounter.unlimitedHeap());
                if (!(userCache.get("nameCache") instanceof CompoundTag)) initializeNameCache();
            } else {
                this.initializeNameCache();
            }
        } catch (Exception e) {
            loadSuccess = false;
            initializeNameCache();
            Const.LOGGER.error("Failed to load player names; saving is disabled for this run", e);
        }
    }

    private void save() {
        if (!loadSuccess || !dirtyForSave) return;
        var path = saveDataPath.toPath().resolve("UserCache.dat");
        try {
            AtomicStorageFile.write(path, temporary -> NbtIo.writeCompressed(userCache, temporary));
            dirtyForSave = false;
        } catch (IOException | RuntimeException exception) {
            Const.LOGGER.error("Failed to save player names at {}", path, exception);
        }
    }

    private void initializeUserCache() {
        this.userCache = new CompoundTag();
        this.userCache.putInt("dataVersion", 1);
    }

    private void initializeNameCache() {
        CompoundTag nameCache = new CompoundTag();
        nameCache.putString(Const.AVARITIA_FAKE_PLAYER.id().toString(), Const.AVARITIA_FAKE_PLAYER.name());
        if (userCache == null) this.initializeUserCache();
        this.userCache.put("nameCache", nameCache);
    }
}
