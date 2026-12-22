package committee.nova.mods.avaritia.core.chest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.core.storage.GuardedSavedData;
import committee.nova.mods.avaritia.core.storage.StoredInventory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 主世界 {@link GuardedSavedData} 中的全部无限箱通道。 */
public final class InfinityChestSavedData extends GuardedSavedData {
    public static final String NAME = "infinity_chests";

    public static final Codec<InfinityChestSavedData> CODEC = guarded(RecordCodecBuilder.create(instance -> instance.group(
            StoredChest.CODEC.listOf().optionalFieldOf("channels", List.of())
                    .forGetter(InfinityChestSavedData::storedChannels),
            Codec.BOOL.optionalFieldOf("legacy_imported", false)
                    .forGetter(InfinityChestSavedData::legacyImported)
    ).apply(instance, InfinityChestSavedData::new)), root -> StoredInventory.channels(root, StoredChest::checkTag));
    //? if 26.3 {
    /*public static final SavedDataType<InfinityChestSavedData> TYPE = new SavedDataType<>(
            Const.rl(NAME), InfinityChestSavedData::new, level -> CODEC);
    *///?} else if 1.21.11 {
    /*public static final SavedDataType<InfinityChestSavedData> TYPE = new SavedDataType<>(
            Const.rl(NAME).getPath(), InfinityChestSavedData::new, level -> CODEC);
    *///?}

    public static InfinityChestSavedData load(ServerLevel level) {
        //? if 26.4 {
        // 26.4 no longer supplies the level to the factory. Keep the failed-load guard bound to this world.
        return level.getDataStorage().computeIfAbsent(new SavedDataType<>(
                Const.rl(NAME), () -> new InfinityChestSavedData(level), CODEC));
        //?} else {
        /*return level.getDataStorage().computeIfAbsent(TYPE);
        *///?}
    }

    private final Map<UUID, Map<UUID, ServerChestHandler>> channels = new HashMap<>();
    // Rebuilt on each load from the preserved independent files, never encoded as inventory.
    final PendingChestImports pendingImports = new PendingChestImports();
    private boolean legacyImported;

    public InfinityChestSavedData() {
    }

    private InfinityChestSavedData(ServerLevel level) {
        //? if >=26.3 {
        super(Const.rl(NAME).withSuffix(".dat").resolveAgainst(dataDirectory(level)));
        //?} else {
        /*super(dataDirectory(level).resolve(NAME + ".dat"));
        *///?}
        if (isUnavailable()) pendingImports.reserveAll();
    }

    private InfinityChestSavedData(List<StoredChest> storedChannels, boolean legacyImported) {
        this.legacyImported = legacyImported;
        for (StoredChest stored : storedChannels) {
            var owned = channels.computeIfAbsent(stored.owner(), ignored -> new HashMap<>());
            if (owned.containsKey(stored.channel())) {
                throw new IllegalArgumentException("Duplicate infinity chest " + stored.owner() + "/" + stored.channel());
            }
            stored.checkCapacity();
            owned.put(stored.channel(), attach(new ServerChestHandler(stored.items())));
        }
    }

    public ServerChestHandler getOrCreate(UUID owner, UUID channel) {
        ServerChestHandler existing = get(owner, channel);
        if (existing != null) return existing;
        ServerChestHandler created = attach(new ServerChestHandler());
        channels.computeIfAbsent(owner, ignored -> new HashMap<>()).put(channel, created);
        setDirty();
        return created;
    }

    /** Null means a new channel can be created. Pending imports expose zero capacity to simulations. */
    @Nullable ServerChestHandler get(UUID owner, UUID channel) {
        Map<UUID, ServerChestHandler> owned = channels.get(owner);
        ServerChestHandler existing = owned == null ? null : owned.get(channel);
        if (existing != null) return existing;
        return pendingImports.blocksCreation(owner, channel) ? pendingImports.unavailable() : null;
    }

    public boolean contains(UUID owner, UUID channel) {
        Map<UUID, ServerChestHandler> owned = channels.get(owner);
        return owned != null && owned.containsKey(channel);
    }

    /** 旧文件只导入到尚不存在的同名通道，避免重启后叠加重复。 */
    public boolean importIfAbsent(UUID owner, UUID channel, Collection<ChestHandler.StoredItem> items) {
        if (pendingImports.blocksCreation(owner, channel)) return false;
        Map<UUID, ServerChestHandler> owned = channels.computeIfAbsent(owner, ignored -> new HashMap<>());
        if (owned.containsKey(channel)) {
            return false;
        }
        owned.put(channel, attach(new ServerChestHandler(items)));
        setDirty();
        return true;
    }

    public boolean legacyImported() {
        return legacyImported;
    }

    public void markLegacyImported() {
        if (!legacyImported && pendingImports.isEmpty()) {
            legacyImported = true;
            setDirty();
        }
    }

    public void release() {
        channels.values().forEach(owned -> owned.values().forEach(ServerChestHandler::setRemoved));
    }

    private ServerChestHandler attach(ServerChestHandler handler) {
        handler.attachDirtyCallback(this::setDirty);
        return handler;
    }

    private List<StoredChest> storedChannels() {
        List<StoredChest> stored = new ArrayList<>();
        channels.forEach((owner, owned) -> owned.forEach((channel, handler) ->
                stored.add(new StoredChest(owner, channel, handler.entries()))));
        return stored;
    }
}
