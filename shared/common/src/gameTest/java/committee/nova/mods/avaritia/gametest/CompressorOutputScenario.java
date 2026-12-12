package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;

/** Exercises real recipe assembly, slot writes and accounting on each loader. */
final class CompressorOutputScenario {
    private final GameTestHelper helper;
    private final IntFunction<NeutronCompressorTile> place;
    private final Function<ItemStack, ICompressorRecipe> recipe;
    private final Consumer<NeutronCompressorTile> reload;
    private final List<String> failures = new ArrayList<>();

    CompressorOutputScenario(GameTestHelper helper, IntFunction<NeutronCompressorTile> place,
                             Function<ItemStack, ICompressorRecipe> recipe, Consumer<NeutronCompressorTile> reload) {
        this.helper = helper;
        this.place = place;
        this.recipe = recipe;
        this.reload = reload;
    }

    void run(ItemStack named) {
        fullCluster();
        var diamond = new ItemStack(Items.DIAMOND);
        for (int rank = 0; rank < 4; rank++) {
            int amount = rank == 3 ? 2 : 1;
            check(rank, diamond, ItemStack.EMPTY, amount);
            check(rank, diamond.copyWithCount(3), ItemStack.EMPTY, 3 * amount);
            check(rank, diamond.copyWithCount(3), diamond.copyWithCount(58), 58 + 3 * amount);
            check(rank, diamond, diamond.copyWithCount(62), 62 + amount);
            check(rank, diamond, diamond.copyWithCount(63), rank == 3 ? 0 : 64);
            check(rank, diamond, diamond.copyWithCount(64), 0);
        }
        check(3, diamond.copyWithCount(3), ItemStack.EMPTY, 4, 4);
        check(3, diamond.copyWithCount(3), diamond, 0, 4);
        check(3, diamond, diamond.copyWithCount(65), 0);
        check(3, diamond, new ItemStack(Items.GOLD_INGOT), 0);
        check(3, new ItemStack(named.getItem()), named, 0);
        check(3, diamond.copyWithCount(3), diamond.copyWithCount(59), 0);
        check(3, new ItemStack(Items.ENDER_PEARL, 9), ItemStack.EMPTY, 16);
        check(3, new ItemStack(Items.ENDER_PEARL, 9), new ItemStack(Items.ENDER_PEARL), 0);
        check(3, new ItemStack(Items.ENDER_PEARL, 17), ItemStack.EMPTY, 0);
        check(3, new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.ENDER_PEARL, 14), 16);
        check(3, new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.ENDER_PEARL, 15), 0);
        helper.assertTrue(failures.isEmpty(), String.join("; ", failures));
        helper.succeed();
    }

    private void fullCluster() {
        var tile = place.apply(3);
        var inventory = tile.getInventory();
        for (int i = 0; i < 32; i++) {
            inventory.setStackInSlot(1, new ItemStack(ModItems.neutron_ingot.get(), 64));
            tick(tile);
        }
        helper.assertTrue(tile.getMaterialsRequired() == 2048 && tile.getTimeRequired() == 30,
                "built-in neutron ingot recipe and densest tier");
        for (int i = 1; i < 30; i++) tick(tile);
        var output = inventory.getStackInSlot(0);
        int written = output.getCount();
        reload.accept(tile);
        int saved = inventory.getStackInSlot(0).getCount();
        var taken = inventory.extractItem(0, 1, false);
        int left = inventory.getStackInSlot(0).getCount();
        if (!output.is(ModItems.full_matter_cluster.get()) || output.getMaxStackSize() != 1 || written != 1 || saved != 1
                || !taken.is(ModItems.full_matter_cluster.get()) || taken.getCount() != 1 || left != 0
                || tile.getMaterialCount() != 0 || tile.getProgress() != 0) {
            failures.add("full cluster written/saved/taken/left=" + written + "/" + saved + "/" + taken.getCount() + "/" + left);
        }
    }

    // A zero expectation means the entire batch must wait, retaining one credited material.
    private void check(int rank, ItemStack base, ItemStack existing, int expected) {
        check(rank, base, existing, expected, 64);
    }

    private void check(int rank, ItemStack base, ItemStack existing, int expected, int limit) {
        var original = place.apply(rank);
        var tile = new NeutronCompressorTile(original.getBlockPos(), original.getBlockState());
        helper.getLevel().setBlockEntity(tile);
        tile.getActiveRecipe(); // Bind the current recipe epoch before locking a test recipe.
        tile.setRecipeLock(true, recipe.apply(base));
        var inventory = tile.getInventory();
        inventory.addSlotLimit(0, limit);
        inventory.setStackInSlot(0, existing.copy());
        inventory.setStackInSlot(1, new ItemStack(Items.STRUCTURE_VOID));
        tick(tile);
        tick(tile);
        var actual = inventory.getStackInSlot(0);
        boolean waiting = expected == 0;
        if (!ItemStack.matches(actual, waiting ? existing : base.copyWithCount(expected)) || tile.getInputCount() != 0
                || tile.getProgress() != (waiting ? 1 : 0) || tile.getMaterialCount() != (waiting ? 1 : 0)) {
            failures.add(rank + " " + base + " into " + existing + " expected " + expected + " got " + actual
                    + " material=" + tile.getMaterialCount() + " progress=" + tile.getProgress());
        }
        if (rank == 3 && existing.getCount() == 63) {
            reload.accept(tile);
            helper.assertTrue(inventory.extractItem(0, 1, false).getCount() == 1, "extract one after reload");
            tick(tile);
            tick(tile);
            if (inventory.getStackInSlot(0).getCount() != 64 || tile.getMaterialCount() != 0 || tile.getProgress() != 0) {
                failures.add("62 + 2 must complete exactly once after extraction");
            }
        }
    }

    private static void tick(NeutronCompressorTile tile) {
        NeutronCompressorTile.tick(tile.getLevel(), tile.getBlockPos(), tile.getBlockState(), tile);
    }
}
