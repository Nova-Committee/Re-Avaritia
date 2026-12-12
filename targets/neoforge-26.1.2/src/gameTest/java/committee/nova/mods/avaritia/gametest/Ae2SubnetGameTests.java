package committee.nova.mods.avaritia.gametest;

import appeng.api.AECapabilities;
import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.Settings;
import appeng.api.config.StorageFilter;
import appeng.api.config.YesNo;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.IPartHost;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageCells;
import appeng.api.util.AEColor;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.me.storage.NetworkStorage;
import appeng.parts.storagebus.StorageBusPart;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ChannelInfo;
import committee.nova.mods.avaritia.core.channel.ServerChannel;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.channel.TesseractSavedData;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static appeng.api.config.Actionable.MODULATE;
import static appeng.api.config.Actionable.SIMULATE;

@EventBusSubscriber(modid = "avaritia_gametest")
public final class Ae2SubnetGameTests {
    private static final IActionSource SOURCE = IActionSource.empty();
    private static final Identifier ROUTES = Const.rl("modern_ae2_subnet_chest_routes");
    private static final long NEAR_MAX = Long.MAX_VALUE - 3;

    private enum Topology {
        SINGLE, NESTED, DISTINCT_CHANNELS, SAME_SUBNET, SHARED_CHANNEL, PARTITIONS, REJECTED;

        final Identifier id = Const.rl("modern_ae2_subnet_" + name().toLowerCase(Locale.ROOT));
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        if (!ModList.get().isLoaded("ae2")) return;
        event.register(Registries.TEST_FUNCTION, ROUTES, () -> Ae2SubnetGameTests::chestRoutes);
        for (var topology : Topology.values()) {
            event.register(Registries.TEST_FUNCTION, topology.id, () -> helper -> runSubnet(helper, topology));
        }
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        if (!ModList.get().isLoaded("ae2")) return;
        var environment = event.registerEnvironment(Const.rl("modern_ae2_subnet"), new TestEnvironmentDefinition.AllOf());
        var ids = Stream.concat(Stream.of(ROUTES), Stream.of(Topology.values()).map(topology -> topology.id));
        for (var id : ids.toList()) {
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 180, 0, true)));
        }
    }

    private static void runSubnet(GameTestHelper helper, Topology topology) {
        var level = helper.getLevel();
        var player = GameTestPlayers.create(helper, "ModernMESubnet");
        var manager = Objects.requireNonNull(ServerChannelManager.getInstance());
        var key = AEItemKey.of(Items.GOLD_INGOT);
        var reference = Objects.requireNonNull(manager.create(player, "subnet", false));
        var channel = manager.getChannel(reference);
        channel.transferItemDirect(key.toResource(), NEAR_MAX, false, false);
        var sibling = topology == Topology.DISTINCT_CHANNELS
                ? Objects.requireNonNull(manager.create(player, "second", false)) : reference;
        if (sibling != reference) manager.getChannel(sibling).transferItemDirect(key.toResource(), NEAR_MAX, false, false);

        var mainPos = new BlockPos(2, 1, 2);
        var drivePos = new BlockPos(2, 1, 1);
        var firstInterface = new BlockPos(3, 1, 2);
        var childPos = firstInterface.above();
        var leftInterface = new BlockPos(1, 1, 2);
        var leftChild = leftInterface.above();
        var nestedInterface = childPos.east();
        var grandchild = nestedInterface.above();
        if (topology == Topology.REJECTED) drivePos = childPos.above();
        helper.setBlock(drivePos, AEBlocks.DRIVE.block());
        var drive = (DriveBlockEntity) level.getBlockEntity(helper.absolutePos(drivePos));
        var cellStack = AEItems.ITEM_CELL_1K.stack();
        var cell = StorageCells.getCellInventory(cellStack, null);
        helper.assertTrue(cell != null && cell.insert(key, 5, MODULATE, SOURCE) == 5,
                "the physical ME drive receives five ingots");
        cell.persist();
        drive.getInternalInventory().setItemDirect(0, cellStack);
        helper.setBlock(firstInterface, AEBlocks.INTERFACE.block());
        var first = bus(helper, player, mainPos, Direction.EAST);
        first.setPriority(20);
        cable(helper, player, mainPos.south());
        helper.setBlock(mainPos.south().south(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(childPos.north(), AEBlocks.CREATIVE_ENERGY_CELL.block());

        StorageBusPart second = null;
        StorageBusPart filtered = null;
        if (topology == Topology.SAME_SUBNET || topology == Topology.PARTITIONS || topology == Topology.REJECTED) {
            second = bus(helper, player, firstInterface.south(), Direction.NORTH);
            second.setPriority(10);
            filtered = bindSubnetTerminal(helper, player, childPos, Direction.EAST, reference);
        } else if (topology == Topology.DISTINCT_CHANNELS || topology == Topology.SHARED_CHANNEL) {
            helper.setBlock(leftInterface, AEBlocks.INTERFACE.block());
            second = bus(helper, player, mainPos, Direction.WEST);
            second.setPriority(10);
            helper.setBlock(leftChild.north(), AEBlocks.CREATIVE_ENERGY_CELL.block());
            bindSubnetTerminal(helper, player, childPos, Direction.EAST, reference);
            bindSubnetTerminal(helper, player, leftChild, Direction.WEST, sibling);
        } else if (topology == Topology.SINGLE) {
            bindSubnetTerminal(helper, player, childPos, Direction.EAST, reference);
        } else {
            helper.setBlock(nestedInterface, AEBlocks.INTERFACE.block());
            bus(helper, player, childPos, Direction.EAST);
            helper.setBlock(grandchild.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
            bindSubnetTerminal(helper, player, grandchild, Direction.SOUTH, reference);
        }
        var other = second;
        var childBus = filtered;
        var chunks = Stream.of(mainPos, drivePos, firstInterface, childPos.east(), leftChild.west(), grandchild.south())
                .map(helper::absolutePos).map(pos -> new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4)).distinct()
                .filter(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true)).toList();
        helper.runAfterDelay(70, () -> {
            try {
                var grid = first.getGridNode().getGrid();
                var subnet = interfaceStorage(helper, firstInterface);
                helper.assertTrue(first.getGridNode().isActive() && subnet instanceof NetworkStorage
                        && subnet != grid.getStorageService().getInventory(), "an empty ME Interface exposes a distinct powered subnet");
                var inventory = grid.getStorageService().getInventory();
                if (other != null) {
                    helper.assertTrue(other.getGridNode().isActive() && other.getGridNode().getGrid() == grid,
                            "the second storage bus is on the main grid");
                }
                if (topology == Topology.REJECTED) {
                    var iron = AEItemKey.of(Items.IRON_INGOT);
                    partition(childBus, iron);
                    helper.assertTrue(childBus.getGridNode().isActive() && childBus.getGridNode().getGrid() != grid
                                    && childBus.getGridNode().getGrid().getStorageService().getInventory() == subnet
                                    && subnet.getAvailableStacks().get(key) == 5 && channel.itemAmount(key.toResource()) == NEAR_MAX,
                            "the subnet contains five native ingots and the gold-filled channel is filtered out");
                    long listed = inventory.getAvailableStacks().get(key);
                    long extracted = inventory.extract(key, 64, SIMULATE, SOURCE);
                    long inserted = inventory.insert(key, 50_000, SIMULATE, SOURCE);
                    String evidence = "Modern AE2 rejected bus listed=" + listed + " extracted=" + extracted + " inserted=" + inserted;
                    Const.LOGGER.info(evidence);
                    helper.assertTrue(listed == 10 && extracted == 10 && inserted == 16_246
                            && channel.itemAmount(key.toResource()) == NEAR_MAX && subnet.getAvailableStacks().get(key) == 5, evidence);
                    channel.transferItemDirect(iron.toResource(), 13, false, false);
                    var mixed = inventory.getAvailableStacks();
                    helper.assertTrue(mixed.get(iron) == 13 && mixed.get(key) == listed
                            && inventory.extract(key, 64, SIMULATE, SOURCE) == extracted
                            && inventory.insert(key, 50_000, SIMULATE, SOURCE) == inserted,
                            "one visible channel key cannot change another key's native multiplicity");
                    Const.LOGGER.info("Modern AE2 mixed child iron={} nativeGold={}", mixed.get(iron), mixed.get(key));
                    helper.succeed();
                    return;
                }
                helper.assertTrue(subnet.getAvailableStacks().get(key) == NEAR_MAX, "the physical subnet contains MAX-3 via the interface");
                if (topology == Topology.DISTINCT_CHANNELS) {
                    var secondSubnet = interfaceStorage(helper, leftInterface);
                    helper.assertTrue(subnet != secondSubnet && secondSubnet.getAvailableStacks().get(key) == NEAR_MAX,
                            "the second interface exposes an independent large subnet");
                }
                if (topology == Topology.NESTED) {
                    var leaf = interfaceStorage(helper, nestedInterface);
                    helper.assertTrue(leaf instanceof NetworkStorage && leaf != subnet && leaf != inventory
                            && leaf.getAvailableStacks().get(key) == NEAR_MAX, "the nested interface exposes the third grid");
                }
                if (topology == Topology.SINGLE || topology == Topology.DISTINCT_CHANNELS || topology == Topology.NESTED) {
                    drive.setPriority(30);
                    long cellFirst = inventory.getAvailableStacks().get(key);
                    drive.setPriority(0);
                    long subnetFirst = inventory.getAvailableStacks().get(key);
                    String evidence = "Modern AE2 bounds " + topology + " cellFirst=" + cellFirst + " subnetFirst=" + subnetFirst;
                    Const.LOGGER.info(evidence);
                    helper.assertTrue(cellFirst == Long.MAX_VALUE && subnetFirst == Long.MAX_VALUE, evidence);
                } else {
                    drive.getInternalInventory().setItemDirect(0, ItemStack.EMPTY);
                    if (topology == Topology.PARTITIONS) {
                        checkPartitions(helper, channel, inventory, first, other, key);
                    } else {
                        other.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ_WRITE);
                        other.tickingRequest(other.getGridNode(), 1);
                        var secondSubnet = topology == Topology.SAME_SUBNET ? subnet : interfaceStorage(helper, leftInterface);
                        helper.assertTrue(topology == Topology.SAME_SUBNET || secondSubnet instanceof NetworkStorage
                                        && secondSubnet != subnet && secondSubnet != inventory,
                                "independent interfaces expose different powered grids");
                        checkSharedChannel(helper, channel, inventory, subnet, secondSubnet, other, key, topology);
                    }
                }
            } finally {
                for (var ref : Set.copyOf(List.of(reference, sibling))) {
                    var backing = manager.getChannel(ref);
                    for (var item : List.of(Items.GOLD_INGOT, Items.IRON_INGOT, Items.DIAMOND)) {
                        backing.transferItemDirect(AEItemKey.of(item).toResource(), Long.MAX_VALUE, false, true);
                    }
                    manager.remove(player, ref);
                }
                chunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
            }
            helper.succeed();
        });
    }

    private static void checkSharedChannel(GameTestHelper helper, ServerChannel channel, MEStorage main,
            MEStorage first, MEStorage second, StorageBusPart lower, AEItemKey gold, Topology topology) {
        var resource = gold.toResource();
        var data = helper.getLevel().getServer().overworld().getDataStorage().computeIfAbsent(TesseractSavedData.TYPE);
        channel.transferItemDirect(resource, NEAR_MAX - 20, false, true);
        helper.assertTrue(first.getAvailableStacks().get(gold) == 20 && second.getAvailableStacks().get(gold) == 20,
                "both subnets follow the same stock change");
        long displayed = main.getAvailableStacks().get(gold);
        var fluid = new FluidStack(Fluids.WATER, 1);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal("Subnet water"));
        var tagged = Objects.requireNonNull(AEFluidKey.of(fluid));
        long amount = 3_500_000_000L;
        helper.assertTrue(main.insert(tagged, amount, MODULATE, SOURCE) == amount
                        && main.getAvailableStacks().get(tagged) == amount && main.getAvailableStacks().get(AEFluidKey.of(Fluids.WATER)) == 0
                        && main.extract(tagged, Long.MAX_VALUE, SIMULATE, SOURCE) == amount
                        && channel.fluidAmount(tagged.toResource()) == amount && main.extract(tagged, amount, MODULATE, SOURCE) == amount,
                "overlapping subnet routes retain fluid components and long amounts");
        channel.transferItemDirect(resource, NEAR_MAX - 20, false, false);
        data.setDirty(false);
        long quote = main.insert(gold, 64, SIMULATE, SOURCE);
        long extract = main.extract(gold, Long.MAX_VALUE, SIMULATE, SOURCE);
        helper.assertTrue(!data.isDirty() && channel.itemAmount(resource) == NEAR_MAX, "simulations remain read-only");
        long taken = main.extract(gold, Long.MAX_VALUE, MODULATE, SOURCE);
        helper.assertTrue(channel.isEmpty() && main.insert(gold, taken, MODULATE, SOURCE) == NEAR_MAX,
                "shared extraction and restoration conserve all ingots");
        long accepted = main.insert(gold, 64, MODULATE, SOURCE);
        helper.assertTrue(channel.itemAmount(resource) == Long.MAX_VALUE && channel.transferItemDirect(resource, 3, false, true) == 3,
                "ordinary insertion fills exactly three units");
        lower.getUpgrades().setItemDirect(0, AEItems.VOID_CARD.stack());
        lower.tickingRequest(lower.getGridNode(), 1);
        data.setDirty(false);
        long voidQuote = main.insert(gold, 64, SIMULATE, SOURCE);
        helper.assertTrue(!data.isDirty() && channel.itemAmount(resource) == NEAR_MAX, "void simulation remains read-only");
        partition(lower, AEItemKey.of(Items.IRON_INGOT));
        helper.assertTrue(main.insert(gold, 64, SIMULATE, SOURCE) == 3, "a partitioned void card must reject gold");
        partition(lower, gold);
        lower.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ);
        lower.tickingRequest(lower.getGridNode(), 1);
        helper.assertTrue(main.insert(gold, 64, SIMULATE, SOURCE) == 3 && !data.isDirty(),
                "a read-only child with a void card cannot accept overflow");
        partition(lower, gold);
        long voidAccepted = main.insert(gold, 64, MODULATE, SOURCE);
        long stored = channel.itemAmount(resource) - NEAR_MAX;
        String evidence = "Modern AE2 " + topology + " physical=20 main=" + displayed + " ordinary=" + quote + "/" + accepted
                + " extraction=" + extract + "/" + taken + " void=" + voidQuote + "/" + voidAccepted
                + " stored=" + stored + " voided=" + (voidAccepted - stored);
        Const.LOGGER.info(evidence);
        helper.assertTrue(displayed == 20 && quote == 3 && accepted == 3 && extract == NEAR_MAX && taken == NEAR_MAX
                && voidQuote == 64 && voidAccepted == 64 && channel.itemAmount(resource) == Long.MAX_VALUE, evidence);
    }

    private static void partition(StorageBusPart bus, AEItemKey key) {
        bus.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ_WRITE);
        bus.getConfigManager().putSetting(Settings.STORAGE_FILTER, StorageFilter.EXTRACTABLE_ONLY);
        bus.getConfigManager().putSetting(Settings.FILTER_ON_EXTRACT, YesNo.YES);
        bus.getConfig().setStack(0, new GenericStack(key, 1));
        bus.tickingRequest(bus.getGridNode(), 1);
    }

    private static void checkPartitions(GameTestHelper helper, ServerChannel channel, MEStorage main,
            StorageBusPart first, StorageBusPart second, AEItemKey gold) {
        var iron = AEItemKey.of(Items.IRON_INGOT);
        channel.transferItemDirect(gold.toResource(), NEAR_MAX - 20, false, true);
        channel.transferItemDirect(iron.toResource(), 13, false, false);
        channel.transferItemDirect(AEItemKey.of(Items.DIAMOND).toResource(), 7, false, false);
        partition(first, gold);
        partition(second, iron);
        var visible = main.getAvailableStacks();
        long quote = main.extract(iron, 64, SIMULATE, SOURCE);
        String evidence = "Modern AE2 partitions gold=" + visible.get(gold) + " iron=" + visible.get(iron)
                + " hidden=" + visible.get(AEItemKey.of(Items.DIAMOND)) + " ironQuote=" + quote;
        Const.LOGGER.info(evidence);
        helper.assertTrue(visible.get(gold) == 20 && visible.get(iron) == 13
                && visible.get(AEItemKey.of(Items.DIAMOND)) == 0 && quote == 13, evidence);
        second.setPriority(30);
        var reverse = main.getAvailableStacks();
        var diamond = AEItemKey.of(Items.DIAMOND);
        helper.assertTrue(reverse.get(gold) == 20 && reverse.get(iron) == 13 && reverse.get(diamond) == 0
                && main.extract(diamond, 64, SIMULATE, SOURCE) == 0
                && main.insert(diamond, 64, SIMULATE, SOURCE) == 0
                && main.extract(iron, 64, MODULATE, SOURCE) == 13
                && main.getAvailableStacks().get(iron) == 0 && channel.itemAmount(diamond.toResource()) == 7,
                "swapping bus priorities preserves all partitions and does not expose the hidden key");
    }

    private static void chestRoutes(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.infinity_chest.get());
        var absolute = helper.absolutePos(pos);
        var tile = (InfinityChestTile) level.getBlockEntity(absolute);
        var tag = new CompoundTag();
        tag.put("owner", UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, UUID.randomUUID()).getOrThrow());
        tag.put("channelID", UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, UUID.randomUUID()).getOrThrow());
        tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        var chest = Objects.requireNonNull(level.getCapability(AECapabilities.ME_STORAGE, absolute, Direction.UP));
        var stack = new ItemStack(Items.GOLD_INGOT);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Subnet ingot"));
        var named = Objects.requireNonNull(AEItemKey.of(stack));
        helper.assertTrue(chest.insert(named, 3, MODULATE, SOURCE) == 3, "seed the named chest variant");
        checkNestedChest(helper, chest, named);
        checkCycle(helper, chest);
        helper.succeed();
    }

    private static void checkNestedChest(GameTestHelper helper, MEStorage chest, AEItemKey named) {
        var main = new NetworkStorage();
        var left = new NetworkStorage();
        var right = new NetworkStorage();
        var nested = new NetworkStorage();
        main.mount(20, left);
        main.mount(10, right);
        right.mount(0, nested);
        left.mount(0, chest);
        nested.mount(0, chest);
        var one = StorageCells.getCellInventory(AEItems.ITEM_CELL_1K.stack(), null);
        var two = StorageCells.getCellInventory(AEItems.ITEM_CELL_1K.stack(), null);
        helper.assertTrue(one != null && two != null && one.insert(named, 5, MODULATE, SOURCE) == 5
                && two.insert(named, 7, MODULATE, SOURCE) == 7, "two independent native cells contain five and seven");
        checkNativeCell(helper, one, named);
        helper.assertTrue(main.getAvailableStacks().get(named) == 3
                && main.extract(named, 6, SIMULATE, SOURCE) == 3
                && main.insert(named, Long.MAX_VALUE, SIMULATE, SOURCE) == Long.MAX_VALUE - 3
                && chest.getAvailableStacks().get(named) == 3, "nested chest routes share the same named stack and capacity");
        left.mount(5, one);
        nested.mount(5, two);
        main.mount(0, nested);
        helper.assertTrue(main.getAvailableStacks().get(named) == 15
                && main.extract(named, 64, SIMULATE, SOURCE) == 15
                && main.extract(named, 64, MODULATE, SOURCE) == 15
                && main.getAvailableStacks().get(named) == 0
                && chest.insert(named, 3, MODULATE, SOURCE) == 3, "native cells and shared chest all contribute once");
        Const.LOGGER.info("Modern AE2 nested chest named=3 cells=5+7 quoted=15 taken=15 remaining=0 restored=3");
    }

    private static void checkNativeCell(GameTestHelper helper, MEStorage cell, AEItemKey key) {
        var child = new NetworkStorage();
        child.mount(0, cell);
        // The opaque adapter exercises the same native network without exposing it to our mixin.
        var control = new MEStorage() {
            @Override
            public void getAvailableStacks(KeyCounter out) {
                child.getAvailableStacks(out);
            }

            @Override
            public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
                return child.extract(what, amount, mode, source);
            }

            @Override
            public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
                return child.insert(what, amount, mode, source);
            }

            @Override
            public Component getDescription() {
                return child.getDescription();
            }
        };
        var expected = new NetworkStorage();
        var actual = new NetworkStorage();
        for (int priority : new int[]{20, 10}) {
            expected.mount(priority, control);
            actual.mount(priority, child);
        }
        String evidence = "Modern AE2 native cell listed=" + actual.getAvailableStacks().get(key) + "/" + expected.getAvailableStacks().get(key)
                + " extracted=" + actual.extract(key, 64, SIMULATE, SOURCE) + "/" + expected.extract(key, 64, SIMULATE, SOURCE)
                + " inserted=" + actual.insert(key, 50000, SIMULATE, SOURCE) + "/" + expected.insert(key, 50000, SIMULATE, SOURCE);
        Const.LOGGER.info(evidence);
        helper.assertTrue(actual.getAvailableStacks().get(key) == expected.getAvailableStacks().get(key)
                && actual.extract(key, 64, SIMULATE, SOURCE) == expected.extract(key, 64, SIMULATE, SOURCE)
                && actual.insert(key, 50000, SIMULATE, SOURCE) == expected.insert(key, 50000, SIMULATE, SOURCE), evidence);
    }

    private static void checkCycle(GameTestHelper helper, MEStorage chest) {
        var gold = AEItemKey.of(Items.GOLD_INGOT);
        var main = new NetworkStorage();
        var child = new NetworkStorage();
        var leaf = new NetworkStorage();
        main.mount(20, child);
        main.mount(10, leaf);
        child.mount(20, leaf);
        leaf.mount(20, child);
        leaf.mount(10, main);
        leaf.mount(0, chest);
        helper.assertTrue(chest.insert(gold, 20, MODULATE, SOURCE) == 20, "seed the cyclic network");
        for (int i = 0; i < 4; i++) {
            helper.assertTrue(main.getAvailableStacks().get(gold) == 20 && child.getAvailableStacks().get(gold) == 20
                    && leaf.getAvailableStacks().get(gold) == 20 && main.extract(gold, 64, SIMULATE, SOURCE) == 20
                    && main.insert(gold, Long.MAX_VALUE, SIMULATE, SOURCE) == Long.MAX_VALUE - 20,
                    "active recursion stops, completed sibling paths and subsequent root calls stay usable");
        }
        helper.assertTrue(main.extract(gold, 64, MODULATE, SOURCE) == 20
                && main.getAvailableStacks().get(gold) == 0, "cyclic extraction conserves the backing chest");
        Const.LOGGER.info("Modern AE2 cycle grids=3 repeated=4 listed=20 quoted=20 taken=20 remaining=0");
    }

    private static MEStorage interfaceStorage(GameTestHelper helper, BlockPos relative) {
        var tile = (InterfaceBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        return tile.getInterfaceLogic().getInventory();
    }

    private static StorageBusPart bindSubnetTerminal(GameTestHelper helper, ServerPlayer player, BlockPos position,
            Direction side, ChannelInfo reference) {
        var pos = position.relative(side);
        helper.setBlock(pos, ModBlocks.tesseract.get());
        var terminal = (TesseractTile) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        terminal.setChannel(reference);
        return bus(helper, player, position, side);
    }

    private static void cable(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
        PartHelper.setPart(helper.getLevel(), helper.absolutePos(relative), null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
    }

    private static StorageBusPart bus(GameTestHelper helper, ServerPlayer player, BlockPos relative, Direction face) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(relative);
        if (!(level.getBlockEntity(pos) instanceof IPartHost)) cable(helper, player, relative);
        return PartHelper.setPart(level, pos, face, player, AEParts.STORAGE_BUS.asItem());
    }
}
