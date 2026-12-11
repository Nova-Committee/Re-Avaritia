package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.container.InfinityChestContainer;
import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.chest.ChestHandler;
import committee.nova.mods.avaritia.core.chest.ClientChestHandler;
import committee.nova.mods.avaritia.core.chest.InfinityChestSavedData;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = "avaritia_gametest")
public final class InfinityChestGameTests {
    private static final Identifier PROJECTION = Const.rl("infinity_chest_projection_sync");
    private static final Identifier AMOUNTS = Const.rl("infinity_chest_identity_amounts");

    private static final Identifier ORDER = Const.rl("infinity_chest_transaction_slot_order");
    private static final Identifier CHANNEL_REUSE = Const.rl("tesseract_dry_channel_generation");

    private InfinityChestGameTests() {
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, PROJECTION, () -> InfinityChestGameTests::pagedSyncRefreshesScrolledProjection);
        event.register(Registries.TEST_FUNCTION, AMOUNTS, () -> InfinityChestGameTests::transactionsConserveImmutableIdentity);
        event.register(Registries.TEST_FUNCTION, ORDER, () -> InfinityChestGameTests::saveReorderedSlots);
        event.register(Registries.TEST_FUNCTION, CHANNEL_REUSE, () -> InfinityChestGameTests::rejectReusedChannelId);
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition> environment = event.registerEnvironment(
                Const.rl("infinity_chest"), new TestEnvironmentDefinition.AllOf(java.util.List.of()));
        register(event, PROJECTION, environment);
        register(event, AMOUNTS, environment);
        register(event, ORDER, environment);
        register(event, CHANNEL_REUSE, environment);
    }

    private static void register(RegisterGameTestsEvent event, Identifier id, Holder<TestEnvironmentDefinition> environment) {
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
