package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.crafting.recipe.CompressorRecipe;
import committee.nova.mods.avaritia.common.menu.CompressorMenuData;
import committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu;
import committee.nova.mods.avaritia.common.tile.NeutronCollectorTile;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.core.io.SideConfiguration;
import committee.nova.mods.avaritia.init.handler.BlockEntityUpdateHandler;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.util.BlockEntityUpdates;
import committee.nova.mods.avaritia.util.CompressorRecipeEpoch;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Issue451MachineGameTests {
    private static final String TEMPLATE = "portable_ui_empty";

    private Issue451MachineGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void compressorCachesARealRecipeAndCarriesNativeShorts(GameTestHelper helper) {
        var level = helper.getLevel();
        var manager = level.getRecipeManager();
        var original = List.copyOf(manager.getRecipes());
        var probe = new CountingRecipe(100_000);
        var holder = new RecipeHolder<>(Const.rl("regression_451_compressor"), probe);
        var added = new ArrayList<>(original);
        added.add(holder);
        manager.replaceRecipes(added);
        CompressorRecipeEpoch.serverReloaded();
        try {
            var relative = new BlockPos(2, 2, 2);
            helper.setBlock(relative, ModBlocks.neutron_compressor.get());
            var pos = helper.absolutePos(relative);
            var compressor = (NeutronCompressorTile) level.getBlockEntity(pos);
            for (int tick = 0; tick < 32; tick++) NeutronCompressorTile.tick(level, pos, compressor.getBlockState(), compressor);
            helper.assertTrue(probe.matches.get() == 0 && compressor.getActiveRecipe() == null, "empty ticks perform no recipe matching");
            AtomicInteger inventoryChanges = new AtomicInteger();
            NeutronCompressorTile.createInventoryHandler(slot -> inventoryChanges.incrementAndGet())
                    .setStackInSlot(1, new ItemStack(Items.PURPUR_BLOCK));
            helper.assertTrue(inventoryChanges.get() == 1, "inventory factory preserves its callback");

            compressor.getInventory().setStackInSlot(1, new ItemStack(Items.PURPUR_BLOCK, 64));
            NeutronCompressorTile.tick(level, pos, compressor.getBlockState(), compressor);
            helper.assertTrue(compressor.getActiveRecipe() == probe, "look up the active recipe through the live manager");
            int matched = probe.matches.get();
            for (int tick = 0; tick < 512; tick++) NeutronCompressorTile.tick(level, pos, compressor.getBlockState(), compressor);
            helper.assertTrue(matched > 0 && probe.matches.get() == matched, "fixed material reuses the lookup across 512 ticks");
            compressor.setRecipeLock(true, probe);
            var next = new CountingRecipe(120_000);
            added.set(added.size() - 1, new RecipeHolder<>(holder.id(), next));
            manager.replaceRecipes(added);
            CompressorRecipeEpoch.serverReloaded();
            helper.assertTrue(compressor.getActiveRecipe() == next && compressor.getLockedRecipe() == next,
                    "a committed recipe epoch refreshes the active and locked recipes");
            added.set(added.size() - 1, holder);
            manager.replaceRecipes(added);
            CompressorRecipeEpoch.serverReloaded();
            var saved = compressor.saveWithFullMetadata(level.registryAccess());
            saved.putInt("Progress", 1_280_000);
            saved.putInt("MaterialCount", 100_000);
            compressor.loadWithComponents(saved, level.registryAccess());
            var serverData = new CompressorMenuData(compressor::getProgress, compressor::getMaterialCount,
                    compressor::getMaterialsRequired, compressor::getTimeRequired, compressor::isRecipeLocked, () -> Integer.MAX_VALUE);
            var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            var clientData = new SimpleContainerData(CompressorMenuData.SIZE);
            var clientMenu = new NeutronCompressorMenu(7, player.getInventory(), NeutronCompressorTile.createInventoryHandler(), pos, clientData);
            for (int slot = 0; slot < serverData.getCount(); slot++) {
                var bytes = new FriendlyByteBuf(Unpooled.buffer());
                try {
                    ClientboundContainerSetDataPacket.STREAM_CODEC.encode(bytes,
                            new ClientboundContainerSetDataPacket(7, slot, serverData.get(slot)));
                    var decoded = ClientboundContainerSetDataPacket.STREAM_CODEC.decode(bytes);
                    clientMenu.setData(decoded.getId(), decoded.getValue());
                } finally {
                    bytes.release();
                }
            }
            helper.assertTrue(clientMenu.getMaterialsRequired() == 100_000 && clientMenu.getTimeRequired() == 2_000_000
                            && clientMenu.getMaterialCount() == 100_000 && clientMenu.getProgress() == 1_280_000 && clientMenu.isRecipeLocked()
                            && clientMenu.getInputCount() == Integer.MAX_VALUE,
                    "all eleven slots survive the native signed-short packet codec");
            compressor.clearMaterials();
            saved = compressor.saveWithFullMetadata(level.registryAccess());
            var restored = new NeutronCompressorTile(pos, compressor.getBlockState());
            restored.setLevel(level);
            restored.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(restored.getMaterialCount() == 0 && restored.getProgress() == 0
                            && restored.isRecipeLocked() && restored.getLockedRecipe() == probe,
                    "ejecting a locked machine preserves its recipe through a save and load");
        } finally {
            manager.replaceRecipes(original);
            CompressorRecipeEpoch.serverReloaded();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void blockUpdatesCoalesceAndDiscardStaleEntries(GameTestHelper helper) {
        var level = helper.getLevel();
        var relative = new BlockPos(2, 2, 2);
        helper.setBlock(relative, ModBlocks.extreme_crafting_table.get());
        var pos = helper.absolutePos(relative);
        var tile = new CountingTile(pos, level.getBlockState(pos));
        level.setBlockEntity(tile);
        AtomicInteger received = new AtomicInteger();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "Batch2Capture"), false);
        var listener = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), listener, cookie) {
            @Override public void send(Packet<?> packet) {
                if (packet instanceof ClientboundBlockEntityDataPacket data && data.getPos().equals(pos)) received.incrementAndGet();
            }
            @Override public void send(Packet<?> packet, PacketSendListener callback) { send(packet); }
        };
        listener.moveTo(pos.getX() + 65.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addNewPlayer(listener);
        try {
            tile.getInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
            BlockEntityUpdates.flush(level.getServer());
            helper.assertTrue(tile.encoded == 0 && received.get() == 0, "an out-of-range observer causes no serialization");
            listener.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            for (int slot = 0; slot < 81; slot++) tile.getInventory().setStackInSlot(slot, new ItemStack(Items.DIAMOND));
            helper.assertTrue(tile.encoded == 0 && received.get() == 0, "the crafting callback only enqueues");
            BlockEntityUpdates.flush(level.getServer());
            helper.assertTrue(tile.encoded == 1 && received.get() == 1, "81 slots in one tick serialize and send once");

            tile.setChangedAndDispatch();
            BlockEntityUpdateHandler.onLevelUnload(new LevelEvent.Unload(level));
            BlockEntityUpdates.flush(level.getServer());
            helper.assertTrue(tile.encoded == 1, "dimension unload discards pending entries");
            tile.setChangedAndDispatch();
            BlockEntityUpdateHandler.onServerStopping(new ServerStoppingEvent(level.getServer()));
            BlockEntityUpdates.flush(level.getServer());
            helper.assertTrue(tile.encoded == 1, "server stop discards pending entries");
            tile.setChangedAndDispatch();
            level.removeBlockEntity(pos);
            BlockEntityUpdates.flush(level.getServer());
            helper.assertTrue(tile.encoded == 1, "removing the tile before flush discards the update");
        } finally {
            level.removePlayerImmediately(listener, Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void collectorExposesOnlyConfiguredOutputFaces(GameTestHelper helper) {
        var relative = new BlockPos(2, 2, 2);
        helper.setBlock(relative, ModBlocks.neutron_collector.get());
        var level = helper.getLevel();
        var pos = helper.absolutePos(relative);
        var collector = new CountingCollector(pos, level.getBlockState(pos));
        level.setBlockEntity(collector);
        var config = collector.getSideConfiguration();
        config.setSideMode(Direction.UP, SideConfiguration.SideMode.OFF);
        config.setSideMode(Direction.DOWN, SideConfiguration.SideMode.PASSIVE_OUTPUT);
        helper.assertTrue(collector.getSlotsForFace(Direction.UP).length == 0, "off face exposes no slots");
        var output = collector.getSlotsForFace(Direction.DOWN);
        helper.assertTrue(output.length == 1 && output[0] == 0, "configured output exposes only slot zero");
        var saved = collector.saveWithFullMetadata(level.registryAccess());
        saved.putInt("progress", collector.getProductionTicks() - 1);
        collector.loadWithComponents(saved, level.registryAccess());
        NeutronCollectorTile.serverTick(level, collector.getBlockPos(), collector.getBlockState(), collector);
        helper.assertTrue(collector.getInventory().getStackInSlot(0).getCount() == 1 && collector.data.get(0) == 0,
                "production updates the menu and persisted inventory together");
        var destination = new net.neoforged.neoforge.items.ItemStackHandler(1);
        collector.insertToHandler(destination, Direction.DOWN);
        helper.assertTrue(collector.getInventory().getStackInSlot(0).isEmpty()
                && destination.getStackInSlot(0).getCount() == 1, "automation moves the finished item exactly once");
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "CollectorCapture"), false);
        var listener = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), listener, cookie) {
            @Override public void send(Packet<?> packet) { }
            @Override public void send(Packet<?> packet, PacketSendListener callback) { }
        };
        listener.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addNewPlayer(listener);
        try {
            BlockEntityUpdates.flush(level.getServer());
            helper.assertTrue(collector.encoded == 0, "production and automation enqueue no world packets");
            collector.setIOChange();
            BlockEntityUpdates.flush(level.getServer());
            helper.assertTrue(collector.encoded == 1, "side changes still reach nearby observers");
        } finally {
            level.removePlayerImmediately(listener, Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }

    private static final class CountingCollector extends NeutronCollectorTile {
        private int encoded;

        private CountingCollector(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
            encoded++;
            return super.getUpdatePacket();
        }
    }

    private static final class CountingRecipe extends CompressorRecipe {
        private final AtomicInteger matches = new AtomicInteger();

        private CountingRecipe(int required) {
            super(Ingredient.of(Items.PURPUR_BLOCK), new ItemStack(Items.BEDROCK), required, 2_000_000);
        }

        @Override public boolean matches(CraftingInput input, Level level) {
            matches.incrementAndGet();
            return super.matches(input, level);
        }
    }

    private static final class CountingTile extends TierCraftTile {
        private int encoded;

        private CountingTile(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
            encoded++;
            return super.getUpdatePacket();
        }
    }
}
