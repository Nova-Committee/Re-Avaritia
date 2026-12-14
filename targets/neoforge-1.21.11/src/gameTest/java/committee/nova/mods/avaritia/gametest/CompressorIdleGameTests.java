package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.common.crafting.recipe.CompressorRecipe;
import committee.nova.mods.avaritia.common.crafting.recipe.FullMatterClusterRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.common.tile.CompressorParcel;
import committee.nova.mods.avaritia.common.item.resources.MatterClusterItem;
import committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu;
import committee.nova.mods.avaritia.core.chest.ChestHandler;
import committee.nova.mods.avaritia.core.io.SideConfiguration.SideMode;
import committee.nova.mods.avaritia.util.CompressorRecipeEpoch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.component.DataComponents;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import committee.nova.mods.avaritia.common.net.C2SCompressorEjectPacket;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class CompressorIdleGameTests {
    public static void retainsMaterialAcrossRealTickRefillsAndLoad(GameTestHelper helper) {
        var machine = place(helper);
        batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND);
        long started = helper.getLevel().getGameTime();
        for (int repeat = 0; repeat < 512; repeat++) tick(machine);
        helper.assertTrue(machine.getMaterialStack().is(Items.STRUCTURE_VOID) && machine.syncs.size() == 1,
                "512 production calls in one real tick must retain the material without dispatching");
        helper.runAfterDelay(1, () -> batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND));
        helper.runAfterDelay(21, () -> batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(machine.syncs.size() == 1, "one-tick and twenty-tick refills send zero extra updates");
            var level = helper.getLevel();
            var saved = machine.saveWithFullMetadata(level.registryAccess());
            helper.assertTrue(saved.getLongOr("MaterialIdleSince", -1) == started + 21, "the last real refill's game time must be persisted");
            var restored = new ObservedCompressor(machine.getBlockPos(), machine.getBlockState());
            restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            level.setBlockEntity(restored);
            helper.runAfterDelay(35, () -> {
                tick(restored);
                helper.assertTrue(restored.getMaterialStack().is(Items.STRUCTURE_VOID) && restored.syncs.isEmpty(),
                        "reloaded machine must retain its material until real tick 39 of the same pause");
            });
            helper.runAfterDelay(36, () -> {
                tick(restored);
                helper.assertTrue(restored.getMaterialStack().isEmpty() && restored.getMaterialsRequired() == 0,
                        "real tick 40 must clear the retained recipe and menu requirement");
                helper.assertTrue(restored.syncs.equals(List.of(ItemStack.EMPTY)), "idle expiry dispatches exactly once");
                for (int repeat = 0; repeat < 512; repeat++) tick(restored);
                helper.assertTrue(restored.syncs.size() == 1, "expired idle must not keep dispatching");
                helper.succeed();
            });
        });
    }

    public static void acceptsNewMaterialAndFlushesLatestState(GameTestHelper helper) {
        var machine = place(helper);
        batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND);
        helper.runAfterDelay(1, () -> {
            var next = new ItemStack(Items.BARRIER);
            helper.assertTrue(machine.canInsertItem(next) && machine.getInventory().isItemValid(1, next),
                    "open input accepts a different recipe while the old material is retained");
            machine.getInventory().setStackInSlot(0, ItemStack.EMPTY);
            var external = ItemStackWrapper.create(1);
            external.setStackInSlot(0, next);
            machine.extractFromHandler(external, Direction.UP);
            helper.assertTrue(external.getStackInSlot(0).isEmpty(), "active pull accepts the other recipe during grace");
            tick(machine);
            helper.assertTrue(machine.getInventory().getStackInSlot(0).is(Items.GOLD_INGOT)
                            && machine.getMaterialStack().is(Items.BARRIER) && machine.getMaterialsRequired() == 1,
                    "the pulled stack immediately becomes the active recipe and produces the new result");
            for (int i = 0; i < 20; i++) {
                batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND);
                batch(helper, machine, Items.BARRIER, Items.GOLD_INGOT);
            }
            helper.assertTrue(machine.syncs.size() == 1, "alternating real recipes in one tick cannot dispatch again");
        });
        helper.runAfterDelay(39, () -> {
            tick(machine);
            helper.assertTrue(machine.syncs.size() == 1, "latest change is still pending at real tick 39");
        });
        helper.runAfterDelay(40, () -> {
            tick(machine);
            helper.assertTrue(machine.syncs.size() == 2 && machine.syncs.get(1).is(Items.BARRIER),
                    "real tick 40 dispatches the final alternation, with the new recipe");
            machine.setRecipeLock(true, machine.getActiveRecipe());
            helper.assertTrue(machine.syncs.size() == 3 && !machine.canInsertItem(new ItemStack(Items.STRUCTURE_VOID)),
                    "lock is immediate and keeps the input bound");
        });
        helper.runAfterDelay(81, () -> {
            tick(machine);
            helper.assertTrue(machine.getMaterialStack().is(Items.BARRIER) && machine.syncs.size() == 3,
                    "the locked recipe survives more than forty idle ticks without updates");
            machine.setRecipeLock(false, null);
            machine.clearMaterials();
            helper.assertTrue(machine.syncs.size() == 5 && machine.syncs.get(4).isEmpty()
                            && machine.getMaterialCount() == 0 && machine.getProgress() == 0,
                    "unlock and manual clear both dispatch immediately, with cleared menu data");
            batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND);
            helper.assertTrue(machine.syncs.size() == 5, "manual clear resets the world sync cooldown");
            helper.succeed();
        });
    }

    public static void ejectRequiresCurrentCompressorMenu(GameTestHelper helper) {
        var level = helper.getLevel();
        var machine = place(helper);
        var pos = machine.getBlockPos();
        batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND);
        var before = machine.saveWithFullMetadata(level.registryAccess());
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "CompressorTest"), ClientInformation.createDefault());
        var eject = new C2SCompressorEjectPacket(pos);

        player.setPos(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
        eject.apply(player);
        helper.assertTrue(machine.saveWithFullMetadata(level.registryAccess()).equals(before)
                        && player.getInventory().isEmpty() && machine.syncs.size() == 1,
                "a closed menu leaves the saved material, idle timer, slots and dispatch count intact");
        player.containerMenu = machine.createMenu(1, player.getInventory());
        player.setPos(pos.getX() + 16.5, pos.getY(), pos.getZ() + 0.5);
        eject.apply(player);
        helper.assertTrue(machine.saveWithFullMetadata(level.registryAccess()).equals(before)
                        && player.getInventory().isEmpty() && machine.syncs.size() == 1,
                "an out-of-range menu leaves the saved state and dispatch count intact");

        player.setPos(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
        eject.apply(player);
        helper.assertTrue(machine.getMaterialStack().isEmpty()
                        && !machine.saveWithFullMetadata(level.registryAccess()).contains("MaterialIdleSince")
                        && machine.getInventory().getStackInSlot(0).is(Items.DIAMOND)
                        && machine.getInventory().getStackInSlot(0).getCount() == 1
                        && player.getInventory().isEmpty()
                        && machine.syncs.size() == 2 && machine.syncs.get(1).isEmpty(),
                "an authorized menu clears the idle material and dispatches an empty snapshot immediately");
        System.out.println("Compressor ejectRequiresCurrentCompressorMenu: closed and out of range preserved state; authorized EMPTY dispatched");
        helper.succeed();
    }

    public static void expiresAndDispatchesAfterGameTimeRollback(GameTestHelper helper) {
        var level = helper.getLevel();
        var data = (ServerLevelData) level.getLevelData();
        long originalGameTime = level.getGameTime();
        var machine = place(helper);
        // Sample the same loaded block entity without letting other server ticks see the clock changes.
        try {
            data.setGameTime(10_000);
            helper.assertTrue(level.getGameTime() == 10_000, "fixture changed the authoritative game time");
            batch(helper, machine, Items.STRUCTURE_VOID, Items.DIAMOND);
            helper.assertTrue(machine.syncs.size() == 1 && machine.syncs.get(0).is(Items.STRUCTURE_VOID),
                    "the first material snapshot is dispatched at tick 10000");

            data.setGameTime(1_000);
            tick(machine);
            data.setGameTime(1_039);
            tick(machine);
            helper.assertTrue(machine.getMaterialStack().is(Items.STRUCTURE_VOID) && machine.syncs.size() == 1,
                    "rollback starts a fresh 40-tick grace period");

            data.setGameTime(1_040);
            tick(machine);
            tick(machine);
            helper.assertTrue(level.getBlockEntity(machine.getBlockPos()) == machine
                            && machine.getMaterialStack().isEmpty()
                            && machine.syncs.size() == 2 && machine.syncs.get(1).isEmpty(),
                    "the same machine dispatches one empty snapshot at tick 1040");
        } finally {
            data.setGameTime(originalGameTime);
        }
        System.out.println("Compressor expiresAndDispatchesAfterGameTimeRollback: 10000 -> 1000; EMPTY dispatched once at 1040");
        helper.succeed();
    }

    private static ItemStack batchKey() {
        var stack = new ItemStack(Items.SPECTRAL_ARROW);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("test-batch"));
        return stack;
    }

    private static int submit(NeutronCompressorTile tile, Direction side, ItemStack key, long amount, boolean simulate) {
        var handler = ((net.minecraft.server.level.ServerLevel) tile.getLevel()).getCapability(Capabilities.Item.BLOCK, tile.getBlockPos(), side);
        try (var tx = Transaction.openRoot()) {
            var resource = ItemResource.of(key);
            int accepted = handler.insert(side == null ? 1 : 0, resource, (int) Math.min(Integer.MAX_VALUE, amount), tx);
            if (amount > Integer.MAX_VALUE && handler.insert(side == null ? 1 : 0, resource, 1, tx) != 0) throw new AssertionError("overflow");
            if (!simulate) tx.commit();
            return accepted;
        }
    }

    private static NeutronCompressorTile tierMachine(GameTestHelper helper, int rank) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var blocks = List.of(ModBlocks.neutron_compressor.get(), ModBlocks.dense_neutron_compressor.get(),
                ModBlocks.denser_neutron_compressor.get(), ModBlocks.densest_neutron_compressor.get());
        level.setBlockAndUpdate(pos, blocks.get(rank).defaultBlockState());
        var machine = (NeutronCompressorTile) level.getBlockEntity(pos);
        machine.getSideConfiguration().setSideMode(Direction.UP, SideMode.ACTIVE_MIXIN);
        machine.getSideConfiguration().setSideMode(Direction.DOWN, SideMode.PASSIVE_INPUT);
        return machine;
    }

    public static void outputBatches(GameTestHelper helper) {
        var level = helper.getLevel();
        new CompressorOutputScenario(helper, rank -> tierMachine(helper, rank),
                result -> new CompressorRecipe(Ingredient.of(Items.STRUCTURE_VOID), result, 1, 1),
                tile -> {
                    var saved = tile.saveWithFullMetadata(level.registryAccess());
                    tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
                }).run(batchKey());
    }

    public static void quickMove(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "CompressorTest"), ClientInformation.createDefault());
        new CompressorQuickMoveScenario(player, tierMachine(helper, 0)).run(helper, batchKey());
    }

    public static void tierCapacity(GameTestHelper helper) {
        var level = helper.getLevel();
        var key = batchKey();
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "CompressorTest"), ClientInformation.createDefault());
        int[] limits = {64, 512, 4096, Integer.MAX_VALUE};
        for (int rank = 0; rank < limits.length; rank++) {
            int limit = limits[rank];
            var tile = tierMachine(helper, rank);
            helper.assertTrue(submit(tile, Direction.UP, new ItemStack(Items.SPAWNER), limit, false) == 0, "no recipe");
            helper.assertTrue(submit(tile, Direction.UP, key, limit - 1L, true) == limit - 1
                    && submit(tile, Direction.UP, key, limit, true) == limit
                    && submit(tile, Direction.UP, key, limit + 1L, true) == limit && tile.getInputCount() == 0, "bounds " + rank);
            var up = ((net.minecraft.server.level.ServerLevel) tile.getLevel()).getCapability(Capabilities.Item.BLOCK, tile.getBlockPos(), Direction.UP);
            var down = ((net.minecraft.server.level.ServerLevel) tile.getLevel()).getCapability(Capabilities.Item.BLOCK, tile.getBlockPos(), Direction.DOWN);
            try (var root = Transaction.openRoot()) {
                var resource = ItemResource.of(key);
                helper.assertTrue(up.insert(0, resource, 1, root) == 1, "reserve one");
                try (var child = Transaction.open(root)) {
                    helper.assertTrue(down.insert(0, resource, limit, child) == limit - 1, "same journal across faces");
                }
                helper.assertTrue(up.getAmountAsLong(0) == 1, "child rollback");
            }
            helper.assertTrue(tile.getInputCount() == 0, "root rollback");
            helper.assertTrue(submit(tile, null, key, limit, true) == limit && tile.getInputCount() == 0,
                    "unsided slot 1 simulation");
            var empty = tile.saveWithFullMetadata(level.registryAccess());
            helper.assertTrue(submit(tile, Direction.UP, key, limit - 1L, false) == limit - 1
                    && submit(tile, Direction.DOWN, key, 2, false) == 1 && tile.getInputCount() == limit,
                    "two faces share one capacity");
            tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), empty));
            helper.assertTrue(submit(tile, null, key, limit + 1L, false) == limit && tile.getInputCount() == limit,
                    "one over the limit returns the excess");
            tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), empty));
            helper.assertTrue(submit(tile, Direction.UP, key, limit, false) == limit, "single full submission");
            helper.assertTrue(submit(tile, Direction.DOWN, key, 1, false) == 0 && tile.getInputCount() == limit,
                    "second face must see the same full queue");
            var menu = (NeutronCompressorMenu) tile.createMenu(2, player.getInventory());
            helper.assertTrue(menu.getInputCount() == limit && menu.getSlot(1).getItem().getCount() == 64, "ordinary menu front");
            var saved = tile.saveWithFullMetadata(level.registryAccess());
            tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            if (rank == 3) {
                var malformed = saved.copy();
                malformed.putInt("InputReserve", Integer.MAX_VALUE);
                tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), malformed));
                helper.assertTrue(tile.getInputCount() == 64, "corrupt extra count cannot overflow or overwrite the front");
                tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            }
            helper.assertTrue(menu.quickMoveStack(player, 1).getCount() == 64 && tile.getInputCount() == limit - 64,
                    "shift out only the visible stack");
            helper.assertTrue(menu.quickMoveStack(player, 2).getCount() == 64 && tile.getInputCount() == limit,
                    "shift back into a normal slot");
            var taken = menu.getSlot(1).remove(9);
            helper.assertTrue(taken.getCount() == 9 && tile.getInputCount() == limit - 9, "manual removal");
            helper.assertTrue(submit(tile, Direction.DOWN, new ItemStack(Items.SPECTRAL_ARROW), 10, false) == 0,
                    "different components");
            helper.assertTrue(submit(tile, Direction.DOWN, key, 10, false) == 9 && tile.getInputCount() == limit, "partial acceptance");
            CompressorRecipeEpoch.serverReloaded();
            NeutronCompressorTile.tick(level, tile.getBlockPos(), tile.getBlockState(), tile);
            helper.assertTrue(tile.getMaterialCount() == Math.min(limit, tile.getMaterialsRequired())
                    && (long) tile.getMaterialCount() + tile.getInputCount() == limit, "batch consumption after reload");
            System.out.println("TIER capacity=" + limit + " credited=" + tile.getMaterialCount() + " waiting=" + tile.getInputCount());
        }
        helper.succeed();
    }

    public static void tierPull(GameTestHelper helper) {
        var level = helper.getLevel();
        var tile = tierMachine(helper, 1);
        var pos = tile.getBlockPos();
        var key = batchKey();
        level.setBlockAndUpdate(pos.above(), Blocks.CHEST.defaultBlockState());
        var chest = (ChestBlockEntity) level.getBlockEntity(pos.above());
        for (int i = 0; i < 10; i++) chest.setItem(i, key.copyWithCount(64));
        chest.setItem(1, new ItemStack(Items.SPECTRAL_ARROW, 64));
        for (int n = 0; n < 19; n++) NeutronCompressorTile.tick(level, pos, tile.getBlockState(), tile);
        helper.assertTrue(tile.getInputCount() == 0 && tile.getMaterialCount() == 0, "unchanged IO interval");
        NeutronCompressorTile.tick(level, pos, tile.getBlockState(), tile);
        helper.assertTrue(tile.getMaterialCount() == 512 && chest.getItem(1).getCount() == 64 && chest.getItem(9).getCount() == 64,
                "mixed chest must combine eight matching slots, actual=" + tile.getMaterialCount());
        var limited = new ItemStackWrapper(1, null) {
            @Override public int extract(int slot, ItemResource resource, int amount, TransactionContext tx) {
                return super.extract(slot, resource, Math.min(amount, 3), tx);
            }
        };
        limited.setStackInSlot(0, key.copyWithCount(64));
        tile.extractFromHandler(limited, Direction.UP);
        helper.assertTrue(tile.getInputCount() == 3 && limited.getStackInSlot(0).getCount() == 61, "supplier limits");
        tile.getInventory().setStackInSlot(0, new ItemStack(Items.BEDROCK));
        tile.extractFromHandler(limited, Direction.UP);
        helper.assertTrue(limited.getStackInSlot(0).getCount() == 61, "blocked output");
        tile.getInventory().setStackInSlot(0, ItemStack.EMPTY);
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "CompressorTest"), ClientInformation.createDefault());
        player.setPos(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
        var menu = tile.createMenu(4, player.getInventory());
        helper.assertTrue(menu.stillValid(player), "menu initially bound");
        tile.setRecipeLock(true, tile.getActiveRecipe());
        helper.assertTrue(tile.upgradeTo(ModBlocks.denser_neutron_compressor.get().defaultBlockState()), "upgrade");
        var next = (NeutronCompressorTile) level.getBlockEntity(pos);
        helper.assertTrue(!menu.stillValid(player) && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos)).isEmpty(),
                "upgrade invalidates old slots without drops");
        helper.assertTrue(next.isRecipeLocked() && next.getMaterialCount() == 512 && next.getInputCount() == 3
                && next.getMaterialsRequired() == 75000 && next.getSideConfiguration().getSideMode(Direction.UP) == SideMode.ACTIVE_MIXIN
                && submit(next, Direction.UP, key, 5000, false) == 4093, "upgrade must preserve both ledgers and raise capacity");
        var top = tierMachine(helper, 3);
        helper.assertTrue(submit(top, Direction.UP, key, 49977, false) == 49977, "prime gap");
        NeutronCompressorTile.tick(level, pos, top.getBlockState(), top);
        helper.assertTrue(submit(top, Direction.DOWN, key, 7, false) == 7, "pending material");
        var source = ItemStackWrapper.create(1);
        source.setStackInSlot(0, key.copyWithCount(64));
        top.extractFromHandler(source, Direction.UP);
        top.extractFromHandler(source, Direction.UP);
        helper.assertTrue(source.getStackInSlot(0).getCount() == 48 && top.getInputCount() == 23, "gap subtracts both ledgers");
        NeutronCompressorTile.tick(level, pos, top.getBlockState(), top);
        top.extractFromHandler(source, Direction.UP);
        helper.assertTrue(source.getStackInSlot(0).getCount() == 48 && top.getMaterialCount() == 50000,
                "already credited batch cannot pull");
        var bounded = tierMachine(helper, 2);
        var many = ItemStackWrapper.create(257);
        many.setStackInSlot(256, key.copyWithCount(64));
        bounded.extractFromHandler(many, Direction.UP);
        helper.assertTrue(bounded.getInputCount() == 0, "first pass bounded");
        bounded.extractFromHandler(many, Direction.UP);
        helper.assertTrue(bounded.getInputCount() == 64, "scan resumes at the skipped slot");
        // A normal provider offers 65 legal stacks. The last tier is limited by supply here.
        int[] available = {64, 512, 4096, 4160};
        for (int rank = 0; rank < available.length; rank++) {
            var machine = tierMachine(helper, rank);
            var provider = ItemStackWrapper.create(65);
            for (int i = 0; i < 65; i++) provider.setStackInSlot(i, key.copyWithCount(64));
            machine.extractFromHandler(provider, Direction.UP);
            int left = 0;
            for (int i = 0; i < 65; i++) left += provider.getStackInSlot(i).getCount();
            helper.assertTrue(machine.getInputCount() == available[rank] && left + machine.getInputCount() == 4160,
                    "ordinary supplier conservation, tier=" + rank);
        }
        System.out.println("TIER ordinary-source=64,512,4096,4160");
        // The previous iteration left 4,160 pending on this same machine. A real
        // quantity-aware source may fill the gap in one extraction and no more.
        var recipient = tierMachine(helper, 3);
        var resource = ItemResource.of(key);
        long stock = 3_500_000_000L;
        var bulk = new ChestHandler(List.of(new ChestHandler.StoredItem(resource, stock)));
        recipient.extractFromHandler(bulk, Direction.UP);
        recipient.extractFromHandler(bulk, Direction.UP);
        helper.assertTrue(recipient.getInputCount() == 50000 && bulk.amount(resource) == stock - 45840,
                "bulk pull must stop at the first recipe and leave the supplier's long count intact");
        var port = level.getCapability(Capabilities.Item.BLOCK, pos, Direction.UP);
        int room = Integer.MAX_VALUE - 50000;
        for (boolean commit : new boolean[]{false, true}) {
            try (var tx = Transaction.openRoot()) {
                int received = port.insert(0, resource, Integer.MAX_VALUE, tx);
                helper.assertTrue(received == room && bulk.extract(0, resource, received, tx) == room,
                        "the same transaction debits only the quoted amount");
                if (commit) tx.commit();
            }
            helper.assertTrue(recipient.getInputCount() == (commit ? Integer.MAX_VALUE : 50000)
                    && bulk.amount(resource) + recipient.getInputCount() == stock + 4160,
                    "both ledgers must follow the same commit or rollback");
        }
        System.out.println("TIER bulk=3500000000 pull=45840 rollback=50000 committed=" + recipient.getInputCount()
                + " source=" + bulk.amount(resource));
        var single = tierMachine(helper, 0);
        helper.assertTrue(submit(single, Direction.UP, new ItemStack(Items.CARROT_ON_A_STICK), 64, false) == 64
                && single.getInventory().getStackInSlot(1).getCount() == 1, "unstackable front");
        System.out.println("TIER chest=512 limited=3 gap=16 upgraded=4096 unstackable=1");
        helper.succeed();
    }

    public static void tierRecovery(GameTestHelper helper) {
        var level = helper.getLevel();
        var tile = tierMachine(helper, 3);
        var pos = tile.getBlockPos();
        var key = batchKey();
        int max = Integer.MAX_VALUE;
        helper.assertTrue(submit(tile, Direction.UP, key, max, false) == max, "MAX");
        NeutronCompressorTile.tick(level, pos, tile.getBlockState(), tile);
        helper.assertTrue(submit(tile, Direction.DOWN, key, max, false) == 50000, "independent second ledger");
        level.destroyBlock(pos, false);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.1));
        var parcels = drops.stream().map(ItemEntity::getItem).filter(CompressorParcel::marked).toList();
        long total = parcels.stream().mapToLong(CompressorParcel::remaining).sum();
        helper.assertTrue(parcels.size() == 2 && total == (long) max + 50000, "bounded drops=" + drops.size() + " total=" + total);
        var parcel = parcels.stream().filter(i -> CompressorParcel.remaining(i) == max).findFirst().orElseThrow().copy();
        drops.forEach(ItemEntity::discard);
        var regular = MatterClusterItem.makeClusters(List.of(key.copyWithCount(4))).get(0);
        helper.assertTrue(!CompressorParcel.marked(regular) && !MatterClusterItem.mergeClusters(parcel, regular)
                && !MatterClusterItem.mergeClusters(regular, parcel) && MatterClusterItem.getClusterSize(regular) == 4,
                "return parcels never merge with ordinary clusters");
        helper.assertTrue(CompressorParcel.marked(MatterClusterItem.makeClusters(List.of(parcel)).get(0))
                && CompressorParcel.pack(level, parcel, 10).isEmpty(), "no recursive packaging");
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "CompressorTest"), ClientInformation.createDefault());
        player.setPos(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
        for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.BEDROCK, 64));
        player.getInventory().setItem(0, parcel);
        helper.assertTrue(CompressorParcel.unpack(level, player, parcel) == 0 && CompressorParcel.remaining(parcel) == max, "full inventory");
        player.getInventory().setItem(1, key.copyWithCount(61));
        helper.assertTrue(CompressorParcel.unpack(level, player, parcel) == 3 && player.getInventory().getItem(1).getCount() == 64,
                "only the partial stack fits");
        var recipient = tierMachine(helper, 1);
        helper.assertTrue(CompressorParcel.deposit(level, pos, player, parcel) == 512
                && CompressorParcel.deposit(level, pos, player, parcel) == 0 && recipient.getInputCount() == 512
                && CompressorParcel.remaining(parcel) == max - 515 && ItemStack.isSameItemSameComponents(key, recipient.getInventory().getStackInSlot(1)),
                "refill debit must equal acceptance");
        var full = CompressorParcel.eject(level, key, 4096).get(0);
        var ingredients = NonNullList.<Ingredient>create();
        ingredients.add(Ingredient.of(regular.getItem()));
        var recipe = new FullMatterClusterRecipe("tier_parcel_test", ingredients, 1);
        java.util.function.Predicate<ItemStack> matches = stack -> recipe.matches(TierInput.of(1, 1, List.of(stack), 1), level);
        helper.assertTrue(matches.test(full) && !matches.test(regular) && !matches.test(parcel),
                "only a full legacy cluster can craft");
        var disguised = full.copy();
        var markedData = disguised.getOrDefault(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        markedData.putInt("AvaritiaCompressorReturn", 0);
        disguised.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(markedData));
        helper.assertTrue(!matches.test(disguised), "a marked cluster cannot craft even with a full legacy inventory");
        System.out.println("TIER recipe=legacy-full-only");
        var broken = parcel.copy();
        var fields = new net.minecraft.nbt.CompoundTag();
        fields.putInt("AvaritiaCompressorReturn", -1);
        broken.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(fields));
        player.getInventory().setItem(1, ItemStack.EMPTY);
        helper.assertTrue(CompressorParcel.marked(broken) && CompressorParcel.unpack(level, player, broken) == 0
                && CompressorParcel.deposit(level, pos, player, broken) == 0 && !broken.isEmpty()
                && !MatterClusterItem.mergeClusters(regular, broken), "invalid marker never takes the ordinary route");
        var last = CompressorParcel.pack(level, key, 7);
        helper.assertTrue(CompressorParcel.unpack(level, player, last) == 7 && last.isEmpty()
                && CompressorParcel.unpack(level, player, last) == 0, "last withdrawal can only happen once");
        helper.assertTrue(MatterClusterItem.getClusterSize(CompressorParcel.eject(level, key, 127).get(0)) == 127
                && CompressorParcel.remaining(CompressorParcel.eject(level, key, 50000).get(0)) == 50000,
                "small eject remains ordinary, large eject is counted");
        System.out.println("TIER guards=invalid,empty,legacy,stale,shift,bounded");
        System.out.println("TIER recovery=" + total + " parcels=2 manual=3 deposit=512 remaining=" + CompressorParcel.remaining(parcel));
        helper.succeed();
    }

    private static ObservedCompressor place(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var level = helper.getLevel();
        var state = ModBlocks.neutron_compressor.get().defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var machine = new ObservedCompressor(pos, state);
        level.setBlockEntity(machine);
        return machine;
    }

    private static void batch(GameTestHelper helper, ObservedCompressor machine, Item material, Item product) {
        machine.getInventory().setStackInSlot(0, ItemStack.EMPTY);
        var remainder = machine.getInventory().insertItem(1, new ItemStack(material), false);
        helper.assertTrue(remainder.isEmpty(), "the input slot accepts a single refill");
        tick(machine);
        helper.assertTrue(machine.getInventory().getStackInSlot(0).is(product)
                        && machine.getInventory().getStackInSlot(0).getCount() == 1
                        && machine.getMaterialCount() == 0 && machine.getProgress() == 0,
                "one input completes exactly one real recipe in this fixture");
    }

    private static void tick(ObservedCompressor machine) {
        NeutronCompressorTile.tick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }

    private static final class ObservedCompressor extends NeutronCompressorTile {
        private final List<ItemStack> syncs = new ArrayList<>();

        private ObservedCompressor(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public void setChangedAndDispatch() {
            syncs.add(getMaterialStack().copy());
            super.setChangedAndDispatch();
        }
    }
}
