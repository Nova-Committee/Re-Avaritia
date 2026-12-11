package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import committee.nova.mods.avaritia.common.net.C2SCompressorEjectPacket;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompressorIdleGameTests {
    @GameTest(template = "portable_ui_empty", timeoutTicks = 100)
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
            helper.assertTrue(saved.getLong("MaterialIdleSince") == started + 21, "the last real refill's game time must be persisted");
            var restored = new ObservedCompressor(machine.getBlockPos(), machine.getBlockState());
            restored.loadWithComponents(saved, level.registryAccess());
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

    @GameTest(template = "portable_ui_empty", timeoutTicks = 100)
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

    @GameTest(template = "portable_ui_empty", timeoutTicks = 100)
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

    @GameTest(template = "portable_ui_empty", timeoutTicks = 100)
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
