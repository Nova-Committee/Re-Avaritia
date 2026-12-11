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

    private static StorageBusPart bus(GameTestHelper helper, ServerPlayer player, BlockPos relative, Direction face) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(relative);
        PartHelper.setPart(level, pos, null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        return (StorageBusPart) PartHelper.setPart(level, pos, face, player,
                (appeng.api.parts.IPartItem<?>) AEParts.STORAGE_BUS.asItem());
    }
}
