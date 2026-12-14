package committee.nova.mods.avaritia.gametest;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.Direction;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.block.chest.TesseractBlock;
import committee.nova.mods.avaritia.common.menu.ChestLockData;
import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelStatePack;
import committee.nova.mods.avaritia.common.net.chest.S2CInfinityChestStatePack;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.Channel;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.chest.ItemSuper;
import committee.nova.mods.avaritia.core.chest.ServerChestHandler;
import committee.nova.mods.avaritia.core.chest.ServerChestManager;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Issue451StorageGameTests {
    private static final String TEMPLATE = "portable_ui_empty";

    @GameTest(template = TEMPLATE)
    public static void wetTickerAttachesAndDetachesOnExistingBlock(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = registeredPlayer(helper, "WetStorage");
        var manager = ServerChannelManager.getInstance();
        manager.tryAddChannel(owner.player, "wet ticker", false);
        var channel = manager.getChannel(owner.player.getUUID(), 0);
        var relative = new BlockPos(2, 2, 2);
        helper.setBlock(relative, ModBlocks.tesseract.get());
        var pos = helper.absolutePos(relative);
        var tile = (TesseractTile) level.getBlockEntity(pos);
        tile.setChannel(owner.player.getUUID(), 0);
        var dry = level.getBlockState(pos);
        var block = (TesseractBlock) dry.getBlock();
        var type = ModTileEntities.tesseract_tile.get();
        helper.assertTrue(block.getTicker(level, dry, type) == null, "a dry block exposes no block-entity ticker");
        helper.assertTrue(block.getTicker(level, dry.setValue(TesseractBlock.WATERLOGGED, true), type) != null,
                "a placed wet block exposes the server ticker");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(channel.storageFluids.isEmpty(), "dry terminal deposits no water");
            helper.assertTrue(((SimpleWaterloggedBlock) block).placeLiquid(level, pos, dry, Fluids.WATER.getSource(false)),
                    "the native liquid insertion changed the existing terminal");
        });
        helper.runAfterDelay(7, () -> {
            helper.assertTrue(level.getBlockEntity(pos) == tile && channel.storageFluids.getOrDefault("minecraft:water", 0L) >= 1_000L,
                    "the same terminal started ticking after native waterlogging");
            ((SimpleWaterloggedBlock) block).pickupBlock(owner.player, level, pos, level.getBlockState(pos));
            helper.assertTrue(!level.getBlockState(pos).getValue(TesseractBlock.WATERLOGGED), "native bucket pickup dried the terminal");
            long water = channel.storageFluids.get("minecraft:water");
            helper.runAfterDelay(4, () -> {
                owner.close();
                helper.assertTrue(channel.storageFluids.get("minecraft:water") == water && level.getBlockEntity(pos) == tile,
                        "drying detached the engine ticker without replacing the terminal");
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE)
    public static void liveChestLockPreservesVisitorAccess(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 3);
        helper.setBlock(pos, ModBlocks.infinity_chest.get());
        var tile = (InfinityChestTile) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        try (var a = registeredPlayer(helper, "LockOwner"); var b = registeredPlayer(helper, "LockVisitor")) {
            tile.setOwner(a.player.getUUID());
            tile.setChannelId(UUID.randomUUID());
            var key = ItemSuper.of(new ItemStack(Items.DIAMOND));
            tile.getChest().addItem(key, 5);
            var owner = new InfinityChestMenu(2, a.player, tile);
            var guest = new InfinityChestMenu(2, b.player, tile);
            a.player.containerMenu = owner;
            b.player.containerMenu = guest;
            owner.setFilterFromClient("owner");
            guest.setFilterFromClient("guest");
            guest.nextSort();
            int packets = b.packets.size();
            owner.clickMenuButton(a.player, 0);
            helper.assertTrue(guest.clickMenuButton(b.player, ChestLockData.SUBSCRIBE)
                    && !guest.clickMenuButton(b.player, ChestLockData.SUBSCRIBE), "subscribe once, even if lock changed first");
            guest.broadcastChanges();
            helper.assertTrue(guest.locked && guest.stillValid(b.player) && guest.canPlayerModify(b.player)
                    && guest.filter.equals("guest") && guest.sortType != owner.sortType && b.packets.size() == packets,
                    "live lock keeps the admitted view without resending the inventory");
            guest.clickMenuButton(b.player, 0);
            guest.action(StorageUtils.Action.LEFT_CLICK_DUMMY_SLOT, key);
            helper.assertTrue(tile.isLocked() && guest.getCarried().getCount() == 5, "visitor can take but cannot unlock");
            guest.action(StorageUtils.Action.LEFT_CLICK_DUMMY_SLOT, key);
            helper.assertTrue(guest.getCarried().isEmpty(), "visitor can return the stack");
            guest.removed(b.player);
            b.player.containerMenu = b.player.inventoryMenu;
            helper.assertTrue(tile.getFilter().equals("owner") && tile.getSortType() == owner.sortType,
                    "locked close preserves the owner's settings");
            owner.clickMenuButton(a.player, 0);
            guest.broadcastChanges();
            helper.assertTrue(!tile.isLocked() && guest.locked, "a detached guest menu stops following the tile");
            owner.removed(a.player);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void channelAndChestViewerLifecycle(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var a = registeredPlayer(helper, "StorageViewerA");
        var b = registeredPlayer(helper, "StorageViewerB");
        var manager = ServerChannelManager.getInstance();
        var owner = a.player.getUUID();
        manager.tryAddChannel(a.player, "viewer test", false);
        var channel = manager.getChannel(owner, 0);
        var channelPos = new BlockPos(2, 2, 2);
        var chestPos = new BlockPos(2, 2, 3);
        helper.setBlock(channelPos, ModBlocks.tesseract.get());
        helper.setBlock(chestPos, ModBlocks.infinity_chest.get());
        var terminal = (TesseractTile) level.getBlockEntity(helper.absolutePos(channelPos));
        var tile = (InfinityChestTile) level.getBlockEntity(helper.absolutePos(chestPos));
        terminal.setChannel(owner, 0);
        tile.setOwner(owner);
        tile.setChannelId(UUID.randomUUID());
        var chest = (ServerChestHandler) tile.getChest();
        var diamond = ItemSuper.of(new ItemStack(Items.DIAMOND));
        try {
            channel.addItem("minecraft:iron_ingot", 20);
            chest.addItem(diamond, 25);
            StorageViewers.tick(server);
            helper.assertTrue(a.packets.isEmpty() && b.packets.isEmpty(), "writes with nobody viewing send no storage data");
            var terminalA = new TesseractMenu(1, a.player, terminal, -1);
            a.player.containerMenu = terminalA;
            helper.assertTrue(a.packets.size() == 1 && b.packets.isEmpty(), "opening sends one snapshot to A alone");
            terminalA.action(StorageUtils.Action.LEFT_CLICK_DUMMY_SLOT, "item", "minecraft:iron_ingot");
            helper.assertTrue(a.packets.size() == 2 && b.packets.isEmpty(), "manual channel action sends immediately to A");
            int before = a.packets.size();
            var nativeChannel = level.getCapability(AECapabilities.ME_STORAGE, terminal.getBlockPos(), Direction.UP);
            var gold = AEItemKey.of(Items.GOLD_INGOT);
            var source = IActionSource.empty();
            for (int index = 0; index < 10; index++) {
                helper.assertTrue(nativeChannel.insert(gold, 1, Actionable.MODULATE, source) == 1,
                        "native insertion changes the bound channel");
            }
            helper.assertTrue(a.packets.size() == before, "native automation waits for the periodic flush");
            waitForBoundary(helper, () -> {
                helper.assertTrue(a.packets.size() == before + 1 && b.packets.isEmpty(), "ten external mutations flush once only to A");
                terminalA.setCarried(ItemStack.EMPTY);
                terminalA.removed(a.player);
                a.player.containerMenu = a.player.inventoryMenu;
                channel.addEnergy(42);
                var chestA = new InfinityChestMenu(2, a.player, tile);
                a.player.containerMenu = chestA;
                var chestB = new InfinityChestMenu(2, b.player, tile);
                b.player.containerMenu = chestB;
                int observer = b.packets.size();
                int actor = a.packets.size();
                chestA.action(StorageUtils.Action.LEFT_CLICK_DUMMY_SLOT, diamond);
                helper.assertTrue(a.packets.size() == actor + 1 && b.packets.size() == observer + 1,
                        "manual chest action updates both current menus before returning");
                var nativeChest = level.getCapability(AECapabilities.ME_STORAGE, tile.getBlockPos(), Direction.UP);
                var diamondKey = AEItemKey.of(Items.DIAMOND);
                helper.assertTrue(nativeChest.insert(diamondKey, 35, Actionable.SIMULATE, source) == 35
                        && nativeChest.getAvailableStacks().isEmpty(), "a quoted insertion leaves the empty chest unchanged");
                waitForBoundary(helper, () -> {
                    helper.assertTrue(a.packets.size() == actor + 1 && b.packets.size() == observer + 1,
                            "simulated access causes no observer increment");
                    for (int index = 0; index < 5; index++) {
                        helper.assertTrue(nativeChest.insert(diamondKey, 7, Actionable.MODULATE, source) == 7, "native chest insertion");
                    }
                    waitForBoundary(helper, () -> {
                        helper.assertTrue(a.packets.size() == actor + 2 && b.packets.size() == observer + 2,
                                "five native chest writes consolidate into one increment for each open observer");
                        StorageViewers.disconnect(server, b.player);
                        nativeChest.extract(diamondKey, 1, Actionable.MODULATE, source);
                        waitForBoundary(helper, () -> {
                            helper.assertTrue(a.packets.size() == actor + 3 && b.packets.size() == observer + 2,
                                    "native access excludes disconnected B and the closed channel menu");
                            chestA.setCarried(ItemStack.EMPTY);
                            chestA.removed(a.player);
                            chestB.removed(b.player);
                            a.close();
                            b.close();
                            helper.succeed();
                        });
                    });
                });
            });
        } catch (RuntimeException | Error ex) {
            a.close();
            b.close();
            throw ex;
        }
    }

    @GameTest(template = TEMPLATE)
    public static void canonicalVariantsAndDirtyFiles(GameTestHelper helper) throws Exception {
        var level = helper.getLevel().getServer().overworld();
        var server = level.getServer();
        var owner = registeredPlayer(helper, "StorageSave");
        var ownerId = owner.player.getUUID();
        var manager = ServerChannelManager.getInstance();
        manager.tryAddChannel(owner.player, "active", false);
        manager.tryAddChannel(owner.player, "idle", false);
        var channel = manager.getChannel(ownerId, 0);
        var chestManager = ServerChestManager.getInstance();
        var chestId = UUID.randomUUID();
        var idleChest = UUID.randomUUID();
        chestManager.ensurePlacedChest(ownerId, chestId);
        chestManager.ensurePlacedChest(ownerId, idleChest);
        var chest = chestManager.getOrCreateChest(ownerId, chestId);
        var activeItem = new ItemStack(Items.DIAMOND);
        activeItem.set(DataComponents.CUSTOM_NAME, Component.literal("first variant"));
        var otherItem = new ItemStack(Items.DIAMOND);
        otherItem.set(DataComponents.CUSTOM_NAME, Component.literal("second variant"));
        var first = ItemSuper.of(activeItem);
        var second = ItemSuper.of(otherItem);
        var base = server.getWorldPath(LevelResource.ROOT).resolve("data/avaritia");
        var activeFile = base.resolve("infinity_chest").resolve(ownerId.toString()).resolve(chestId + ".dat");
        var idleFile = base.resolve("infinity_chest").resolve(ownerId.toString()).resolve(idleChest + ".dat");
        var channelFile = base.resolve("tesseract").resolve(ownerId.toString()).resolve("0.dat");
        var idleChannelFile = channelFile.resolveSibling("1.dat");
        try {
            chest.addItem(first, 3_500_000_000L);
            chest.addItem(second, 20L);
            channel.addEnergy(42_000L);
            ServerChannelManager.onLevelSave(new LevelEvent.Save(level));
            ServerChestManager.onLevelSave(new LevelEvent.Save(level));
            FileTime marker = FileTime.fromMillis(123_000L);
            for (var file : List.of(activeFile, idleFile, channelFile, idleChannelFile)) Files.setLastModifiedTime(file, marker);
            helper.assertTrue(chest.resolveStoredItem(ItemSuper.of(activeItem)) == first, "equal components recover the canonical key instance");
            chest.removeItem(second, 20L);
            helper.assertTrue(chest.resolveStoredItem(second) == null && !chest.hasItem(second), "zero removes the variant from both indexes");
            chest.addItem(second, 1L);
            helper.assertTrue(chest.resolveStoredItem(ItemSuper.of(otherItem)) == second, "reinsertion installs the valid canonical key");
            channel.addItem("minecraft:gold_ingot", 3);
            ServerChannelManager.onLevelSave(new LevelEvent.Save(level));
            ServerChestManager.onLevelSave(new LevelEvent.Save(level));
            helper.assertTrue(!Files.getLastModifiedTime(activeFile).equals(marker) && !Files.getLastModifiedTime(channelFile).equals(marker), "changed chest and channel are persisted");
            helper.assertTrue(Files.getLastModifiedTime(idleFile).equals(marker) && Files.getLastModifiedTime(idleChannelFile).equals(marker), "clean objects keep their file mtimes");
            var reload = new ServerChestHandler(server, net.minecraft.nbt.NbtIo.readCompressed(activeFile, net.minecraft.nbt.NbtAccounter.unlimitedHeap()));
            helper.assertTrue(reload.resolveStoredItem(first) != null && reload.storageItems.get(first) == 3_500_000_000L,
                    "the real file preserves the full variant key and long quantity");
            Files.setLastModifiedTime(activeFile, marker);
            Files.setLastModifiedTime(channelFile, marker);
            ServerChannelManager.onLevelSave(new LevelEvent.Save(level));
            ServerChestManager.onLevelSave(new LevelEvent.Save(level));
            helper.assertTrue(Files.getLastModifiedTime(activeFile).equals(marker) && Files.getLastModifiedTime(channelFile).equals(marker),
                    "a second save of the same objects performs no write");
        } finally {
            owner.close();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCachedDryTerminalProxyRejectsAReusedChannelId(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                new GameProfile(UUID.randomUUID(), "ChannelReuseGT"));
        var owner = player.getUUID();
        var manager = ServerChannelManager.getInstance();
        var oldPos = new BlockPos(1, 2, 2);
        var otherPos = new BlockPos(3, 2, 2);
        helper.setBlock(oldPos, ModBlocks.tesseract.get());
        helper.setBlock(otherPos, ModBlocks.tesseract.get());
        var old = (TesseractTile) level.getBlockEntity(helper.absolutePos(oldPos));
        var other = (TesseractTile) level.getBlockEntity(helper.absolutePos(otherPos));
        manager.tryAddChannel(player, "deleted", false);
        var deleted = manager.getChannel(owner, 0);
        old.setChannel(owner, 0);
        other.setChannel(owner, 0);
        var capability = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                old.getBlockPos(), net.minecraft.core.Direction.UP);
        helper.assertTrue(capability != null && old.getChannel() == deleted, "a dry terminal exposes its real channel proxy");
        other.removeChannel(player);
        helper.runAfterDelay(8, () -> {
            manager.tryAddChannel(player, "replacement", false);
            var replacement = manager.getChannel(owner, 0);
            try {
                helper.assertTrue(deleted.isRemoved() && replacement != deleted && !replacement.isRemoved()
                                && !replacement.generation().equals(deleted.generation()), "the manager reuses slot zero with fresh identity");
                helper.assertTrue(capability.insertItem(0, new ItemStack(Items.IRON_INGOT), false).getCount() == 1
                                && replacement.isEmpty(), "the cached automation proxy accepts no items into the replacement");
                helper.assertTrue(old.getChannelInfo() == null && old.getChannel().isRemoved(), "the old dry terminal has no menu binding");
                old.setChannel(owner, 0);
                helper.assertTrue(old.getChannel() == replacement, "taking the new channel requires explicit selection");
            } finally {
                manager.tryRemoveChannel(owner, 0);
            }
            helper.succeed();
        });
    }

    private static void waitForBoundary(GameTestHelper helper, Runnable assertion) {
        var server = helper.getLevel().getServer();
        int delay = 4 - server.getTickCount() % 4;
        helper.runAfterDelay(delay + 1, assertion);
    }

    @SuppressWarnings("unchecked")
    private static RegisteredPlayer registeredPlayer(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        var server = level.getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        var player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        List<Object> packets = new ArrayList<>();
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player, cookie) {
            @Override public void send(Packet<?> packet) {
                if (packet instanceof ClientboundCustomPayloadPacket payload
                        && (payload.payload() instanceof S2CChannelStatePack || payload.payload() instanceof S2CInfinityChestStatePack)) {
                    packets.add(payload.payload());
                }
            }
            @Override public void send(Packet<?> packet, PacketSendListener callback) { send(packet); }
        };
        try {
            var field = net.minecraft.server.players.PlayerList.class.getDeclaredField("playersByUUID");
            field.setAccessible(true);
            var online = (Map<UUID, ServerPlayer>) field.get(server.getPlayerList());
            online.put(player.getUUID(), player);
            return new RegisteredPlayer(player, packets, online);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private record RegisteredPlayer(ServerPlayer player, List<Object> packets,
                                    Map<UUID, ServerPlayer> online) implements AutoCloseable {
        @Override public void close() {
            StorageViewers.disconnect(player.server, player);
            online.remove(player.getUUID(), player);
            player.containerMenu = player.inventoryMenu;
        }
    }
}
