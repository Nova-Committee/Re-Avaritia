package committee.nova.mods.avaritia.gametest;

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
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.me.storage.NetworkStorage;
import appeng.parts.storagebus.StorageBusPart;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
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

    static void runSubnets(GameTestHelper helper, ServerPlayer player, int interfaces) {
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
        var drivePos = new BlockPos(2, 1, 1);
        var firstInterface = new BlockPos(3, 1, 2);
        var childPos = firstInterface.above();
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
        if (interfaces == 1) {
            second = bus(helper, player, firstInterface.south(), Direction.NORTH);
            second.setPriority(10);
            second.getConfigManager().putSetting(Settings.ACCESS, AccessRestriction.WRITE);
            bindSubnetTerminal(helper, player, childPos, Direction.EAST, 0);
        } else if (interfaces == 2) {
            helper.setBlock(leftInterface, AEBlocks.INTERFACE.block());
            second = bus(helper, player, mainPos, Direction.WEST);
            second.setPriority(10);
            helper.setBlock(leftChild.north(), AEBlocks.CREATIVE_ENERGY_CELL.block());
            manager.tryAddChannel(player, "second subnet", false);
            manager.getChannel(owner, 1).insertItem(id, nearMax, false);
            bindSubnetTerminal(helper, player, childPos, Direction.EAST, 0);
            bindSubnetTerminal(helper, player, leftChild, Direction.WEST, 1);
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
                helper.assertTrue(subnet.getAvailableStacks().get(key) == nearMax, "the physical subnet contains MAX-3 via the interface");
                var inventory = grid.getStorageService().getInventory();
                if (other != null) {
                    helper.assertTrue(other.getGridNode().isActive() && other.getGridNode().getGrid() == grid,
                            "the second storage bus is on the main grid");
                }
                if (interfaces == 2) {
                    var secondSubnet = interfaceStorage(helper, leftInterface);
                    helper.assertTrue(subnet != secondSubnet && secondSubnet.getAvailableStacks().get(key) == nearMax,
                            "the second interface exposes an independent large subnet");
                }
                if (interfaces == 3) {
                    var leaf = interfaceStorage(helper, nestedInterface);
                    helper.assertTrue(leaf instanceof NetworkStorage && leaf != subnet && leaf != inventory
                            && leaf.getAvailableStacks().get(key) == nearMax, "the nested interface exposes the third grid");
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
                if (interfaces == 1) {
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
                String evidence = "AE2 subnet bounds topology=" + interfaces + " cellFirst=" + cellFirst
                        + " subnetFirst=" + subnetFirst + " duplicate=" + duplicated + " ordinary=" + quote + "/" + plainAccepted
                        + " extraction=" + extract + "/" + extracted + " void=" + voidQuote + "/" + accepted;
                System.out.println(evidence);
                helper.assertTrue(cellFirst == Long.MAX_VALUE && subnetFirst == Long.MAX_VALUE
                        && (interfaces != 1 || duplicated == nearMax && quote == 3 && plainAccepted == 3
                        && extract == nearMax && extracted == nearMax && voidQuote == 64 && accepted == 64), evidence);
            } finally {
                manager.tryRemoveChannel(owner, 0);
                if (interfaces == 2) manager.tryRemoveChannel(owner, 1);
                chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
            }
            helper.succeed();
        });
    }

    private static MEStorage interfaceStorage(GameTestHelper helper, BlockPos relative) {
        var tile = (InterfaceBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        return tile.getInterfaceLogic().getInventory();
    }

    private static void bindSubnetTerminal(GameTestHelper helper, ServerPlayer player, BlockPos position, Direction side, int channel) {
        var terminalPos = position.relative(side);
        helper.setBlock(terminalPos, ModBlocks.tesseract.get());
        var terminal = (TesseractTile) helper.getLevel().getBlockEntity(helper.absolutePos(terminalPos));
        terminal.setOwner(player.getUUID());
        terminal.setChannel(player.getUUID(), channel);
        bus(helper, player, position, side);
    }

    private static long[] mergeIndependentStorage(MEStorage inventory, StorageBusPart left, AEItemKey key,
            committee.nova.mods.avaritia.core.channel.ServerChannel large,
            committee.nova.mods.avaritia.core.channel.ServerChannel other) {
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
            AEItemKey key, committee.nova.mods.avaritia.core.channel.ServerChannel channel, long[] merged) {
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

    private static void markSaved(committee.nova.mods.avaritia.core.channel.ServerChannel channel) {
        try {
            var method = channel.getClass().getDeclaredMethod("markSaved");
            method.setAccessible(true);
            method.invoke(channel);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static boolean dirty(committee.nova.mods.avaritia.core.channel.ServerChannel channel) {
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
