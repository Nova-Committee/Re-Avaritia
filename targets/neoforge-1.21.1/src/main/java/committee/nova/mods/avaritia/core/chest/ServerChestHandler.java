package committee.nova.mods.avaritia.core.chest;

import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import committee.nova.mods.avaritia.common.net.chest.ChannelState;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePack;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.List;
import java.util.Set;

public class ServerChestHandler extends ChestHandler {
    private static final int MINECRAFT_1_20_1_DATA_VERSION = 3465;
    private static final Set<String> ITEM_FIELDS = Set.of("id", "realCount", "components");
    private final StorageViewers<ItemSuper> viewers = new StorageViewers<>(this::sendUpdate);
    private boolean dirtyForSave;
    @Nullable
    private MinecraftServer server;
    private boolean removed;
    @Nullable
    private RuntimeException loadFailure;

    public ServerChestHandler() {
    }

    public ServerChestHandler(MinecraftServer server) {
        this.server = server;
    }

    public ServerChestHandler(MinecraftServer server, CompoundTag data) {
        this.server = server;
        initialize(data);
    }

    @Override
    public void onItemChanged(ItemSuper item, boolean listChanged) {
        super.onItemChanged(item, listChanged);
        dirtyForSave = true;
        viewers.changed(item);
    }

    public void initialize(CompoundTag data) {
        storageItems.clear();
        loadFailure = null;
        try {
            DynamicOps<Tag> ops = server == null ? NbtOps.INSTANCE
                    : server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            if (data.get("items") instanceof ListTag items && data.size() == 1) {
                loadCurrentItems(items, ops);
            } else if (data.get("items") instanceof CompoundTag items
                    && data.size() == (data.contains("nbtData", Tag.TAG_COMPOUND) ? 2 : 1)) {
                loadLegacyItems(items, data.getCompound("nbtData"), ops);
            } else {
                throw new IllegalArgumentException("Invalid infinity chest items or nbtData structure");
            }
        } catch (RuntimeException failure) {
            storageItems.clear();
            loadFailure = failure;
        }
        updateItemKeys();
    }

    private void loadCurrentItems(ListTag items, DynamicOps<Tag> ops) {
        for (int index = 0; index < items.size(); index++) {
            if (!(items.get(index) instanceof CompoundTag entry) || !ITEM_FIELDS.containsAll(entry.getAllKeys())
                    || !entry.contains("realCount", Tag.TAG_LONG) || entry.getLong("realCount") <= 0) {
                throw new IllegalArgumentException("Invalid fields or count at items[" + index + "]");
            }
            ItemSuper item = ItemSuper.CODEC.parse(ops, entry).getOrThrow();
            mergeLoadedItem(item);
        }
    }

    private void loadLegacyItems(CompoundTag items, CompoundTag nbtData, DynamicOps<Tag> ops) {
        for (String key : nbtData.getAllKeys()) {
            if (!items.contains(key) || !nbtData.contains(key, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Orphaned or malformed nbtData for " + key);
            }
        }
        for (String key : items.getAllKeys()) {
            if (!items.contains(key, Tag.TAG_LONG) || items.getLong(key) <= 0) {
                throw new IllegalArgumentException("Invalid legacy count for " + key);
            }
            CompoundTag tag = nbtData.getCompound(key);
            if (key.contains("#") && tag.isEmpty()) {
                throw new IllegalArgumentException("Missing legacy nbtData for " + key);
            }
            ResourceLocation id = ResourceLocation.parse(getBaseItemId(key));
            CompoundTag upgraded = upgradeLegacyStackTag(id, tag);
            ItemStack stack = ItemStack.CODEC.parse(ops, upgraded).getOrThrow();
            mergeLoadedItem(new ItemSuper(stack, items.getLong(key)));
        }
    }

    private void mergeLoadedItem(ItemSuper item) {
        // Different legacy keys can become the same item and components after the data fix.
        try {
            storageItems.merge(item, item.getRealCount(), Math::addExact);
        } catch (ArithmeticException overflow) {
            throw new IllegalArgumentException("Infinity chest count exceeds Long.MAX_VALUE for " + item, overflow);
        }
    }

    static CompoundTag upgradeLegacyStackTag(ResourceLocation itemId, CompoundTag legacyData) {
        CompoundTag legacyStack = new CompoundTag();
        legacyStack.putString("id", itemId.toString());
        legacyStack.putByte("Count", (byte) 1);
        if (!legacyData.isEmpty()) {
            legacyStack.put("tag", legacyData.copy());
        }
        Dynamic<Tag> upgraded = DataFixers.getDataFixer().update(
                References.ITEM_STACK,
                new Dynamic<>(NbtOps.INSTANCE, legacyStack),
                MINECRAFT_1_20_1_DATA_VERSION,
                SharedConstants.getCurrentVersion().getDataVersion().getVersion()
        );
        if (upgraded.getValue() instanceof CompoundTag compoundTag) {
            return compoundTag;
        }
        throw new IllegalStateException("Legacy item stack data fixer returned a non-compound tag");
    }

    private static String getBaseItemId(String legacyKey) {
        int separator = legacyKey.indexOf('#');
        return separator < 0 ? legacyKey : legacyKey.substring(0, separator);
    }

    public void addListener(ServerPlayer player, AbstractContainerMenu menu) {
        if (!removed && viewers.add(player, menu)) {
            PacketDistributor.sendToPlayer(player, new S2CInfinityChestStatePack(ChannelState.FULL, snapshot(storageItems)));
        }
    }

    public void removeListener(ServerPlayer player, AbstractContainerMenu menu) {
        viewers.remove(player, menu);
    }

    public StorageViewers.ManualUpdate manualUpdate() {
        return viewers.manualUpdate();
    }

    private void sendUpdate(List<ServerPlayer> recipients, Set<ItemSuper> changes) {
        Collection<ItemSuper> changed = new ArrayList<>(changes.size());
        changes.forEach(item -> changed.add(item.copyWithCount(storageItems.getOrDefault(item, 0L))));
        var packet = new S2CInfinityChestStatePack(ChannelState.COMMON, changed);
        recipients.forEach(player -> PacketDistributor.sendToPlayer(player, packet));
    }

    boolean isDirtyForSave() {
        return dirtyForSave;
    }

    void markCreated() {
        dirtyForSave = true;
    }

    void markSaved() {
        dirtyForSave = false;
    }

    private static Collection<ItemSuper> snapshot(Map<ItemSuper, Long> items) {
        ArrayList<ItemSuper> snapshot = new ArrayList<>(items.size());
        items.forEach((item, count) -> snapshot.add(item.copyWithCount(count)));
        return snapshot;
    }

    public CompoundTag buildData() {
        requireCompleteLoad();
        if (server == null) {
            throw new IllegalStateException("Cannot serialize an infinity chest handler without a server");
        }
        CompoundTag data = new CompoundTag();
        ListTag items = new ListTag();
        storageItems.forEach((item, count) -> items.add(item.copyWithCount(count).toTag(server.registryAccess())));
        data.put("items", items);
        return data;
    }

    @Override
    public boolean isRemoved() {
        return removed;
    }

    public void setRemoved() {
        viewers.clear();
        removed = true;
    }

    public boolean isLoadComplete() {
        return loadFailure == null;
    }

    void requireCompleteLoad() {
        if (loadFailure != null) throw loadFailure;
    }
}
