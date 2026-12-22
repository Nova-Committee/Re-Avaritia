package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.container.InfinityChestContainer;
import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.net.channel.C2SChannelClickPack;
import committee.nova.mods.avaritia.core.channel.ClientChannelManager;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ChannelInfo;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.channel.TesseractSavedData;
import committee.nova.mods.avaritia.core.chest.ChestHandler;
import committee.nova.mods.avaritia.core.chest.ClientChestHandler;
import committee.nova.mods.avaritia.core.chest.InfinityChestSavedData;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.GameType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = "avaritia_gametest")
public final class InfinityChestGameTests {
    private static final Identifier PROJECTION = Const.rl("infinity_chest_projection_sync");
    private static final Identifier AMOUNTS = Const.rl("infinity_chest_identity_amounts");

    private static final Identifier ORDER = Const.rl("infinity_chest_transaction_slot_order");
    private static final Identifier CHANNEL_FILTER = Const.rl("tesseract_filtered_click");
    private static final Identifier CHANNEL_REUSE = Const.rl("tesseract_dry_channel_generation");
    private static final Identifier CHANNEL_UPGRADE = Const.rl("tesseract_legacy_channel_generation");
    private static final UUID LEGACY_OWNER = UUID.fromString("a9264511-c4ac-42e1-8797-21af451f0001");
    private static final ChannelInfo REUSED_LEGACY_ID = new ChannelInfo(LEGACY_OWNER, 7);
    private static final ChannelInfo UNVERSIONED_LEGACY_ID = new ChannelInfo(LEGACY_OWNER, 8);
    private static final String LIVE_GENERATION = "a9264511-c4ac-42e1-8797-21af451f0002";
    private static final String REMOVED_GENERATION = "a9264511-c4ac-42e1-8797-21af451f0003";
    private static final long LEGACY_GOLD = 3_500_000_000L;

    private InfinityChestGameTests() {
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, PROJECTION, () -> InfinityChestGameTests::pagedSyncRefreshesScrolledProjection);
        event.register(Registries.TEST_FUNCTION, AMOUNTS, () -> InfinityChestGameTests::transactionsConserveImmutableIdentity);
        event.register(Registries.TEST_FUNCTION, ORDER, () -> InfinityChestGameTests::saveReorderedSlots);
        event.register(Registries.TEST_FUNCTION, CHANNEL_FILTER, () -> InfinityChestGameTests::filteredChannelClick);
        event.register(Registries.TEST_FUNCTION, CHANNEL_REUSE, () -> InfinityChestGameTests::rejectReusedChannelId);
        event.register(Registries.TEST_FUNCTION, CHANNEL_UPGRADE, () -> InfinityChestGameTests::upgradeLegacyChannel);
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Const.rl("infinity_chest"), new TestEnvironmentDefinition.AllOf());
        register(event, PROJECTION, environment);
        register(event, AMOUNTS, environment);
        register(event, ORDER, environment);
        register(event, CHANNEL_FILTER, environment);
        register(event, CHANNEL_REUSE, environment);
        register(event, CHANNEL_UPGRADE, environment);
    }

    @SubscribeEvent
    public static void seedClassicChannels(ServerAboutToStartEvent event) throws IOException {
        if (!(event.getServer() instanceof GameTestServer)) return;
        Path directory = event.getServer().getWorldPath(LevelResource.ROOT)
                .resolve("data/avaritia/tesseract").resolve(LEGACY_OWNER.toString());
        Files.createDirectories(directory);
        NbtIo.writeCompressed(classicChannelData("Legacy reused channel", LIVE_GENERATION, LEGACY_GOLD),
                directory.resolve(REUSED_LEGACY_ID.id() + ".dat"));
        NbtIo.writeCompressed(classicChannelData("Unversioned legacy channel", "", 42L),
                directory.resolve(UNVERSIONED_LEGACY_ID.id() + ".dat"));
    }

    private static CompoundTag classicChannelData(String name, String generation, long gold) {
        var items = new CompoundTag();
        items.putLong("minecraft:gold_ingot", gold);
        var fluids = new CompoundTag();
        fluids.putLong("minecraft:water", 1_200L);
        var energies = new CompoundTag();
        energies.putLong("avaritia:forge_energy", 42_000L);
        var tag = new CompoundTag();
        tag.putString("name", name);
        tag.put("items", items);
        tag.put("fluids", fluids);
        tag.put("energies", energies);
        if (!generation.isEmpty()) tag.putString("generation", generation);
        return tag;
    }

    private static void register(RegisterGameTestsEvent event, Identifier id, Holder<TestEnvironmentDefinition<?>> environment) {
        event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 100, 0, true)));
    }

    private static void pagedSyncRefreshesScrolledProjection(GameTestHelper helper) {
        var player = GameTestPlayers.create(helper, "ChestScrollGT");
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        ClientChestHandler chest = null;
        try {
            buffer.writeBlockPos(BlockPos.ZERO);
            buffer.writeUUID(player.getUUID());
            buffer.writeBoolean(false);
            buffer.writeUtf("");
            buffer.writeByte(6);
            buffer.writeUUID(UUID.randomUUID());
            InfinityChestMenu menu = new InfinityChestMenu(1, player.getInventory(), buffer);
            chest = (ClientChestHandler) menu.getChest();
            chest.clear();
            chest.addListener(menu.getChestContainer());
            List<ChestHandler.StoredItem> entries = new ArrayList<>();
            for (int index = 0; index < InfinityChestContainer.SIZE + 1; index++) {
                ItemStack stack = new ItemStack(Items.STONE);
                stack.set(DataComponents.CUSTOM_NAME, Component.literal("variant-" + index));
                entries.add(new ChestHandler.StoredItem(ItemResource.of(stack), index + 1L));
            }
            chest.fullUpdatePage(entries.subList(0, 50), true, false);
            helper.assertTrue(chest.variantCount() == 0 && menu.getChestContainer().totalVariants() == 0,
                    "incomplete full synchronization must not publish a partial map or projection");
            chest.fullUpdatePage(entries.subList(50, entries.size()), false, true);
            var projection = menu.getChestContainer();
            projection.scrollTo(1.0D);
            int last = entries.size() - InfinityChestContainer.WIDTH - 1;
            helper.assertTrue(projection.resource(last).equals(entries.getLast().resource())
                            && projection.amount(last) == entries.getLast().amount(),
                    "partial final row must show the final sorted identity and matching long amount");
            for (int slot = 0; slot <= last; slot++) {
                helper.assertTrue(ItemResource.of(projection.getItem(slot)).equals(projection.resource(slot))
                                && projection.amount(slot) == chest.amount(projection.resource(slot)),
                        "scrolled icon and quantity must belong to the same current identity");
            }
            ItemResource removed = projection.resource(0);
            var changed = new ChestHandler.StoredItem(entries.getLast().resource(), 1L);
            chest.update(List.of(changed), List.of(removed));
            helper.assertTrue(chest.amount(removed) == 0L && chest.amount(changed.resource()) == 1L,
                    "delta must replace quantities, not add or duplicate them");
            for (int slot = 0; slot < InfinityChestContainer.SIZE; slot++) {
                helper.assertTrue(!projection.resource(slot).equals(removed)
                                && projection.amount(slot) == chest.amount(projection.resource(slot)),
                        "delta must synchronously rebuild sorted snapshots without a removed identity");
            }
            chest.fullUpdatePage(List.of(new ChestHandler.StoredItem(entries.getFirst().resource(), 3L)), true, true);
            helper.assertTrue(!projection.canScroll() && projection.getScroll() == 0.0D
                            && projection.amount(0) == 3L && projection.getItem(1).isEmpty(),
                    "shrinking full state must reset scrolling and clear old page-tail slots");
        } finally {
            if (chest != null) chest.clear();
            buffer.release();
        }
        helper.succeed();
    }

    private static void transactionsConserveImmutableIdentity(GameTestHelper helper) {
        ChestHandler chest = new ChestHandler();
        ItemStack input = new ItemStack(Items.STONE);
        input.set(DataComponents.CUSTOM_NAME, Component.literal("original"));
        ItemResource identity = ItemResource.of(input);
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertTrue(chest.insertLong(identity, Long.MAX_VALUE - 2L, transaction) == Long.MAX_VALUE - 2L,
                    "long insertion must not truncate through int");
            transaction.commit();
        }
        input.set(DataComponents.CUSTOM_NAME, Component.literal("changed-input"));
        ItemStack exposed = identity.toStack();
        exposed.set(DataComponents.CUSTOM_NAME, Component.literal("changed-output"));
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertTrue(chest.insertLong(identity, 9L, transaction) == 2L,
                    "saturation must return only the accepted remainder");
            transaction.commit();
        }
        helper.assertTrue(chest.variantCount() == 1 && chest.amount(identity) == Long.MAX_VALUE,
                "external stack mutation must not change stored resource identity");
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertTrue(chest.extractLong(identity, 9L, transaction) == 9L, "rollback fixture must extract a real amount");
        }
        helper.assertTrue(chest.amount(identity) == Long.MAX_VALUE, "uncommitted extraction must restore the whole amount");
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertTrue(chest.extractLong(identity, Long.MAX_VALUE, transaction) == Long.MAX_VALUE,
                    "committed full extraction must return exactly the stored amount");
            transaction.commit();
        }
        helper.assertTrue(chest.isEmpty() && chest.amount(identity) == 0L && chest.getResource(0).isEmpty(),
                "final extraction must clear identity and quantity together");
        helper.succeed();
    }

    private static void saveReorderedSlots(GameTestHelper helper) {
        var data = new InfinityChestSavedData();
        var owner = UUID.randomUUID();
        var id = UUID.randomUUID();
        var chest = data.getOrCreate(owner, id);
        var first = ItemResource.of(new ItemStack(Items.IRON_INGOT));
        var second = ItemResource.of(new ItemStack(Items.DIAMOND));
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertTrue(chest.insertLong(first, 50, tx) == 50 && chest.insertLong(second, 80, tx) == 80,
                    "fixture inserts two resource variants in order");
            tx.commit();
        }
        helper.assertTrue(chest.getResource(0).equals(first), "first insertion owns slot zero");
        data.setDirty(false);
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertTrue(chest.extractLong(first, 49, tx) == 49 && chest.insertLong(first, 49, tx) == 49,
                    "partial extraction leaves the first slot allocated");
            tx.commit();
        }
        helper.assertTrue(!data.isDirty() && chest.getResource(0).equals(first), "net quantity and order unchanged keep data clean");
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertTrue(chest.extractLong(first, 50, tx) == 50 && chest.insertLong(first, 50, tx) == 50,
                    "full extraction drops the first slot before reinsert");
            tx.commit();
        }
        helper.assertTrue(data.isDirty() && chest.getResource(0).equals(second) && chest.getResource(1).equals(first)
                        && chest.amount(first) == 50 && chest.amount(second) == 80, "same quantities in new slot order mark data dirty");
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var encoded = InfinityChestSavedData.CODEC.encodeStart(ops, data).getOrThrow();
        var decoded = InfinityChestSavedData.CODEC.parse(ops, encoded).getOrThrow().getOrCreate(owner, id);
        helper.assertTrue(decoded.entries().equals(chest.entries()) && decoded.getResource(0).equals(second)
                        && decoded.getResource(1).equals(first), "production save codec reloads the exact reordered slots and amounts");
        helper.succeed();
    }

    private static void upgradeLegacyChannel(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var manager = ServerChannelManager.getInstance();
        var current = manager.getChannel(REUSED_LEGACY_ID);
        var old = manager.getChannel(UNVERSIONED_LEGACY_ID);
        helper.assertTrue(!current.isRemoved() && LIVE_GENERATION.equals(current.generation()),
                "classic channel import must retain its nonempty generation");
        helper.assertTrue(!old.isRemoved() && old.generation().isEmpty(), "unversioned records import with an empty generation");
        var gold = ItemResource.of(new ItemStack(Items.GOLD_INGOT));
        var imported = current.data();
        helper.assertTrue(current.items().getAmountAsLong(0) == LEGACY_GOLD && current.items().getResource(0).equals(gold)
                        && current.fluids().getAmountAsLong(0) == 1_200L && current.energy().getAmountAsLong() == 42_000L,
                "classic item, fluid and energy amounts survive import");

        var matching = loadTerminal(helper, new BlockPos(1, 2, 2), classicTerminal(REUSED_LEGACY_ID, LIVE_GENERATION));
        var mismatched = loadTerminal(helper, new BlockPos(2, 2, 2), classicTerminal(REUSED_LEGACY_ID, REMOVED_GENERATION));
        var unversioned = loadTerminal(helper, new BlockPos(3, 2, 2), classicTerminal(UNVERSIONED_LEGACY_ID, ""));
        var matchingItem = level.getCapability(Capabilities.Item.BLOCK, matching.getBlockPos(), Direction.UP);
        var rejectedItem = level.getCapability(Capabilities.Item.BLOCK, mismatched.getBlockPos(), Direction.UP);
        var oldItem = level.getCapability(Capabilities.Item.BLOCK, unversioned.getBlockPos(), Direction.UP);
        helper.assertTrue(matchingItem != null && rejectedItem != null && oldItem != null, "world exposes the three dry terminals");
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertTrue(rejectedItem.insert(gold, 1, tx) == 0, "stale nested generation cannot write to the replacement");
            tx.commit();
        }
        helper.assertTrue(mismatched.getChannelInfo() == null && current.data().equals(imported), "mismatched old terminal unbinds without changing channel data");
        helper.assertTrue(REUSED_LEGACY_ID.equals(matching.getChannelInfo()) && matching.getChannel() == current,
                "matching nested generation still resolves to the imported channel");
        helper.assertTrue(UNVERSIONED_LEGACY_ID.equals(unversioned.getChannelInfo()) && unversioned.getChannel() == old,
                "unversioned terminal still resolves to the unversioned channel");
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertTrue(matchingItem.extract(gold, 3, tx) == 3 && matchingItem.insert(gold, 5, tx) == 5
                            && oldItem.insert(gold, 1, tx) == 1, "valid upgraded capabilities can read and write");
            tx.commit();
        }
        helper.assertTrue(current.items().getAmountAsLong(0) == LEGACY_GOLD + 2 && old.items().getAmountAsLong(0) == 43L,
                "storage operations update only the matched channels");

        var storage = TesseractSavedData.load(level.getServer().overworld());
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        var encoded = TesseractSavedData.CODEC.encodeStart(ops, storage).getOrThrow();
        var decoded = TesseractSavedData.CODEC.parse(ops, encoded).getOrThrow();
        helper.assertTrue(decoded.legacyImported() && LIVE_GENERATION.equals(decoded.get(REUSED_LEGACY_ID).generation())
                        && decoded.get(REUSED_LEGACY_ID).data().equals(current.data())
                        && decoded.get(UNVERSIONED_LEGACY_ID).generation().isEmpty()
                        && decoded.get(UNVERSIONED_LEGACY_ID).data().equals(old.data()), "production SavedData codec preserves both imported channels");

        var matchTag = matching.saveCustomOnly(registries);
        var rejectedTag = mismatched.saveCustomOnly(registries);
        var oldTag = unversioned.saveCustomOnly(registries);
        helper.assertTrue(LIVE_GENERATION.equals(matchTag.getStringOr("channelGeneration", ""))
                        && !matchTag.getCompoundOrEmpty("channel").contains("generation")
                        && !rejectedTag.contains("channel") && !rejectedTag.contains("channelGeneration")
                        && !oldTag.contains("channelGeneration"), "production block entity save writes the modern form and preserves unbinding");
        matching.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, matchTag));
        mismatched.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, rejectedTag));
        unversioned.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, oldTag));
        helper.assertTrue(matching.getChannel() == current && mismatched.getChannelInfo() == null && unversioned.getChannel() == old,
                "reading modern block entity NBT preserves all three binding outcomes");

        var mixedTag = classicTerminal(REUSED_LEGACY_ID, REMOVED_GENERATION);
        mixedTag.putString("channelGeneration", LIVE_GENERATION);
        matching.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, mixedTag));
        helper.assertTrue(matching.getChannel() == current, "explicit top-level generation takes precedence over the legacy nested value");
        Const.LOGGER.info("Legacy Tesseract upgrade: matching gold={} water={} energy={}, stale binding rejected, unversioned gold={}, codecs verified",
                current.items().getAmountAsLong(0), current.fluids().getAmountAsLong(0), current.energy().getAmountAsLong(),
                old.items().getAmountAsLong(0));
        helper.succeed();
    }

    private static CompoundTag classicTerminal(ChannelInfo reference, String generation) {
        var owner = UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, reference.owner()).getOrThrow();
        var channel = new CompoundTag();
        channel.put("channelOwner", owner);
        channel.putInt("channelID", reference.id());
        if (!generation.isEmpty()) channel.putString("generation", generation);
        var tag = new CompoundTag();
        tag.put("owner", owner);
        tag.put("channel", channel);
        return tag;
    }

    private static TesseractTile loadTerminal(GameTestHelper helper, BlockPos relative, CompoundTag tag) {
        helper.setBlock(relative, ModBlocks.tesseract.get());
        var level = helper.getLevel();
        var tile = (TesseractTile) level.getBlockEntity(helper.absolutePos(relative));
        tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        return tile;
    }

    private static void filteredChannelClick(GameTestHelper helper) {
        var player = GameTestPlayers.create(helper, "ChannelFilterGT");
        var manager = ServerChannelManager.getInstance();
        var reference = manager.create(player, "filtered", false);
        var pos = new BlockPos(1, 2, 2);
        helper.setBlock(pos, ModBlocks.tesseract.get());
        var block = helper.absolutePos(pos);
        var tile = (TesseractTile) helper.getLevel().getBlockEntity(block);
        tile.setOwner(player.getUUID());
        tile.setChannel(reference);
        tile.setSortType((byte) 4);
        player.setPos(block.getX() + 0.5, block.getY(), block.getZ() + 0.5);
        var channel = tile.getChannel();
        var gold = ItemResource.of(new ItemStack(Items.GOLD_INGOT));
        var iron = ItemResource.of(new ItemStack(Items.IRON_INGOT));
        channel.insert(gold.toStack(23));
        channel.insert(iron.toStack(13));
        var server = new TesseractMenu(1, player.getInventory(), tile);
        player.containerMenu = server;
        // A non-server player exercises the local projection with a loaded block entity.
        var mirror = ClientChannelManager.getInstance().channel();
        var local = helper.makeMockPlayer(GameType.SURVIVAL);
        var client = new TesseractMenu(1, local.getInventory(), tile);
        try {
            mirror.replace(channel.data());
            helper.assertTrue(client.projected().entry(0).item().equals(gold), "fixture starts with gold");
            client.setFilterFromClient("iron");
            helper.assertTrue(client.projected().entry(0).item().equals(iron) && client.projected().amount(0) == 13,
                    "filter must immediately use the client mirror despite a loaded tile");
            helper.assertTrue(tile.getFilter().isEmpty(), "local filtering must not write the terminal");
            server.clicked(TesseractMenu.CHANNEL_START, 0, ContainerInput.QUICK_MOVE, player);
            helper.assertTrue(channel.itemAmount(gold) == 23, "a bare slot number must not extract gold");
            var selected = new C2SChannelClickPack(1, 0, 0, ContainerInput.QUICK_MOVE, client.projected().entry(0));
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            try {
                C2SChannelClickPack.STREAM_CODEC.encode(buffer, selected);
                var decoded = C2SChannelClickPack.STREAM_CODEC.decode(buffer);
                helper.assertTrue(decoded.equals(selected) && !buffer.isReadable(), "resource click round trip");
                // The server still sees gold at index zero. Only the selected iron may move.
                server.clickResource(decoded);
            } finally {
                buffer.release();
            }
            helper.assertTrue(player.getInventory().countItem(Items.IRON_INGOT) == 13
                            && channel.itemAmount(iron) == 0 && channel.itemAmount(gold) == 23,
                    "selection survives different client and server filters");
            server.clickResource(selected);
            mirror.replace(channel.data());
            helper.assertTrue(client.projected().isEmpty(), "delta removes the last matching item");
            server.setFilterFromClient("iron");
            helper.assertTrue(server.projected().isEmpty() && tile.getFilter().equals("iron"), "server applies its filter");
            client.setFilterFromClient("no-match");
            server.clickResource(new C2SChannelClickPack(1, 0, 0, ContainerInput.QUICK_MOVE, client.projected().entry(0)));
            helper.assertTrue(channel.itemAmount(gold) == 23 && player.getInventory().countItem(Items.GOLD_INGOT) == 0,
                    "a stale click or a filtered blank never takes the replacement item");
            var blank = client.projected().entry(0);
            var named = gold.toStack(2);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("distinct"));
            var variant = ItemResource.of(named);
            server.setCarried(named);
            server.clickResource(new C2SChannelClickPack(1, 0, 0, ContainerInput.PICKUP, blank));
            helper.assertTrue(server.getCarried().isEmpty() && channel.itemAmount(variant) == 2,
                    "deposit into a blank slot uses the actual cursor including components");
            mirror.replace(channel.data());
            client.setFilterFromClient("distinct");
            var match = client.projected().entry(0);
            server.clickResource(new C2SChannelClickPack(2, 0, 0, ContainerInput.PICKUP, match));
            server.clickResource(new C2SChannelClickPack(1, -1, 0, ContainerInput.PICKUP, match));
            tile.setLocked(true);
            tile.setOwner(UUID.randomUUID());
            server.clickResource(new C2SChannelClickPack(1, 0, 0, ContainerInput.PICKUP, match));
            helper.assertTrue(channel.itemAmount(variant) == 2 && server.getCarried().isEmpty(),
                    "wrong menu, invalid grid index and lost permission reject the click");
            tile.setOwner(player.getUUID());
            server.clickResource(new C2SChannelClickPack(1, 0, 0, ContainerInput.PICKUP, match));
            helper.assertTrue(channel.itemAmount(variant) == 0 && channel.itemAmount(gold) == 23
                    && ItemResource.of(server.getCarried()).equals(variant) && server.getCarried().getCount() == 2,
                    "only the selected variant returns to the cursor");
            server.setCarried(ItemStack.EMPTY);
            mirror.replace(channel.data());
            client.setFilterFromClient("");
            server.setFilterFromClient("");
            helper.assertTrue(client.projected().entry(0).item().equals(gold) && server.projected().amount(0) == 23
                    && tile.getFilter().isEmpty(), "clearing search restores the remaining gold");
        } finally {
            mirror.clearListener();
            mirror.replace(null);
            server.removed(player);
            player.containerMenu = player.inventoryMenu;
            channel.extract(gold, 23);
            channel.extract(iron, 13);
            manager.remove(player, reference);
        }
        helper.succeed();
    }

    private static void rejectReusedChannelId(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = GameTestPlayers.create(helper, "ChannelReuseGT");
        var manager = ServerChannelManager.getInstance();
        var oldPos = new BlockPos(1, 2, 2);
        var otherPos = new BlockPos(3, 2, 2);
        helper.setBlock(oldPos, ModBlocks.tesseract.get());
        helper.setBlock(otherPos, ModBlocks.tesseract.get());
        var old = (TesseractTile) level.getBlockEntity(helper.absolutePos(oldPos));
        var other = (TesseractTile) level.getBlockEntity(helper.absolutePos(otherPos));
        var reference = manager.create(player, "deleted", false);
        helper.assertTrue(reference != null, "the real manager creates a private channel");
        var deleted = manager.getChannel(reference);
        old.setChannel(reference);
        other.setChannel(reference);
        var capability = level.getCapability(Capabilities.Item.BLOCK, old.getBlockPos(), Direction.UP);
        helper.assertTrue(capability != null && old.getChannel() == deleted && other.getChannel() == deleted,
                "two dry terminal block entities expose the same channel");
        helper.assertTrue(manager.remove(player, other.getChannelInfo()), "the other terminal resolves and deletes the selected empty channel");
        helper.runAfterDelay(8, () -> {
            var reused = manager.create(player, "replacement", false);
            helper.assertTrue(reference.equals(reused), "the manager reuses the same numeric id");
            var replacement = manager.getChannel(reused);
            var iron = ItemResource.of(new ItemStack(Items.IRON_INGOT));
            try {
                helper.assertTrue(deleted.isRemoved() && replacement != deleted && !replacement.isRemoved()
                                && !replacement.generation().equals(deleted.generation()), "numeric reuse preserves distinct identities");
                try (Transaction tx = Transaction.openRoot()) {
                    helper.assertTrue(capability.insert(iron, 1, tx) == 0, "the cached proxy rejects writes before menu lookup");
                    tx.commit();
                }
                helper.assertTrue(old.getChannelInfo() == null && old.getChannel().isRemoved() && replacement.isEmpty(),
                        "the untouched dry terminal cannot open the replacement channel");
                old.setChannel(reused);
                helper.assertTrue(old.getChannel() == replacement, "explicit selection restores the binding");
            } finally {
                manager.remove(player, reused);
            }
            helper.succeed();
        });
    }
}
