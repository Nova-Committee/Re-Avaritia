package committee.nova.mods.avaritia.core.name;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.util.AtomicStorageFile;
import committee.nova.mods.avaritia.common.net.S2CNameCachePack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.io.File;
import java.io.IOException;

/**
 * @author cnlimiter
 */
@EventBusSubscriber(modid = Const.MOD_ID)
public class NameCacheManager {
    private static volatile NameCacheManager instance;

    public static NameCacheManager getInstance() {
        if (instance == null) {
            synchronized (NameCacheManager.class) {
                if (instance == null) {
                    instance = new NameCacheManager(ServerLifecycleHooks.getCurrentServer());
                }
            }
        }
        return instance;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerLoad(ServerAboutToStartEvent event) {
        if (instance == null) {
            synchronized (NameCacheManager.class) {
                if (instance == null) instance = new NameCacheManager(event.getServer());
            }
        }
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save event) {
        var current = instance;
        if (current != null && event.getLevel() == current.server.overworld()) current.save();
    }

    @SubscribeEvent
    public static void onServerDown(ServerStoppingEvent event) {
        var current = instance;
        if (current != null && current.server == event.getServer()) {
            current.save();
            instance = null;
        }
    }

    // Startup failure skips the ordinary stopping event. Never save a partially started world.
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        var current = instance;
        if (current != null && current.server == event.getServer()) {
            instance = null;
        }
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) getInstance().syncOnJoin(player);
    }

    private void syncOnJoin(ServerPlayer player) {
        CompoundTag names = userCache.getCompound("nameCache");
        String id = player.getUUID().toString();
        String name = player.getGameProfile().getName();
        boolean changed = !name.equals(names.getString(id));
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
        PacketDistributor.sendToPlayer(recipient, new S2CNameCachePack(snapshot));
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
        nameCache.putString(Const.AVARITIA_FAKE_PLAYER.getId().toString(), Const.AVARITIA_FAKE_PLAYER.getName());
        if (userCache == null) this.initializeUserCache();
        this.userCache.put("nameCache", nameCache);
    }
}
