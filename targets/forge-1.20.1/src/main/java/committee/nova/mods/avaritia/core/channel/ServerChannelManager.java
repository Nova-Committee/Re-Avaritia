package committee.nova.mods.avaritia.core.channel;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.menu.TesseractChannelMenu;
import committee.nova.mods.avaritia.common.net.channel.ChannelAction;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelActionPack;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelListPack;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.util.AtomicStorageFile;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.UUID;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2025/2/28 12:35
 * @Description:
 */
@Mod.EventBusSubscriber(modid = Const.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerChannelManager {

    private static volatile ServerChannelManager instance;

    public static ServerChannelManager getInstance() {
        if (instance == null) {
            synchronized (ServerChannelManager.class) {
                if (instance == null) {
                    instance = new ServerChannelManager(ServerLifecycleHooks.getCurrentServer());
                }
            }
        }
        return instance;
    }

    private static void newInstance(MinecraftServer server) {
        if (instance == null) {
            synchronized (ServerChannelManager.class) {
                if (instance == null) instance = new ServerChannelManager(server);
            }
        }
    }

    @SubscribeEvent
    public static void onServerLoad(ServerAboutToStartEvent event) {
        newInstance(event.getServer());
    }


    private File saveDataPath;
    private boolean loadSuccess = true;
    private final MinecraftServer server;
    private final NullChannel nullChannel = NullChannel.INSTANCE;
    private final HashMap<UUID, HashMap<Integer, ServerChannel>> channelList = new HashMap<>();
    /**
     * <玩家，终端主人>
     */
    private final HashMap<ServerPlayer, UUID> channelSelector = new HashMap<>();

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer() == server) StorageViewers.tick(server);
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) disconnect(player);
    }

    @SubscribeEvent
    public void onLevelSave(LevelEvent.Save event) {
        if (event.getLevel() == server.overworld()) save(server);
    }

    @SubscribeEvent
    public void onServerDown(ServerStoppingEvent event) {
        if (event.getServer() != server) return;
        this.save(server);
        release();
    }

    // Startup failure skips the ordinary stopping event.
    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        if (event.getServer() == server) release();
    }

    private void release() {
        StorageViewers.stop(server);
        channelSelector.clear();
        MinecraftForge.EVENT_BUS.unregister(this);
        if (instance == this) instance = null;
    }

    private ServerChannelManager(MinecraftServer server) {
        this.server = server;
        this.load();
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void load() {
        this.saveDataPath = new File(server.getWorldPath(LevelResource.ROOT).toFile(), "data/avaritia/tesseract");
        File source = saveDataPath;
        try {
            if (!saveDataPath.exists()) saveDataPath.mkdirs();
            File[] channelDirs = saveDataPath.listFiles(pathname -> pathname.isDirectory() && pathname.getName()
                    .matches(StorageUtils.OWNER_DIRECTORY_REGEX));
            if (channelDirs == null) throw new IOException("Cannot list storage owners in " + saveDataPath);
            for (File dir : channelDirs) {
                UUID player = UUID.fromString(dir.getName());
                File[] channels = dir.listFiles(pathname -> pathname.isFile() && pathname.getName().matches("^(0|[1-9][0-9]{0,3})\\.dat$"));
                if (channels == null) throw new IOException("Cannot list storage files in " + dir);
                HashMap<Integer, ServerChannel> playerChannels = new HashMap<>();
                for (File channelFile : channels) {
                    source = channelFile;
                    CompoundTag channelDat = NbtIo.readCompressed(channelFile);
                    int channelID = Integer.parseInt(channelFile.getName().substring(0, channelFile.getName().length() - 4));
                    ServerChannel channel = new ServerChannel(channelDat);
                    requireCompleteChannel(channelDat, channel.saveData());
                    playerChannels.put(channelID, channel);
                    Const.LOGGER.debug(Component.translatable("info.avaritia.channel.load_success", dir.getName(), channelID, channel.getName()).getString());
                }
                channelList.put(player, playerChannels);
            }
            Const.LOGGER.debug(Component.translatable("info.avaritia.channel.load_finish").getString());

        } catch (Exception e) {
            loadSuccess = false;
            throw new IllegalStateException("Failed to load storage from " + source, e);
        }
    }

    // Missing fields use the reader's defaults. Every field actually on disk must survive a save.
    static void requireCompleteChannel(CompoundTag source, CompoundTag encoded) throws IOException {
        for (String field : source.getAllKeys()) {
            var original = source.get(field);
            var restored = encoded.get(field);
            if (field.equals("generation") && restored == null && StringTag.valueOf("").equals(original)) continue;
            if (original.equals(restored)) continue;
            if (original instanceof CompoundTag entries && restored instanceof CompoundTag saved) {
                for (String id : entries.getAllKeys()) {
                    if (entries.get(id).equals(saved.get(id))) continue;
                    if (!(entries.get(id) instanceof LongTag) || entries.getLong(id) <= 0) {
                        throw new IOException("Expected a positive long for channel " + field + " entry " + id);
                    }
                    throw new IOException("Unavailable channel " + field + " entry " + id);
                }
            }
            throw new IOException("Cannot preserve channel field " + field);
        }
    }

    private void save(MinecraftServer server) {
        if (this.server != server || !loadSuccess) return;
        channelList.forEach((owner, channels) -> channels.forEach((id, channel) -> {
            if (!channel.isDirtyForSave()) return;
            var path = saveDataPath.toPath().resolve(owner.toString()).resolve(id + ".dat");
            try {
                AtomicStorageFile.write(path, temporary -> NbtIo.writeCompressed(channel.saveData(), temporary.toFile()));
                channel.markSaved();
            } catch (IOException | RuntimeException exception) {
                Const.LOGGER.error("Failed to save channel data at {}", path, exception);
            }
        }));
    }

    public ServerChannel getChannel(UUID ownerUUID, int channelId) {
        if (channelList.containsKey(ownerUUID)) {
            HashMap<Integer, ServerChannel> list = channelList.get(ownerUUID);
            if (list.containsKey(channelId)) return list.get(channelId);
        }
        return nullChannel;
    }

    public ServerChannel getBoundChannel(UUID owner, int id, String generation) {
        ServerChannel channel = getChannel(owner, id);
        return channel.generation().equals(generation) ? channel : NullChannel.INSTANCE;
    }

    public String getChannelName(UUID ownerUUID, int id) {
        if (!channelList.containsKey(ownerUUID)) return "RemovedChannel";
        if (!channelList.get(ownerUUID).containsKey(id)) return "RemovedChannel";
        return channelList.get(ownerUUID).get(id).getName();
    }

    public void addChannelSelector(ServerPlayer player, UUID otherUUID) {
        channelSelector.put(player, otherUUID);

        CompoundTag myChannels = new CompoundTag();
        CompoundTag otherChannels = new CompoundTag();
        CompoundTag publicChannels = new CompoundTag();

        if (channelList.containsKey(player.getUUID()))
            channelList.get(player.getUUID()).forEach((id, channel) -> myChannels.putString(String.valueOf(id), channel.getName()));

        if (!player.getUUID().equals(otherUUID) && channelList.containsKey(otherUUID))
            channelList.get(otherUUID).forEach((id, channel) -> otherChannels.putString(String.valueOf(id), channel.getName()));

        if (channelList.containsKey(Const.AVARITIA_FAKE_PLAYER.getId()))
            channelList.get(Const.AVARITIA_FAKE_PLAYER.getId()).forEach((id, channel) -> publicChannels.putString(String.valueOf(id), channel.getName()));

        if (!myChannels.isEmpty() || !otherChannels.isEmpty() || !publicChannels.isEmpty())
            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelListPack(myChannels, otherChannels, publicChannels));
    }

    public void tryAddChannel(ServerPlayer player, String name, boolean pub) {
        //int slotId = player.getInventory().findSlotMatchingItem(new ItemStack(ModItems.STORAGE_CORE.get()));
        // if (slotId <= -1) return;
        UUID uuid = pub ? Const.AVARITIA_FAKE_PLAYER.getId() : player.getUUID();
        int max = pub ? ModConfig.MAX_PUBLIC_CHANNELS.get() : ModConfig.MAX_CHANNELS_PRE_PLAYER.get();
        HashMap<Integer, ServerChannel> playerChannels;
        if (channelList.containsKey(uuid)) playerChannels = channelList.get(uuid);
        else {
            playerChannels = new HashMap<>();
            channelList.put(uuid, playerChannels);
        }
        if (playerChannels.size() >= max) return;
        for (int i = 0; i < playerChannels.size() + 1; i++) {
            if (playerChannels.containsKey(i)) continue;
            playerChannels.put(i, new ServerChannel(name));
            sendChannelAdd(uuid, name, i);
            Const.LOGGER.debug(Component.translatable("info.avaritia.channel.add_success", uuid, i, name).getString());
            break;
        }
    }

    public void tryAddChannel(ServerPlayer player, ServerChannel channel, boolean pub) {
        tryAddChannel(player, channel.getName(), pub);
    }

    private void sendChannelAdd(UUID channelOwner, String name, int id) {
        channelSelector.keySet().removeIf(player -> !(player.containerMenu instanceof TesseractChannelMenu)
                || server.getPlayerList().getPlayer(player.getUUID()) != player);
        if (channelOwner.equals(Const.AVARITIA_FAKE_PLAYER.getId())) {
            channelSelector.forEach((player, other) ->
                    NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.ADD, (byte) 2, name, id)));
        } else {
            channelSelector.forEach((player, other) -> {
                if (player.getUUID().equals(channelOwner)) {
                    NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.ADD, (byte) 0, name, id));
                } else if (channelOwner.equals(other)) {
                    NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.ADD, (byte) 1, name, id));
                }
            });
        }
    }

    public boolean tryRemoveChannel(UUID channelOwner, int id) {
        if (!channelList.containsKey(channelOwner)) return false;
        HashMap<Integer, ServerChannel> list = channelList.get(channelOwner);
        if (!list.containsKey(id)) return false;
        ServerChannel channel = list.get(id);
        if (!channel.isEmpty()) return false;
        if (!loadSuccess) return false;
        try {
            Files.deleteIfExists(saveDataPath.toPath().resolve(channelOwner.toString()).resolve(id + ".dat"));
        } catch (IOException exception) {
            Const.LOGGER.error("Failed to delete empty channel {}", id, exception);
            return false;
        }
        list.remove(id);
        channel.setRemoved();
        sandChannelRemove(channelOwner, id);
        return true;
    }

    private void sandChannelRemove(UUID channelOwner, int id) {
        channelSelector.keySet().removeIf(player -> !(player.containerMenu instanceof TesseractChannelMenu)
                || server.getPlayerList().getPlayer(player.getUUID()) != player);
        if (channelOwner.equals(Const.AVARITIA_FAKE_PLAYER.getId())) {
            channelSelector.forEach((player, other) ->
                    NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.REMOVE, (byte) 2, "", id)));
        } else {
            channelSelector.forEach((player, other) -> {
                if (player.getUUID().equals(channelOwner)) {
                    NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.REMOVE, (byte) 0, "", id));
                } else if (channelOwner.equals(other)) {
                    NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.REMOVE, (byte) 1, "", id));
                }
            });
        }
    }

    public void renameChannel(ChannelInfo info, String name) {
        if (!channelList.containsKey(info.owner())) return;
        var list = channelList.get(info.owner());
        if (!list.containsKey(info.id())) return;
        ServerChannel channel = list.get(info.id());
        String previous = channel.getName();
        try (var update = channel.manualUpdate()) {
            channel.setName(name);
        }
        if (!previous.equals(channel.getName())) sendChannelAdd(info.owner(), channel.getName(), info.id());
    }

    public void disconnect(ServerPlayer player) {
        channelSelector.remove(player);
        StorageViewers.disconnect(server, player);
    }

    public void removeChannelSelector(ServerPlayer player) {
        channelSelector.remove(player);
    }


    public static void sendChannelSet(ServerPlayer player, UUID terminalOwner, UUID channelOwner, int channelId) {
        String name = ServerChannelManager.getInstance().getChannelName(channelOwner, channelId);
        if (player.getUUID().equals(channelOwner)) {
            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.SET, (byte) 0, name, channelId));
        } else if (terminalOwner.equals(channelOwner)) {
            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.SET, (byte) 1, name, channelId));
        } else if (Const.AVARITIA_FAKE_PLAYER.getId().equals(channelOwner)) {
            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.SET, (byte) 2, name, channelId));
        } else if (!name.isEmpty()) {
            //频道名不为空，代表选择的频道是非用户非设备所有人非公有的其他人
            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.SET, (byte) -1, name, -1));
        }
    }


}