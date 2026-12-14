package committee.nova.mods.avaritia.core.name;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.util.AtomicStorageFile;
import committee.nova.mods.avaritia.common.net.channel.ChannelState;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.File;
import java.io.IOException;

/**
 * @author cnlimiter
 */
@Mod.EventBusSubscriber(modid = Const.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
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

    private static void newInstance(MinecraftServer server) {
        if (instance == null) {
            synchronized (NameCacheManager.class) {
                if (instance == null) instance = new NameCacheManager(server);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerLoad(ServerAboutToStartEvent event) {
        newInstance(event.getServer());
    }



    private CompoundTag userCache;
    private boolean dirtyForSave;
    private File saveDataPath;
    private boolean loadSuccess = true;
    private final MinecraftServer server;

    private NameCacheManager(MinecraftServer server) {
        this.server = server;
        this.load();
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onLevelSave(LevelEvent.Save event) {
        if (event.getLevel() == server.overworld()) this.save();
    }

    @SubscribeEvent
    public void onServerDown(ServerStoppingEvent event) {
        if (event.getServer() != server) return;
        this.save();
        release();
    }

    // Startup failure skips the ordinary stopping event.
    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        if (event.getServer() == server) release();
    }

    private void release() {
        MinecraftForge.EVENT_BUS.unregister(this);
        if (instance == this) instance = null;
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncOnJoin(player);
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
        var target = PacketDistributor.PLAYER.with(() -> recipient);
        NetworkHandler.CHANNEL.send(target, new S2CChannelStatePack(ChannelState.NAME, snapshot));
        NetworkHandler.CHANNEL.send(target, new S2CInfinityChestStatePack(ChannelState.NAME, snapshot));
    }

    private void load() {
        this.saveDataPath = new File(server.getWorldPath(LevelResource.ROOT).toFile(), "data/avaritia");
        try {
            if (!saveDataPath.exists()) saveDataPath.mkdirs();

            File userCacheFile = new File(saveDataPath, "UserCache.dat");
            if (userCacheFile.exists() && userCacheFile.isFile()) {
                this.userCache = NbtIo.readCompressed(userCacheFile);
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
            AtomicStorageFile.write(path, temporary -> NbtIo.writeCompressed(userCache, temporary.toFile()));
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
