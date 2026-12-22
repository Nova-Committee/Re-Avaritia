package committee.nova.mods.avaritia.core.channel;

import committee.nova.mods.avaritia.Const;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.core.storage.GuardedSavedData;
import committee.nova.mods.avaritia.core.storage.StoredInventory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Overworld SavedData for every persistent Tesseract channel. */
public final class TesseractSavedData extends GuardedSavedData {
    public static final String NAME = "tesseract_channels";
    public static final Codec<TesseractSavedData> CODEC = guarded(RecordCodecBuilder.create(instance -> instance.group(
            StoredChannel.CODEC.listOf().optionalFieldOf("channels", List.of()).forGetter(TesseractSavedData::storedChannels),
            Codec.BOOL.optionalFieldOf("legacy_imported", false).forGetter(TesseractSavedData::legacyImported)
    ).apply(instance, TesseractSavedData::new)), root -> StoredInventory.channels(root, StoredChannel::checkTag));
    //? if 26.1.2 || 26.3 {
    /*public static final SavedDataType<TesseractSavedData> TYPE = new SavedDataType<>(
            Const.rl(NAME), TesseractSavedData::new, level -> CODEC);
    *///?} else if 1.21.11 {
    /*public static final SavedDataType<TesseractSavedData> TYPE = new SavedDataType<>(
            Const.rl(NAME).getPath(), TesseractSavedData::new, level -> CODEC);
    *///?}
    public static TesseractSavedData load(ServerLevel level) {
        //? if 26.4 {
        // 26.4 no longer supplies the level to the factory. Keep the failed-load guard bound to this world.
        return level.getDataStorage().computeIfAbsent(new SavedDataType<>(
                Const.rl(NAME), () -> new TesseractSavedData(level), CODEC));
        //?} else {
        /*return level.getDataStorage().computeIfAbsent(TYPE);
        *///?}
    }

    private final Map<UUID, Map<Integer, ServerChannel>> channels = new HashMap<>();
    // Rebuilt from the source directory for each world. Only completion is persisted.
    final LegacyChannelImport legacyImport = new LegacyChannelImport();
    private boolean legacyImported;

    public TesseractSavedData() {
    }

    private TesseractSavedData(ServerLevel level) {
        //? if 1.21.11 {
        /*super(dataDirectory(level).resolve(NAME + ".dat"));
        *///?} else {
        super(Const.rl(NAME).withSuffix(".dat").resolveAgainst(dataDirectory(level)));
        //?}
    }

    private TesseractSavedData(List<StoredChannel> stored, boolean legacyImported) {
        this.legacyImported = legacyImported;
        for (StoredChannel entry : stored) {
            var ref = entry.reference();
            var owned = channels.computeIfAbsent(ref.owner(), ignored -> new HashMap<>());
            if (owned.containsKey(ref.id())) throw new IllegalArgumentException("Duplicate channel " + ref);
            entry.checkCapacity();
            owned.put(ref.id(), attach(new ServerChannel(entry)));
        }
    }

    public ServerChannel get(ChannelInfo reference) {
        Map<Integer, ServerChannel> owned = channels.get(reference.owner());
        return owned == null ? NullChannel.INSTANCE : owned.getOrDefault(reference.id(), NullChannel.INSTANCE);
    }

    public Map<Integer, ServerChannel> channels(UUID owner) {
        return channels.getOrDefault(owner, Map.of());
    }

    public ServerChannel create(ChannelInfo reference, String name) {
        if (legacyImport.reserved(reference)) {
            throw new IllegalArgumentException("Channel reserved for legacy import: " + reference);
        }
        return insert(new StoredChannel(reference, new Channel.Data(name, List.of(), List.of(), 0),
                UUID.randomUUID().toString(), Map.of()));
    }

    void importChannel(StoredChannel stored) {
        insert(stored);
    }

    private ServerChannel insert(StoredChannel stored) {
        if (isUnavailable()) throw new IllegalStateException("Tesseract storage is unavailable");
        ChannelInfo reference = stored.reference();
        Map<Integer, ServerChannel> owned = channels.computeIfAbsent(reference.owner(), ignored -> new HashMap<>());
        if (owned.containsKey(reference.id())) {
            throw new IllegalArgumentException("Channel already exists: " + reference);
        }
        ServerChannel channel = attach(new ServerChannel(stored));
        owned.put(reference.id(), channel);
        setDirty();
        return channel;
    }

    public boolean remove(ChannelInfo reference) {
        Map<Integer, ServerChannel> owned = channels.get(reference.owner());
        if (owned == null || legacyImport.reserved(reference)) {
            return false;
        }
        ServerChannel removed = owned.get(reference.id());
        if (removed == null || !removed.isEmpty()) {
            return false;
        }
        owned.remove(reference.id());
        removed.setRemoved();
        if (owned.isEmpty()) {
            channels.remove(reference.owner());
        }
        setDirty();
        return true;
    }

    public boolean legacyImported() {
        return legacyImported;
    }

    public void markLegacyImported() {
        if (!isUnavailable() && !legacyImported) {
            legacyImported = true;
            setDirty();
        }
    }

    public void release() {
        channels.values().forEach(owned -> owned.values().forEach(ServerChannel::setRemoved));
    }

    private ServerChannel attach(ServerChannel channel) {
        channel.attachDirtyCallback(this::setDirty);
        return channel;
    }

    private List<StoredChannel> storedChannels() {
        List<StoredChannel> stored = new ArrayList<>();
        channels.forEach((owner, owned) -> owned.forEach((id, channel) ->
                stored.add(new StoredChannel(new ChannelInfo(owner, id), channel))));
        return stored;
    }
}
