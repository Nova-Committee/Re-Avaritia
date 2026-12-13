package committee.nova.mods.avaritia.gametest;

import appeng.api.AECapabilities;
import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.Settings;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageCells;
import appeng.api.util.AEColor;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.me.storage.NetworkStorage;
import appeng.parts.storagebus.StorageBusPart;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePacket;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.channel.TesseractSavedData;
import committee.nova.mods.avaritia.core.chest.InfinityChestSavedData;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static appeng.api.config.Actionable.MODULATE;
import static appeng.api.config.Actionable.SIMULATE;

@EventBusSubscriber(modid = "avaritia_gametest")
public final class Ae2StorageGameTests {
    private static final Identifier GRID = Const.rl("modern_ae2_storage_grid");
    private static final Identifier SAVES = Const.rl("modern_ae2_storage_observers");
    private static final Identifier CELL = Const.rl("modern_ae2_creative_cell");
    private static final long LARGE = 3_500_000_000L;
    private static final IActionSource SOURCE = IActionSource.empty();

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        if (!ModList.get().isLoaded("ae2")) return;
        event.register(Registries.TEST_FUNCTION, GRID, () -> Ae2StorageGameTests::grid);
        event.register(Registries.TEST_FUNCTION, CELL, () -> Ae2StorageGameTests::creativeCell);
        event.register(Registries.TEST_FUNCTION, SAVES, () -> Ae2StorageGameTests::persistenceAndObservers);
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        if (!ModList.get().isLoaded("ae2")) return;
        var environment = event.registerEnvironment(Const.rl("modern_ae2_storage"), new TestEnvironmentDefinition.AllOf());
        for (var id : List.of(GRID, SAVES, CELL)) {
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 180, 0, true)));
        }
    }

    private static void creativeCell(GameTestHelper helper) {
        var level = helper.getLevel();
        var key = ResourceKey.create(Registries.RECIPE, Const.rl("ae2_creative_energy_cell"));
        helper.assertTrue(level.recipeAccess().byKey(key).isPresent(), "missing AE2 creative energy cell recipe");

        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, ModBlocks.extreme_crafting_table.get().defaultBlockState());
        var table = (TierCraftTile) level.getBlockEntity(pos);
        var player = GameTestPlayers.create(helper, "CellCraft");
        player.setPos(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        var ingredients = Map.of('A', AEBlocks.VIBRATION_CHAMBER.asItem(), 'B', AEItems.CALCULATION_PROCESSOR.asItem(),
                'C', ModItems.infinity_ingot.get(), 'D', AEItems.CELL_COMPONENT_256K.asItem(),
                'X', AEItems.SINGULARITY.asItem(), 'Y', AEBlocks.DENSE_ENERGY_CELL.asItem());
        String pattern = "YYYYXYYYY" + "YCACXCACY" + "YACBXBCAY" + "YCBBXBBCY" + "XXXXDXXXX"
                + "YCBBXBBCY" + "YACBXBCAY" + "YCACXCACY" + "YYYYXYYYY";
        var inventory = table.getInventory();
        for (int i = 0; i < pattern.length(); i++) {
            inventory.setStackInSlot(i, new ItemStack(ingredients.get(pattern.charAt(i))));
        }
        var menu = (TierCraftMenu) table.createMenu(1, player.getInventory());
        helper.assertTrue(ItemStack.matches(menu.getSlot(0).getItem(), AEBlocks.CREATIVE_ENERGY_CELL.stack()),
                "the real table must preview one creative energy cell");
        inventory.setStackInSlot(40, new ItemStack(Items.STONE));
        helper.assertTrue(menu.quickMoveStack(player, 0).isEmpty() && player.getInventory().isEmpty(),
                "wrong center must invalidate the preview");
        for (int i = 0; i < 81; i++) {
            var expected = i == 40 ? Items.STONE : ingredients.get(pattern.charAt(i));
            helper.assertTrue(ItemStack.matches(inventory.getStackInSlot(i), new ItemStack(expected)), "lost input " + i);
        }
        inventory.setStackInSlot(40, AEItems.CELL_COMPONENT_256K.stack());
        var restored = (TierCraftMenu) table.createMenu(2, player.getInventory());
        restored.quickMoveStack(player, 0);
        helper.assertTrue(player.getInventory().countItem(AEBlocks.CREATIVE_ENERGY_CELL.asItem()) == 1
                && inventory.getStacks().stream().allMatch(ItemStack::isEmpty), "consume 81 inputs for one cell");
        helper.succeed();
    }

    private static void grid(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = GameTestPlayers.create(helper, "ModernMEGrid");
        var manager = Objects.requireNonNull(ServerChannelManager.getInstance());
        var first = Objects.requireNonNull(manager.create(player, "first", false));
        var second = Objects.requireNonNull(manager.create(player, "second", false));
        var main = manager.getChannel(first);
        var other = manager.getChannel(second);
        var leftTerminal = terminal(helper, new BlockPos(1, 1, 1));
        var rightTerminal = terminal(helper, new BlockPos(3, 1, 1));
        leftTerminal.setChannel(first);
        rightTerminal.setChannel(first);
        var leftView = nativeStorage(helper, leftTerminal.getBlockPos());
        var rightView = nativeStorage(helper, rightTerminal.getBlockPos());
        var gold = Objects.requireNonNull(AEItemKey.of(Items.GOLD_INGOT));
        var water = variantWater();
        helper.assertTrue(leftView.insert(gold, LARGE, MODULATE, SOURCE) == LARGE
                        && leftView.insert(water, LARGE, MODULATE, SOURCE) == LARGE,
                "the native capability preserves long item and fluid quantities");
        helper.assertTrue(level.getCapability(Capabilities.Item.BLOCK, leftTerminal.getBlockPos(), Direction.NORTH) != null
                        && level.getCapability(Capabilities.Fluid.BLOCK, leftTerminal.getBlockPos(), Direction.NORTH) != null,
                "AE2 coexists with normal item and fluid transfer capabilities");

        var left = bus(helper, player, new BlockPos(1, 1, 2), 20);
        var right = bus(helper, player, new BlockPos(3, 1, 2), 10);
        PartHelper.setPart(level, helper.absolutePos(new BlockPos(2, 1, 2)), null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        helper.setBlock(new BlockPos(2, 1, 1), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var chunks = List.of(leftTerminal.getBlockPos(), rightTerminal.getBlockPos(), left.getBlockEntity().getBlockPos(),
                        right.getBlockEntity().getBlockPos()).stream()
                .map(pos -> new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4)).distinct()
                .filter(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true)).toList();
        helper.runAfterDelay(70, () -> {
            try {
                helper.assertTrue(left.getGridNode().isActive() && right.getGridNode().isActive()
                        && left.getGridNode().getGrid() == right.getGridNode().getGrid(), "two active buses share the grid");
                var inventory = left.getGridNode().getGrid().getStorageService().getInventory();
                var available = inventory.getAvailableStacks();
                helper.assertTrue(available.get(gold) == LARGE && available.get(water) == LARGE
                                && available.get(AEFluidKey.of(Fluids.WATER)) == 0,
                        "two mounts expose each component-sensitive key from one backing channel once");
                helper.assertTrue(inventory.extract(water, Long.MAX_VALUE, SIMULATE, SOURCE) == LARGE
                                && inventory.extract(water, LARGE, MODULATE, SOURCE) == LARGE
                                && inventory.insert(water, LARGE, MODULATE, SOURCE) == LARGE
                                && main.fluidAmount(water.toResource()) == LARGE,
                        "component fluid extraction and insertion remain exact through two real buses");

                rightTerminal.setChannel(second);
                leftView.insert(gold, Long.MAX_VALUE - 3 - LARGE, MODULATE, SOURCE);
                rightView.insert(gold, 5, MODULATE, SOURCE);
                long channels = inventory.getAvailableStacks().get(gold);
                var cell = Objects.requireNonNull(StorageCells.getCellInventory(AEItems.ITEM_CELL_1K.stack(), null));
                helper.assertTrue(cell.insert(gold, 5, MODULATE, SOURCE) == 5, "native 1K cell fixture has five ingots");
                long cellFirst = mixedMount(left, cell, gold, true);
                long channelFirst = mixedMount(left, cell, gold, false);
                helper.assertTrue(channels == Long.MAX_VALUE && cellFirst == Long.MAX_VALUE && channelFirst == Long.MAX_VALUE,
                        "all three orders saturate: " + channels + "/" + cellFirst + "/" + channelFirst);
                helper.assertTrue(rightView.extract(gold, 5, MODULATE, SOURCE) == 5 && other.isEmpty(),
                        "changing the held capability selects the second channel");
                leftView.extract(gold, 8, MODULATE, SOURCE);
                rightTerminal.setChannel(first);
                quote(helper, inventory, right, gold, leftView);

                rightTerminal.setChannel(null);
                helper.assertTrue(rightView.insert(gold, 1, MODULATE, SOURCE) == 0, "held view rejects an unbound terminal");
                right.getUpgrades().setItemDirect(0, AEItems.VOID_CARD.stack());
                right.tickingRequest(right.getGridNode(), 1);
                helper.assertTrue(inventory.insert(gold, 64, SIMULATE, SOURCE) == 11
                                && inventory.insert(gold, 64, MODULATE, SOURCE) == 11,
                        "an unbound void bus must not consume the excess from the valid channel");
                right.getUpgrades().setItemDirect(0, ItemStack.EMPTY);
                right.tickingRequest(right.getGridNode(), 1);
                rightTerminal.setChannel(second);
                helper.assertTrue(manager.remove(player, second), "remove empty second channel through normal manager");
                var replacement = Objects.requireNonNull(manager.create(player, "replacement", false));
                var newChannel = manager.getChannel(replacement);
                var savedReference = rightTerminal.saveCustomOnly(level.registryAccess());
                helper.assertTrue(second.equals(replacement) && !newChannel.generation().equals(other.generation())
                                && rightView.insert(gold, 1, SIMULATE, SOURCE) == 0 && rightView.getAvailableStacks().isEmpty()
                                && savedReference.equals(rightTerminal.saveCustomOnly(level.registryAccess())),
                        "stale channel reference is rejected without rewriting the block during a quote");
                helper.assertTrue(rightView.insert(gold, 1, MODULATE, SOURCE) == 0
                                && rightTerminal.getChannelInfo() == null && newChannel.isEmpty(), "stale identity cannot write into the reused ID");
                rightTerminal.setChannel(replacement);
                helper.assertTrue(rightView.insert(gold, 1, MODULATE, SOURCE) == 1, "explicit rebinding restores the same held view");
                rightView.extract(gold, Long.MAX_VALUE, MODULATE, SOURCE);
                leftView.extract(gold, Long.MAX_VALUE, MODULATE, SOURCE);
                leftView.extract(water, LARGE, MODULATE, SOURCE);
                manager.remove(player, first);
                manager.remove(player, replacement);
                Const.LOGGER.info("Modern AE2 saturation: A/A={}, cell/A={}, A/cell={}; water {} and generation isolation passed",
                        channels, cellFirst, channelFirst, LARGE);
                helper.succeed();
            } finally {
                chunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
            }
        });
    }

    private static long mixedMount(StorageBusPart bus, MEStorage cell, AEItemKey key, boolean cellFirst) {
        var storage = new NetworkStorage();
        bus.mountInventories((mount, priority) -> {
            storage.mount(priority, mount);
            storage.mount(priority + (cellFirst ? 1 : -1), cell);
        });
        return storage.getAvailableStacks().get(key);
    }

    private static void quote(GameTestHelper helper, MEStorage grid, StorageBusPart low, AEItemKey key, MEStorage direct) {
        long plainQuote = grid.insert(key, 64, SIMULATE, SOURCE);
        long plainWrite = grid.insert(key, 64, MODULATE, SOURCE);
        helper.assertTrue(plainQuote == 11 && plainWrite == 11 && direct.getAvailableStacks().get(key) == Long.MAX_VALUE,
                "a second plain mount cannot quote already reserved capacity");
        direct.extract(key, 11, MODULATE, SOURCE);
        low.getUpgrades().setItemDirect(0, AEItems.VOID_CARD.stack());
        low.tickingRequest(low.getGridNode(), 1);
        long voidQuote = grid.insert(key, 64, SIMULATE, SOURCE);
        helper.assertTrue(direct.getAvailableStacks().get(key) == Long.MAX_VALUE - 11, "quoted void insertion does not mutate stock");
        long voidWrite = grid.insert(key, 64, MODULATE, SOURCE);
        long stored = direct.getAvailableStacks().get(key) - (Long.MAX_VALUE - 11);
        helper.assertTrue(voidQuote == 64 && voidWrite == 64 && stored == 11,
                "native low-priority void bus accepts the overflow: " + voidQuote + "/" + voidWrite + ", stored=" + stored);
        direct.extract(key, 11, MODULATE, SOURCE);
        low.getConfig().setStack(0, new GenericStack(AEItemKey.of(Items.DIAMOND), 1));
        low.tickingRequest(low.getGridNode(), 1);
        helper.assertTrue(grid.insert(key, 64, SIMULATE, SOURCE) == 11, "per-bus partition filters the void quote");
        low.getConfig().setStack(0, new GenericStack(key, 1));
        low.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ);
        low.tickingRequest(low.getGridNode(), 1);
        helper.assertTrue(grid.insert(key, 64, SIMULATE, SOURCE) == 11, "void bus honors read-only access");
        low.getUpgrades().setItemDirect(0, ItemStack.EMPTY);
        low.getConfig().setStack(0, null);
        low.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ_WRITE);
        low.tickingRequest(low.getGridNode(), 1);
        Const.LOGGER.info("Modern AE2 quotes: ordinary={}/{}, void={}/{}, stored={}, voided={}",
                plainQuote, plainWrite, voidQuote, voidWrite, stored, voidWrite - stored);
    }

    private static void persistenceAndObservers(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var player = GameTestPlayers.create(helper, "ModernMEWatcher");
        var online = onlinePlayers(server);
        online.put(player.getUUID(), player);
        var capture = new Capture(server, player);
        player.connection = capture;
        var reference = Objects.requireNonNull(ServerChannelManager.getInstance().create(player, "observed", false));
        var terminal = terminal(helper, new BlockPos(1, 1, 1));
        terminal.setChannel(reference);
        var channelView = nativeStorage(helper, terminal.getBlockPos());
        var chestPos = new BlockPos(3, 1, 1);
        helper.setBlock(chestPos, ModBlocks.infinity_chest.get());
        var chest = (InfinityChestTile) level.getBlockEntity(helper.absolutePos(chestPos));
        var chestView = nativeStorage(helper, chest.getBlockPos());
        var chestData = server.overworld().getDataStorage().computeIfAbsent(InfinityChestSavedData.TYPE);
        var channelData = server.overworld().getDataStorage().computeIfAbsent(TesseractSavedData.TYPE);
        var variant = new ItemStack(Items.DIAMOND_PICKAXE);
        variant.set(DataComponents.CUSTOM_NAME, Component.literal("Modern AE2 Audit Pick"));
        variant.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 3);
        var key = Objects.requireNonNull(AEItemKey.of(variant));
        var water = variantWater();

        var owner = player.getUUID();
        var id = UUID.randomUUID();
        var legacyChest = new CompoundTag();
        legacyChest.put("owner", UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, owner).getOrThrow());
        legacyChest.put("channelID", UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, id).getOrThrow());
        chest.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), legacyChest));
        boolean wasDirty = chestData.isDirty();
        chestData.setDirty(false);
        helper.assertTrue(chestView.insert(key, LARGE, SIMULATE, SOURCE) == LARGE && chestView.getAvailableStacks().isEmpty()
                        && chestView.extract(key, 1, MODULATE, SOURCE) == 0 && !chestData.contains(owner, id) && !chestData.isDirty(),
                "new owned chest reads and quotes never create a SavedData entry");
        if (wasDirty) chestData.setDirty();

        var channelMenu = new TesseractMenu(1, player.getInventory(), terminal);
        player.containerMenu = channelMenu;
        capture.channel = 0;
        boolean channelWasDirty = channelData.isDirty();
        channelData.setDirty(false);
        helper.assertTrue(channelView.insert(water, LARGE, SIMULATE, SOURCE) == LARGE && channelView.getAvailableStacks().isEmpty()
                        && channelView.extract(key, 1, MODULATE, SOURCE) == 0 && !channelData.isDirty() && capture.channel == 0,
                "native quotes, enumeration and zero writes leave channel clean and send nothing");
        if (channelWasDirty) channelData.setDirty();
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(capture.channel == 0, "quotes must not have queued a channel delta");
            channelData.setDirty(false);
            helper.assertTrue(channelView.insert(key, LARGE, MODULATE, SOURCE) == LARGE
                            && channelView.insert(water, LARGE, MODULATE, SOURCE) == LARGE && channelData.isDirty(),
                    "native item/fluid writes mark the production channel SavedData dirty");
            helper.assertTrue(channelView.extract(key, 1, MODULATE, SOURCE) == 1
                            && channelView.insert(key, 1, MODULATE, SOURCE) == 1, "named component variant is transferable by exact identity");
            helper.runAfterDelay(8, () -> {
                helper.assertTrue(capture.channel == 1, "all native channel writes coalesce into one viewer delta");
                var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
                var roundTrip = TesseractSavedData.CODEC.parse(ops, TesseractSavedData.CODEC.encodeStart(ops, channelData).getOrThrow()).getOrThrow();
                var channel = roundTrip.get(reference);
                helper.assertTrue(channel.itemAmount(key.toResource()) == LARGE && channel.fluidAmount(water.toResource()) == LARGE
                                && channel.itemAmount(AEItemKey.of(Items.DIAMOND_PICKAXE).toResource()) == 0,
                        "codec round-trip preserves exact item and fluid component patches and long counts");
                channelMenu.removed(player);
                var chestMenu = new InfinityChestMenu(2, player.getInventory(), chest);
                player.containerMenu = chestMenu;
                capture.chest = 0;
                chestData.setDirty(false);
                helper.assertTrue(chestView.insert(key, LARGE, MODULATE, SOURCE) == LARGE && chestData.isDirty()
                                && chestView.extract(key, 1, MODULATE, SOURCE) == 1 && chestView.insert(key, 1, MODULATE, SOURCE) == 1,
                        "ordinary and tagged native chest operations go through the SavedData dirty callback");
                helper.runAfterDelay(8, () -> {
                    try {
                        helper.assertTrue(capture.chest == 1 && capture.channel == 1, "chest writes coalesce once, former channel menu gets nothing further");
                        var disk = InfinityChestSavedData.CODEC.parse(ops, InfinityChestSavedData.CODEC.encodeStart(ops, chestData).getOrThrow()).getOrThrow();
                        helper.assertTrue(disk.get(owner, id).amount(key.toResource()) == LARGE
                                        && chestView.getAvailableStacks().get(key) == LARGE,
                                "chest native key and actual SavedData codec retain full item components");
                        Const.LOGGER.info("Modern AE2 SavedData component counts: chest={}, channel={}, fluid={}; channel/chest one delta each", LARGE, LARGE, LARGE);
                        helper.succeed();
                    } finally {
                        chestMenu.removed(player);
                        online.remove(player.getUUID(), player);
                    }
                });
            });
        });
    }

    private static TesseractTile terminal(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.tesseract.get());
        return (TesseractTile) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    private static StorageBusPart bus(GameTestHelper helper, ServerPlayer player, BlockPos relative, int priority) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(relative);
        PartHelper.setPart(level, pos, null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var part = PartHelper.setPart(level, pos, Direction.NORTH, player, AEParts.STORAGE_BUS.asItem());
        part.setPriority(priority);
        return part;
    }

    private static AEFluidKey variantWater() {
        var water = new FluidStack(Fluids.WATER, 1);
        water.set(DataComponents.CUSTOM_NAME, Component.literal("Modern AE2 Tagged Water"));
        return Objects.requireNonNull(AEFluidKey.of(water));
    }

    private static MEStorage nativeStorage(GameTestHelper helper, BlockPos pos) {
        return Objects.requireNonNull(helper.getLevel().getCapability(AECapabilities.ME_STORAGE, pos, Direction.UP), "AE2 capability missing at " + pos);
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, ServerPlayer> onlinePlayers(MinecraftServer server) {
        try {
            var field = PlayerList.class.getDeclaredField("playersByUUID");
            field.setAccessible(true);
            return (Map<UUID, ServerPlayer>) field.get(server.getPlayerList());
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    private static final class Capture extends ServerGamePacketListenerImpl {
        private int channel;
        private int chest;

        Capture(MinecraftServer server, ServerPlayer player) {
            super(server, new Connection(PacketFlow.SERVERBOUND), player, CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        @Override
        public void send(Packet<?> packet) {
            if (packet instanceof ClientboundCustomPayloadPacket custom) {
                if (custom.payload() instanceof S2CChannelStatePack) channel++;
                if (custom.payload() instanceof S2CInfinityChestStatePacket) chest++;
            }
        }

        @Override
        public void send(Packet<?> packet, ChannelFutureListener listener) {
            send(packet);
        }
    }
}
