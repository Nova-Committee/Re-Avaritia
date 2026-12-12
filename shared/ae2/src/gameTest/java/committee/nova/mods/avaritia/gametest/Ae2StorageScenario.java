package committee.nova.mods.avaritia.gametest;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.Settings;
import appeng.api.config.StorageFilter;
import appeng.api.config.YesNo;
import appeng.api.networking.security.IActionSource;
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
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ServerChannel;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;

final class Ae2StorageScenario {
    private static final long LARGE = 3_500_000_000L;
    private static final IActionSource SOURCE = IActionSource.empty();

    private Ae2StorageScenario() {}

    static void run(GameTestHelper helper, ServerPlayer player, Function<BlockPos, MEStorage> capabilities,
                    AEItemKey named, AEFluidKey taggedFluid, BiConsumer<MEStorage, MEStorage> extraCase) {
        var level = helper.getLevel();
        var owner = player.getUUID();
        var manager = ServerChannelManager.getInstance();
        manager.tryAddChannel(player, "large", false);
        manager.tryAddChannel(player, "switch", false);
        var large = manager.getChannel(owner, 0);
        var replacement = manager.getChannel(owner, 1);

        var terminalPos = new BlockPos(1, 1, 1);
        var otherPos = new BlockPos(3, 1, 1);
        var chestPos = new BlockPos(2, 1, 3);
        helper.setBlock(terminalPos, ModBlocks.tesseract.get());
        helper.setBlock(otherPos, ModBlocks.tesseract.get());
        helper.setBlock(chestPos, ModBlocks.infinity_chest.get());
        var terminal = (TesseractTile) level.getBlockEntity(helper.absolutePos(terminalPos));
        var other = (TesseractTile) level.getBlockEntity(helper.absolutePos(otherPos));
        var chest = (InfinityChestTile) level.getBlockEntity(helper.absolutePos(chestPos));
        terminal.setOwner(owner);
        terminal.setChannel(owner, 0);
        other.setOwner(owner);
        other.setChannel(owner, 0);
        chest.setOwner(owner);
        chest.setChannelId(UUID.randomUUID());

        var bronze = AEItemKey.of(Items.GOLD_INGOT);
        var water = AEFluidKey.of(Fluids.WATER);
        var itemStorage = capabilities.apply(helper.absolutePos(terminalPos));
        var chestStorage = capabilities.apply(helper.absolutePos(chestPos));
        helper.assertTrue(itemStorage instanceof committee.nova.mods.avaritia.init.compat.ae2.AvaritiaMEStorage
                && chestStorage instanceof committee.nova.mods.avaritia.init.compat.ae2.AvaritiaMEStorage,
                "the loader exposes both native capabilities");
        helper.assertTrue(itemStorage.insert(bronze, LARGE, Actionable.SIMULATE, SOURCE) == LARGE
                && itemStorage.getAvailableStacks().isEmpty() && large.isEmpty(), "simulation leaves the new channel empty");
        helper.assertTrue(itemStorage.insert(bronze, LARGE, Actionable.MODULATE, SOURCE) == LARGE
                && itemStorage.insert(water, LARGE, Actionable.MODULATE, SOURCE) == LARGE, "both types accept long amounts");
        helper.assertTrue(itemStorage.insert(named, 1, Actionable.MODULATE, SOURCE) == 0
                && itemStorage.extract(named, 1, Actionable.MODULATE, SOURCE) == 0
                && itemStorage.insert(taggedFluid, 1, Actionable.MODULATE, SOURCE) == 0
                && itemStorage.extract(taggedFluid, 1, Actionable.MODULATE, SOURCE) == 0,
                "non-plain keys cannot write or extract through a registered ID");
        helper.assertTrue(chestStorage.insert(named, Long.MAX_VALUE - 11, Actionable.MODULATE, SOURCE) == Long.MAX_VALUE - 11
                && chestStorage.insert(named, 86, Actionable.SIMULATE, SOURCE) == 11
                && chestStorage.getAvailableStacks().get(named) == Long.MAX_VALUE - 11
                && chestStorage.insert(named, 86, Actionable.MODULATE, SOURCE) == 11
                && chestStorage.insert(named, 1, Actionable.MODULATE, SOURCE) == 0
                && chestStorage.extract(named, Long.MAX_VALUE - 3, Actionable.MODULATE, SOURCE) == Long.MAX_VALUE - 3
                && chestStorage.getAvailableStacks().get(named) == 3, "the named/enhanced key and near-max amount survive exact transfers");
        extraCase.accept(chestStorage, itemStorage);
        checkNestedChest(helper, chestStorage, named);

        // The two physical buses face different terminals. Both terminals initially use one saved channel.
        var left = bus(helper, player, new BlockPos(1, 1, 2), Direction.NORTH);
        var right = bus(helper, player, new BlockPos(3, 1, 2), Direction.NORTH);
        left.setPriority(20);
        right.setPriority(10);
        var center = helper.absolutePos(new BlockPos(2, 1, 2));
        PartHelper.setPart(level, center, null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        PartHelper.setPart(level, center, Direction.UP, player, (appeng.api.parts.IPartItem<?>) AEParts.TERMINAL.asItem());
        helper.setBlock(new BlockPos(2, 1, 1), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var chunks = java.util.stream.Stream.of(terminalPos, otherPos, chestPos, new BlockPos(1, 1, 2), new BlockPos(3, 1, 2))
                .map(helper::absolutePos).map(net.minecraft.world.level.ChunkPos::new).distinct()
                .filter(chunk -> level.setChunkForced(chunk.x, chunk.z, true)).toList();

        helper.runAfterDelay(70, () -> {
            helper.assertTrue(left.getGridNode().isActive() && right.getGridNode().isActive(), "both buses are online");
            var grid = left.getGridNode().getGrid();
            helper.assertTrue(grid == right.getGridNode().getGrid(), "both buses are on the same powered grid");
            var inventory = grid.getStorageService().getInventory();
            other.setChannel(owner, 1);
            right.tickingRequest(right.getGridNode(), 1);
            long[] merged = mergeIndependentStorage(inventory, left, bronze, large, replacement);
            other.setChannel(owner, 0);
            right.tickingRequest(right.getGridNode(), 1);
            checkOverflowQuotes(helper, inventory, right, bronze, large, merged);
            var amounts = inventory.getAvailableStacks();
            helper.assertTrue(amounts.get(bronze) == LARGE && amounts.get(water) == LARGE,
                    "two buses must expose one backing channel, got items=" + amounts.get(bronze)
                            + ", fluid=" + amounts.get(water) + ", left=" + left.getInternalHandler().getAvailableStacks().get(bronze)
                            + ", right=" + right.getInternalHandler().getAvailableStacks().get(bronze)
                            + ", target ticking=" + appeng.util.Platform.areBlockEntitiesTicking(level, terminal.getBlockPos())
                            + ", actual target=" + left.getBlockEntity().getBlockPos().relative(left.getSide())
                            + ", expected target=" + terminal.getBlockPos());
            markSaved(large);
            helper.assertTrue(inventory.extract(bronze, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE) == LARGE
                    && large.getRealItemAmount("minecraft:gold_ingot") == LARGE && !dirty(large),
                    "an extraction quote across two buses never exceeds the backing stock or marks it dirty");
            long capacity = Long.MAX_VALUE - LARGE;
            helper.assertTrue(inventory.insert(water, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE) == capacity
                    && large.getRealFluidAmount("minecraft:water") == LARGE && !dirty(large),
                    "an insertion quote across two buses never exceeds the backing capacity or marks it dirty");
            helper.assertTrue(inventory.extract(bronze, 39, Actionable.MODULATE, SOURCE) == 39
                    && large.getRealItemAmount("minecraft:gold_ingot") == LARGE - 39, "the bus writes the correct channel");
            terminal.setChannel(owner, 1);
            other.setChannel(null, -1);
            helper.assertTrue(inventory.insert(bronze, 7, Actionable.MODULATE, SOURCE) == 7
                    && replacement.getRealItemAmount("minecraft:gold_ingot") == 7
                    && large.getRealItemAmount("minecraft:gold_ingot") == LARGE - 39, "hot switching the same buses routes to the new channel");
            replacement.extractItem("minecraft:gold_ingot", 7, false);
            other.setChannel(owner, 1);
            other.removeChannel(player);
            helper.runAfterDelay(8, () -> {
                manager.tryAddChannel(player, "reused", false);
                var reused = manager.getChannel(owner, 1);
                helper.assertTrue(reused != replacement && terminal.getChannelInfo() == null
                        && inventory.insert(bronze, 17, Actionable.MODULATE, SOURCE) == 0 && reused.isEmpty(),
                        "a mounted bus cannot write into a reused channel number");
                terminal.setChannel(owner, 1);
                helper.assertTrue(inventory.insert(bronze, 17, Actionable.MODULATE, SOURCE) == 17
                        && reused.getRealItemAmount("minecraft:gold_ingot") == 17, "an explicit rebind reopens the path");
                reused.extractItem("minecraft:gold_ingot", 17, false);
                large.extractItem("minecraft:gold_ingot", LARGE, false);
                large.extractFluid("minecraft:water", LARGE, false);
                manager.tryRemoveChannel(owner, 0);
                manager.tryRemoveChannel(owner, 1);
                chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                helper.succeed();
            });
        });
    }

    enum Topology {
        SAME_SUBNET, DISTINCT_CHANNELS, NESTED, SHARED_CHANNEL, PARTITIONS, REJECTED
    }

    static void runSubnets(GameTestHelper helper, ServerPlayer player, Topology topology) {
        var level = helper.getLevel();
        var owner = player.getUUID();
        var manager = ServerChannelManager.getInstance();
        var key = AEItemKey.of(Items.GOLD_INGOT);
        String id = key.getId().toString();
        long nearMax = Long.MAX_VALUE - 3;
        manager.tryAddChannel(player, "subnet", false);
        var channel = manager.getChannel(owner, 0);
        channel.insertItem(id, nearMax, false);

        var mainPos = new BlockPos(2, 1, 2);
        var firstInterface = new BlockPos(3, 1, 2);
        var childPos = firstInterface.above();
        var drivePos = topology == Topology.REJECTED ? childPos.above() : new BlockPos(2, 1, 1);
        var leftInterface = new BlockPos(1, 1, 2);
        var leftChild = leftInterface.above();
        var nestedInterface = childPos.east();
        var grandchild = nestedInterface.above();
        helper.setBlock(drivePos, AEBlocks.DRIVE.block());
        var drive = (DriveBlockEntity) level.getBlockEntity(helper.absolutePos(drivePos));
        var cellStack = AEItems.ITEM_CELL_1K.stack();
        var cell = StorageCells.getCellInventory(cellStack, null);
        helper.assertTrue(cell != null && cell.insert(key, 5, Actionable.MODULATE, SOURCE) == 5,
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
        if (topology == Topology.SAME_SUBNET || topology == Topology.PARTITIONS || topology == Topology.REJECTED) {
            second = bus(helper, player, firstInterface.south(), Direction.NORTH);
            second.setPriority(10);
            var childBus = bindSubnetTerminal(helper, player, childPos, Direction.EAST, 0);
            if (topology == Topology.REJECTED) {
                partition(childBus, AEItemKey.of(Items.IRON_INGOT));
            } else {
                second.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.WRITE);
            }
        } else if (topology == Topology.DISTINCT_CHANNELS || topology == Topology.SHARED_CHANNEL) {
            helper.setBlock(leftInterface, AEBlocks.INTERFACE.block());
            second = bus(helper, player, mainPos, Direction.WEST);
            second.setPriority(10);
            helper.setBlock(leftChild.north(), AEBlocks.CREATIVE_ENERGY_CELL.block());
            if (topology == Topology.DISTINCT_CHANNELS) {
                manager.tryAddChannel(player, "second subnet", false);
                manager.getChannel(owner, 1).insertItem(id, nearMax, false);
            }
            bindSubnetTerminal(helper, player, childPos, Direction.EAST, 0);
            bindSubnetTerminal(helper, player, leftChild, Direction.WEST, topology == Topology.DISTINCT_CHANNELS ? 1 : 0);
        } else {
            helper.setBlock(nestedInterface, AEBlocks.INTERFACE.block());
            bus(helper, player, childPos, Direction.EAST);
            helper.setBlock(grandchild.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
            bindSubnetTerminal(helper, player, grandchild, Direction.SOUTH, 0);
        }
        var other = second;
        var chunks = java.util.stream.Stream.of(mainPos, drivePos, firstInterface, childPos.east(), leftChild.west(), grandchild.south())
                .map(helper::absolutePos).map(net.minecraft.world.level.ChunkPos::new).distinct()
                .filter(chunk -> level.setChunkForced(chunk.x, chunk.z, true)).toList();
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
                    checkRejectedBus(helper, channel, inventory, subnet, cell, key);
                    helper.succeed();
                    return;
                }
                helper.assertTrue(subnet.getAvailableStacks().get(key) == nearMax, "the physical subnet contains MAX-3 via the interface");
                if (topology == Topology.DISTINCT_CHANNELS) {
                    var secondSubnet = interfaceStorage(helper, leftInterface);
                    helper.assertTrue(subnet != secondSubnet && secondSubnet.getAvailableStacks().get(key) == nearMax,
                            "the second interface exposes an independent large subnet");
                }
                if (topology == Topology.NESTED) {
                    var leaf = interfaceStorage(helper, nestedInterface);
                    helper.assertTrue(leaf instanceof NetworkStorage && leaf != subnet && leaf != inventory
                            && leaf.getAvailableStacks().get(key) == nearMax, "the nested interface exposes the third grid");
                }
                if (topology == Topology.SHARED_CHANNEL || topology == Topology.PARTITIONS) {
                    drive.getInternalInventory().setItemDirect(0, net.minecraft.world.item.ItemStack.EMPTY);
                    if (topology == Topology.SHARED_CHANNEL) {
                        var sibling = interfaceStorage(helper, leftInterface);
                        helper.assertTrue(subnet != sibling && sibling != inventory && sibling.getAvailableStacks().get(key) == nearMax,
                                "two independent powered grids expose the same physical channel");
                        checkSharedChannel(helper, channel, inventory, subnet, sibling, other, key);
                    } else {
                        checkPartitions(helper, channel, inventory, first, other, key);
                    }
                    helper.succeed();
                    return;
                }
                drive.setPriority(30);
                long cellFirst = inventory.getAvailableStacks().get(key);
                drive.setPriority(0);
                long subnetFirst = inventory.getAvailableStacks().get(key);
                long duplicated = 0;
                long quote = 0;
                long plainAccepted = 0;
                long extract = 0;
                long extracted = 0;
                long voidQuote = 0;
                long accepted = 0;
                if (topology == Topology.SAME_SUBNET) {
                    other.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ_WRITE);
                    other.tickingRequest(other.getGridNode(), 1);
                    drive.getInternalInventory().setItemDirect(0, net.minecraft.world.item.ItemStack.EMPTY);
                    duplicated = inventory.getAvailableStacks().get(key);
                    markSaved(channel);
                    quote = inventory.insert(key, 64, Actionable.SIMULATE, SOURCE);
                    extract = inventory.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE);
                    helper.assertTrue(!dirty(channel) && channel.getRealItemAmount(id) == nearMax,
                            "ordinary subnet quotes leave stock and dirty state unchanged");
                    extracted = inventory.extract(key, Long.MAX_VALUE, Actionable.MODULATE, SOURCE);
                    helper.assertTrue(channel.isEmpty() && inventory.insert(key, nearMax, Actionable.MODULATE, SOURCE) == nearMax,
                            "actual subnet extraction and restoration conserve the stock");
                    plainAccepted = inventory.insert(key, 64, Actionable.MODULATE, SOURCE);
                    helper.assertTrue(channel.getRealItemAmount(id) == Long.MAX_VALUE
                            && inventory.extract(key, 3, Actionable.MODULATE, SOURCE) == 3,
                            "ordinary subnet buses share exactly three units of capacity");
                    other.getUpgrades().setItemDirect(0, AEItems.VOID_CARD.stack());
                    other.tickingRequest(other.getGridNode(), 1);
                    markSaved(channel);
                    voidQuote = inventory.insert(key, 64, Actionable.SIMULATE, SOURCE);
                    helper.assertTrue(!dirty(channel) && channel.getRealItemAmount(id) == nearMax, "subnet quotes leave stock and dirty state unchanged");
                    accepted = inventory.insert(key, 64, Actionable.MODULATE, SOURCE);
                    helper.assertTrue(channel.getRealItemAmount(id) == Long.MAX_VALUE, "only three ingots fit into the subnet");
                }
                String evidence = "AE2 subnet bounds topology=" + topology + " cellFirst=" + cellFirst
                        + " subnetFirst=" + subnetFirst + " duplicate=" + duplicated + " ordinary=" + quote + "/" + plainAccepted
                        + " extraction=" + extract + "/" + extracted + " void=" + voidQuote + "/" + accepted;
                System.out.println(evidence);
                helper.assertTrue(cellFirst == Long.MAX_VALUE && subnetFirst == Long.MAX_VALUE
                        && (topology != Topology.SAME_SUBNET || duplicated == nearMax && quote == 3 && plainAccepted == 3
                        && extract == nearMax && extracted == nearMax && voidQuote == 64 && accepted == 64), evidence);
            } finally {
                manager.tryRemoveChannel(owner, 0);
                if (topology == Topology.DISTINCT_CHANNELS) manager.tryRemoveChannel(owner, 1);
                chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
            }
            helper.succeed();
        });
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
        helper.assertTrue(main.getAvailableStacks().get(named) == 3
                && main.extract(named, 6, Actionable.SIMULATE, SOURCE) == 3
                && main.insert(named, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE) == Long.MAX_VALUE - 3
                && chest.getAvailableStacks().get(named) == 3, "nested chest routes share the same named stack and capacity");
        var one = StorageCells.getCellInventory(AEItems.ITEM_CELL_1K.stack(), null);
        var two = StorageCells.getCellInventory(AEItems.ITEM_CELL_1K.stack(), null);
        helper.assertTrue(one != null && two != null && one.insert(named, 5, Actionable.MODULATE, SOURCE) == 5
                && two.insert(named, 7, Actionable.MODULATE, SOURCE) == 7, "two independent native cells contain five and seven");
        checkNativeCell(helper, one, named);
        left.mount(5, one);
        nested.mount(5, two);
        main.mount(0, nested);
        helper.assertTrue(main.getAvailableStacks().get(named) == 15
                && main.extract(named, 64, Actionable.SIMULATE, SOURCE) == 15
                && main.extract(named, 64, Actionable.MODULATE, SOURCE) == 15
                && main.getAvailableStacks().get(named) == 0
                && chest.insert(named, 3, Actionable.MODULATE, SOURCE) == 3, "native cells and shared chest all contribute once");
        System.out.println("AE2 nested chest named=3 cells=5+7 quoted=15 taken=15 remaining=0 restored=3");
    }

    private static void checkNativeCell(GameTestHelper helper, MEStorage cell, AEItemKey key) {
        var child = new NetworkStorage();
        child.mount(0, cell);
        var actual = new NetworkStorage();
        actual.mount(20, child);
        actual.mount(10, child);
        checkCellQuotes(helper, "native cell", actual, cellControl(child), key);
    }

    private static MEStorage cellControl(MEStorage child) {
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
            public net.minecraft.network.chat.Component getDescription() {
                return child.getDescription();
            }
        };
        var expected = new NetworkStorage();
        expected.mount(20, control);
        expected.mount(10, control);
        return expected;
    }

    private static void checkCellQuotes(GameTestHelper helper, String label, MEStorage actual, MEStorage expected, AEItemKey key) {
        long listed = actual.getAvailableStacks().get(key);
        long nativeListed = expected.getAvailableStacks().get(key);
        long extracted = actual.extract(key, 64, Actionable.SIMULATE, SOURCE);
        long nativeExtracted = expected.extract(key, 64, Actionable.SIMULATE, SOURCE);
        long inserted = actual.insert(key, 50_000, Actionable.SIMULATE, SOURCE);
        long nativeInserted = expected.insert(key, 50_000, Actionable.SIMULATE, SOURCE);
        String evidence = "AE2 " + label + " listed=" + listed + "/" + nativeListed + " extracted=" + extracted
                + "/" + nativeExtracted + " inserted=" + inserted + "/" + nativeInserted;
        System.out.println(evidence);
        helper.assertTrue(listed == nativeListed && extracted == nativeExtracted && nativeExtracted == 10
                && inserted == nativeInserted && nativeInserted == 16_246, evidence);
    }

    private static void checkRejectedBus(GameTestHelper helper, ServerChannel channel, MEStorage main,
                                         MEStorage subnet, MEStorage cell, AEItemKey gold) {
        var pure = new NetworkStorage();
        pure.mount(0, cell);
        var control = cellControl(pure);
        helper.assertTrue(subnet.getAvailableStacks().get(gold) == 5
                && subnet.extract(gold, 64, Actionable.SIMULATE, SOURCE) == 5
                && subnet.insert(gold, 50_000, Actionable.SIMULATE, SOURCE) == 8_123,
                "only the drive contributes gold through the powered interface");
        checkCellQuotes(helper, "rejected bus", main, control, gold);
        var iron = AEItemKey.of(Items.IRON_INGOT);
        channel.insertItem(iron.getId().toString(), 13, false);
        markSaved(channel);
        checkCellQuotes(helper, "mixed child", main, control, gold);
        helper.assertTrue(main.getAvailableStacks().get(iron) == 13
                && main.extract(iron, 64, Actionable.SIMULATE, SOURCE) == 13
                && channel.getRealItemAmount(gold.getId().toString()) == Long.MAX_VALUE - 3
                && cell.getAvailableStacks().get(gold) == 5 && !dirty(channel),
                "the same bus exposes the iron once and leaves both gold stores unchanged");
    }

    static void runCycle(GameTestHelper helper, ServerPlayer player, Function<BlockPos, MEStorage> capabilities) {
        var pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.infinity_chest.get());
        var absolute = helper.absolutePos(pos);
        var tile = (InfinityChestTile) helper.getLevel().getBlockEntity(absolute);
        tile.setOwner(player.getUUID());
        tile.setChannelId(UUID.randomUUID());
        var chest = capabilities.apply(absolute);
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
        helper.assertTrue(chest.insert(gold, 20, Actionable.MODULATE, SOURCE) == 20, "seed the cyclic network");
        for (int i = 0; i < 4; i++) {
            helper.assertTrue(main.getAvailableStacks().get(gold) == 20 && child.getAvailableStacks().get(gold) == 20
                    && leaf.getAvailableStacks().get(gold) == 20 && main.extract(gold, 64, Actionable.SIMULATE, SOURCE) == 20
                    && main.insert(gold, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE) == Long.MAX_VALUE - 20,
                    "active recursion stops, completed sibling paths and subsequent root calls stay usable");
        }
        helper.assertTrue(main.extract(gold, 64, Actionable.MODULATE, SOURCE) == 20
                && main.getAvailableStacks().get(gold) == 0, "cyclic extraction conserves the backing chest");
        System.out.println("AE2 cycle grids=3 repeated=4 listed=20 quoted=20 taken=20 remaining=0");
        helper.succeed();
    }

    private static void checkSharedChannel(GameTestHelper helper, ServerChannel channel, MEStorage main,
            MEStorage first, MEStorage second, StorageBusPart lower, AEItemKey gold) {
        long nearMax = Long.MAX_VALUE - 3;
        String id = gold.getId().toString();
        channel.extractItem(id, nearMax - 20, false);
        helper.assertTrue(first.getAvailableStacks().get(gold) == 20 && second.getAvailableStacks().get(gold) == 20,
                "both subnets follow the same stock change");
        long displayed = main.getAvailableStacks().get(gold);
        channel.insertItem(id, nearMax - 20, false);
        markSaved(channel);
        long quote = main.insert(gold, 64, Actionable.SIMULATE, SOURCE);
        long extract = main.extract(gold, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE);
        helper.assertTrue(!dirty(channel) && channel.getRealItemAmount(id) == nearMax, "simulations remain read-only");
        long taken = main.extract(gold, Long.MAX_VALUE, Actionable.MODULATE, SOURCE);
        helper.assertTrue(channel.isEmpty() && main.insert(gold, taken, Actionable.MODULATE, SOURCE) == nearMax,
                "shared extraction and restoration conserve all ingots");
        long accepted = main.insert(gold, 64, Actionable.MODULATE, SOURCE);
        helper.assertTrue(channel.getRealItemAmount(id) == Long.MAX_VALUE && channel.extractItem(id, 3, false) == 3,
                "ordinary insertion fills exactly three units");
        lower.getUpgrades().setItemDirect(0, AEItems.VOID_CARD.stack());
        lower.tickingRequest(lower.getGridNode(), 1);
        markSaved(channel);
        long voidQuote = main.insert(gold, 64, Actionable.SIMULATE, SOURCE);
        helper.assertTrue(!dirty(channel) && channel.getRealItemAmount(id) == nearMax, "void simulation remains read-only");
        partition(lower, AEItemKey.of(Items.IRON_INGOT));
        helper.assertTrue(main.insert(gold, 64, Actionable.SIMULATE, SOURCE) == 3, "a partitioned void card must reject gold");
        partition(lower, gold);
        lower.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ);
        lower.tickingRequest(lower.getGridNode(), 1);
        helper.assertTrue(main.insert(gold, 64, Actionable.SIMULATE, SOURCE) == 3 && !dirty(channel),
                "a read-only child with a void card cannot accept overflow");
        partition(lower, gold);
        long voidAccepted = main.insert(gold, 64, Actionable.MODULATE, SOURCE);
        String evidence = "AE2 shared channel physical=20 main=" + displayed + " ordinary=" + quote + "/" + accepted
                + " extraction=" + extract + "/" + taken + " void=" + voidQuote + "/" + voidAccepted
                + " stored=" + (channel.getRealItemAmount(id) - nearMax);
        System.out.println(evidence);
        helper.assertTrue(displayed == 20 && quote == 3 && accepted == 3 && extract == nearMax && taken == nearMax
                && voidQuote == 64 && voidAccepted == 64 && channel.getRealItemAmount(id) == Long.MAX_VALUE, evidence);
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
        channel.extractItem(gold.getId().toString(), Long.MAX_VALUE - 23, false);
        channel.insertItem(iron.getId().toString(), 13, false);
        channel.insertItem("minecraft:diamond", 7, false);
        partition(first, gold);
        partition(second, iron);
        var visible = main.getAvailableStacks();
        long quote = main.extract(iron, 64, Actionable.SIMULATE, SOURCE);
        String evidence = "AE2 partitions gold=" + visible.get(gold) + " iron=" + visible.get(iron)
                + " hidden=" + visible.get(AEItemKey.of(Items.DIAMOND)) + " ironQuote=" + quote;
        System.out.println(evidence);
        helper.assertTrue(visible.get(gold) == 20 && visible.get(iron) == 13
                && visible.get(AEItemKey.of(Items.DIAMOND)) == 0 && quote == 13, evidence);
        second.setPriority(30);
        var reverse = main.getAvailableStacks();
        var diamond = AEItemKey.of(Items.DIAMOND);
        helper.assertTrue(reverse.get(gold) == 20 && reverse.get(iron) == 13 && reverse.get(diamond) == 0
                && main.extract(diamond, 64, Actionable.SIMULATE, SOURCE) == 0
                && main.insert(diamond, 64, Actionable.SIMULATE, SOURCE) == 0
                && main.extract(iron, 64, Actionable.MODULATE, SOURCE) == 13
                && main.getAvailableStacks().get(iron) == 0 && channel.getRealItemAmount("minecraft:diamond") == 7,
                "swapping bus priorities preserves all partitions and does not expose the hidden key");
    }

    private static MEStorage interfaceStorage(GameTestHelper helper, BlockPos relative) {
        var tile = (InterfaceBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        return tile.getInterfaceLogic().getInventory();
    }

    private static StorageBusPart bindSubnetTerminal(GameTestHelper helper, ServerPlayer player, BlockPos position, Direction side, int channel) {
        var terminalPos = position.relative(side);
        helper.setBlock(terminalPos, ModBlocks.tesseract.get());
        var terminal = (TesseractTile) helper.getLevel().getBlockEntity(helper.absolutePos(terminalPos));
        terminal.setOwner(player.getUUID());
        terminal.setChannel(player.getUUID(), channel);
        return bus(helper, player, position, side);
    }

    private static long[] mergeIndependentStorage(MEStorage inventory, StorageBusPart left, AEItemKey key,
            ServerChannel large,
            ServerChannel other) {
        String id = key.getId().toString();
        long added = Long.MAX_VALUE - 3 - LARGE;
        large.insertItem(id, added, false);
        other.insertItem(id, 5, false);
        long twoChannels = inventory.getAvailableStacks().get(key);
        var cell = StorageCells.getCellInventory(AEItems.ITEM_CELL_1K.stack(), null);
        if (cell == null || cell.insert(key, 5, Actionable.MODULATE, SOURCE) != 5) {
            throw new AssertionError("the native 1k item cell must contain five ingots");
        }
        var cellFirst = new NetworkStorage();
        var channelFirst = new NetworkStorage();
        left.mountInventories((mount, priority) -> {
            cellFirst.mount(priority - 1, mount);
            cellFirst.mount(priority + 1, cell);
            channelFirst.mount(priority + 1, mount);
            channelFirst.mount(priority - 1, cell);
        });
        long[] merged = {twoChannels, cellFirst.getAvailableStacks().get(key), channelFirst.getAvailableStacks().get(key)};
        large.extractItem(id, added, false);
        other.extractItem(id, 5, false);
        return merged;
    }

    private static void checkOverflowQuotes(GameTestHelper helper, MEStorage inventory, StorageBusPart right,
            AEItemKey key, ServerChannel channel, long[] merged) {
        String id = key.getId().toString();
        long nearFull = Long.MAX_VALUE - 11;
        channel.insertItem(id, nearFull - LARGE, false);
        markSaved(channel);
        long plainQuote = inventory.insert(key, 64, Actionable.SIMULATE, SOURCE);
        helper.assertTrue(channel.getRealItemAmount(id) == nearFull && !dirty(channel), "ordinary quote must be read-only");
        long plainAccepted = inventory.insert(key, 64, Actionable.MODULATE, SOURCE);
        helper.assertTrue(channel.getRealItemAmount(id) == Long.MAX_VALUE, "ordinary buses fill exactly the remaining capacity");
        channel.extractItem(id, 11, false);

        right.getUpgrades().setItemDirect(0, AEItems.VOID_CARD.stack());
        right.tickingRequest(right.getGridNode(), 1);
        markSaved(channel);
        long voidQuote = inventory.insert(key, 64, Actionable.SIMULATE, SOURCE);
        helper.assertTrue(channel.getRealItemAmount(id) == nearFull && !dirty(channel), "void quote must be read-only");
        long voidAccepted = inventory.insert(key, 64, Actionable.MODULATE, SOURCE);
        long stored = channel.getRealItemAmount(id) - nearFull;
        String evidence = "AE2 bounds: merged=" + java.util.Arrays.toString(merged) + ", ordinary=" + plainQuote + "/" + plainAccepted
                + ", void=" + voidQuote + "/" + voidAccepted + ", stored=" + stored + ", voided=" + (voidAccepted - stored);
        System.out.println(evidence);
        helper.assertTrue(java.util.Arrays.stream(merged).allMatch(value -> value == Long.MAX_VALUE)
                && plainQuote == 11 && plainAccepted == 11 && voidQuote == 64 && voidAccepted == 64 && stored == 11, evidence);
        channel.extractItem(id, 11, false);

        right.getConfig().setStack(0, new GenericStack(AEItemKey.of(Items.DIAMOND), 1));
        right.tickingRequest(right.getGridNode(), 1);
        helper.assertTrue(inventory.insert(key, 64, Actionable.SIMULATE, SOURCE) == 11,
                "the void bus must honor its own partition when a different bus consumed the capacity");
        right.getConfig().setStack(0, new GenericStack(key, 1));
        right.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ);
        right.tickingRequest(right.getGridNode(), 1);
        helper.assertTrue(inventory.insert(key, 64, Actionable.SIMULATE, SOURCE) == 11,
                "the void bus must honor its own read-only mode");
        right.getUpgrades().setItemDirect(0, net.minecraft.world.item.ItemStack.EMPTY);
        right.getConfig().setStack(0, null);
        right.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.READ_WRITE);
        right.tickingRequest(right.getGridNode(), 1);
        channel.extractItem(id, nearFull - LARGE, false);
    }

    private static void markSaved(ServerChannel channel) {
        try {
            var method = channel.getClass().getDeclaredMethod("markSaved");
            method.setAccessible(true);
            method.invoke(channel);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static boolean dirty(ServerChannel channel) {
        try {
            var method = channel.getClass().getDeclaredMethod("isDirtyForSave");
            method.setAccessible(true);
            return (boolean) method.invoke(channel);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static void cable(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
        PartHelper.setPart(helper.getLevel(), helper.absolutePos(relative), null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
    }

    private static StorageBusPart bus(GameTestHelper helper, ServerPlayer player, BlockPos relative, Direction face) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(relative);
        if (!(level.getBlockEntity(pos) instanceof appeng.api.parts.IPartHost)) cable(helper, player, relative);
        return (StorageBusPart) PartHelper.setPart(level, pos, face, player,
                (appeng.api.parts.IPartItem<?>) AEParts.STORAGE_BUS.asItem());
    }
}
