package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Drives the real neighbour callbacks, recipe manager, menus and block entity codecs. */
final class TierCraftScenario {
    private final GameTestHelper helper;
    private final ServerLevel level;
    private final BlockPos pos;
    private TierCraftTile table;

    private TierCraftScenario(GameTestHelper helper, Block block) {
        this.helper = helper;
        level = helper.getLevel();
        pos = helper.absolutePos(new BlockPos(2, 2, 2));
        set(pos, block);
        table = (TierCraftTile) level.getBlockEntity(pos);
    }

    private void set(BlockPos at, Block block) {
        level.setBlockAndUpdate(at, block.defaultBlockState());
    }

    private void power(boolean high) {
        set(pos.east(), high ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
        helper.assertTrue(level.hasNeighborSignal(pos) == high, "unexpected level of redstone signal");
    }

    private Container chest(BlockPos at) {
        set(at, Blocks.CHEST);
        return (Container) level.getBlockEntity(at);
    }

    private void put(int slot, Item item, int count) {
        table.getInventory().setStackInSlot(slot, new ItemStack(item, count));
    }

    private ItemStack slot(int i) {
        return table.getInventory().getStackInSlot(i);
    }

    private void reload(boolean legacy) {
        var fresh = TierCraftGameTests.roundTrip(level, table, legacy);
        level.removeBlockEntity(pos);
        level.setBlockEntity(fresh);
        helper.assertTrue(fresh != table && level.getBlockEntity(pos) == fresh, "must install a new tile");
        table = fresh;
    }

    private int drops(Item item, BlockPos center, double radius) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(radius)).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void fill(Container chest) {
        for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
    }

    private void ingredients(int count) {
        int size = table.tier.size;
        int mid = size * size / 2;
        Item outside = switch (size) {
            case 3 -> Items.DIAMOND;
            case 5 -> Items.COAL;
            case 7 -> ModItems.neutron_pile.get();
            default -> ModBlocks.refined_coal_block.get().asItem();
        };
        Item inside = switch (size) {
            case 3 -> Items.NETHERITE_SCRAP;
            case 5 -> ModItems.neutron_nugget.get();
            case 7 -> Items.MUSIC_DISC_CAT;
            default -> ModItems.eternal_singularity.get();
        };
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                int distance = Math.abs(x) + Math.abs(y);
                if (distance == 0) put(mid, inside, size == 7 ? 1 : count);
                else if (size != 3 && size != 7 || distance == (size == 3 ? 2 : 1)) put(mid + y * size + x, outside, count);
            }
        }
    }

    private List<ItemStack> grid() {
        return table.getInventory().getStacks().stream().map(ItemStack::copy).toList();
    }

    private void expectGrid(List<ItemStack> original, int consumed) {
        for (int i = 0; i < original.size(); i++) {
            var expected = original.get(i).copy();
            if (!expected.isEmpty()) expected.shrink(consumed);
            helper.assertTrue(ItemStack.matches(expected, slot(i)), "wrong grid item at " + i + " after " + consumed + " crafts");
        }
    }

    static void pulse(GameTestHelper helper, int size) {
        var fixture = new TierCraftScenario(helper, switch (size) {
            case 3 -> ModBlocks.sculk_crafting_table.get();
            case 5 -> ModBlocks.nether_crafting_table.get();
            case 7 -> ModBlocks.end_crafting_table.get();
            default -> ModBlocks.extreme_crafting_table.get();
        });
        Item result = switch (size) {
            case 3 -> ModItems.diamond_lattice.get();
            case 5 -> ModItems.refined_coal.get();
            case 7 -> ModItems.record_fragment.get();
            default -> ModItems.star_fuel.get();
        };
        fixture.pulseTwice(size, result, size == 7 ? 4 : 1);
    }

    private void pulseTwice(int size, Item result, int amount) {
        helper.assertTrue(table.getInventory().getSlots() == size * size, "grid dimensions");
        var chest = chest(pos.below());
        power(true);
        helper.assertTrue(chest.isEmpty(), "empty grid");
        power(false);
        ingredients(2);
        int center = size * size / 2;
        var missing = slot(center).copy();
        table.getInventory().setStackInSlot(center, ItemStack.EMPTY);
        var partial = grid();
        power(true);
        expectGrid(partial, 0);
        table.getInventory().setStackInSlot(center, missing);
        set(pos.west(), Blocks.STONE);
        helper.assertTrue(chest.isEmpty(), "incomplete or replenished while powered");
        power(false);
        var before = grid();
        long revision = table.getInventoryRevision();
        power(true);
        helper.assertTrue(table.getInventoryRevision() == revision + 1, "batch all ingredient changes into one inventory revision");
        expectGrid(before, 1);
        helper.assertTrue(chest.countItem(result) == amount, "one rising edge");
        if (size == 7) put(center, Items.MUSIC_DISC_CAT, 1);
        var second = grid();
        set(pos.west(), Blocks.REDSTONE_BLOCK);
        set(pos.east(), Blocks.AIR);
        reload(false);
        set(pos.north(), Blocks.STONE);
        helper.runAfterDelay(8, () -> {
            expectGrid(second, 0);
            helper.assertTrue(chest.countItem(result) == amount, "overlapping signals and powered reload");
            set(pos.west(), Blocks.AIR);
            expectGrid(second, 0);
            power(true);
            expectGrid(second, 1);
            helper.assertTrue(chest.countItem(result) == 2 * amount && drops(result, pos, 1) == 0, "second rising edge");
            helper.succeed();
        });
    }

    static void legacy(GameTestHelper helper) {
        var f = new TierCraftScenario(helper, ModBlocks.sculk_crafting_table.get());
        var chest = f.chest(f.pos.below());
        var result = ModItems.diamond_lattice.get();
        f.power(true);
        f.ingredients(2);
        var before = f.grid();
        f.reload(true);
        f.set(f.pos.west(), Blocks.STONE);
        helper.assertTrue(chest.isEmpty(), "an old powered save must not craft on a neighbour update");
        helper.runAfterDelay(5, () -> {
            f.set(f.pos.west(), Blocks.AIR);
            f.expectGrid(before, 0);
            f.power(false);
            f.reload(true);
            helper.runAfterDelay(5, () -> {
                f.power(true);
                f.expectGrid(before, 1);
                helper.assertTrue(chest.countItem(result) == 1, "old low save must accept its first pulse");
                f.power(false);
                f.reload(false);
                f.power(true);
                f.expectGrid(before, 2);
                helper.assertTrue(chest.countItem(result) == 2, "saved low must accept an immediate pulse");
                helper.succeed();
            });
        });
    }

    static void outputs(GameTestHelper helper) {
        new TierCraftScenario(helper, ModBlocks.end_crafting_table.get()).splitAndDrop();
    }

    private void splitAndDrop() {
        var result = ModItems.record_fragment.get();
        set(pos.north(), Blocks.AIR);
        set(pos.north().below(), Blocks.STONE);
        var top = chest(pos.above());
        var bottom = chest(pos.below());
        fill(top);
        top.setItem(0, new ItemStack(result, 62));
        ingredients(1);
        power(true);
        helper.assertTrue(top.countItem(result) == 64 && bottom.countItem(result) == 2 && drops(result, pos, 1) == 0,
                "split 2+2 in order");
        power(false);
        fill(bottom);
        ingredients(1);
        power(true);
        helper.assertTrue(drops(result, pos.north(), 0) == 4 && drops(result, pos, 1) == 4,
                "expected 4 on safe north side, got " + drops(result, pos.north(), 0) + " of " + drops(result, pos, 1)
                        + ", chests " + top.countItem(result) + "/" + bottom.countItem(result) + ", slot " + slot(24));
        power(false);
        top.clearContent();
        bottom.clearContent();
        set(pos.above(), Blocks.AIR);
        set(pos.below(), Blocks.AIR);
        int prior = drops(result, pos, 1);
        ingredients(1);
        power(true);
        helper.assertTrue(drops(result, pos.above(), 0) == 4 && drops(result, pos, 1) == prior + 4, "unobstructed top drop");
        set(pos, Blocks.AIR);
        set(pos, ModBlocks.end_crafting_table.get());
        table = (TierCraftTile) level.getBlockEntity(pos);
        ingredients(1);
        var stocked = grid();
        set(pos.west(), Blocks.STONE);
        expectGrid(stocked, 0);
        helper.assertTrue(drops(result, pos, 1) == prior + 4, "placing a table under existing power latches high");
        helper.succeed();
    }

    static void obstructed(GameTestHelper helper) {
        var f = new TierCraftScenario(helper, ModBlocks.sculk_crafting_table.get());
        for (var face : net.minecraft.core.Direction.values()) f.set(f.pos.relative(face), Blocks.STONE);
        f.ingredients(2);
        var before = f.grid();
        var result = ModItems.diamond_lattice.get();
        f.power(true);
        f.expectGrid(before, 1);
        f.reload(false);
        helper.assertTrue(f.drops(result, f.pos, 1) == 0, "no drop inside solid blocks");
        var chest = f.chest(f.pos.above());
        f.set(f.pos.west(), Blocks.GLASS);
        f.expectGrid(before, 1);
        helper.assertTrue(chest.countItem(result) == 1 && f.drops(result, f.pos, 1) == 0, "persist blocked output and retry once");
        f.set(f.pos.above(), Blocks.STONE);
        f.set(f.pos.east(), Blocks.STONE);
        int prior = f.drops(result, f.pos, 1);
        f.power(true);
        f.set(f.pos, Blocks.AIR);
        helper.assertTrue(f.drops(result, f.pos, 1) == prior + 1, "breaking recovers pending output");
        helper.succeed();
    }

    static void buckets(GameTestHelper helper) {
        var f = new TierCraftScenario(helper, ModBlocks.extreme_crafting_table.get());
        var chest = f.chest(f.pos.below());
        String pattern = "         " + "  aaaaa  " + " abbcbba " + " abaaaba " + " acadaca "
                + " abaaaba " + " abbcbba " + "  aaaaa  " + "         ";
        for (int i = 0; i < 81; i++) {
            if (pattern.charAt(i) == ' ') continue;
            f.put(i, switch (pattern.charAt(i)) {
                case 'a' -> Items.COAL_BLOCK;
                case 'b' -> Items.MAGMA_BLOCK;
                case 'c' -> Items.LAVA_BUCKET;
                default -> ModItems.eternal_singularity.get();
            }, 1);
        }
        f.power(true);
        helper.assertTrue(chest.countItem(ModItems.star_fuel.get()) == 1, "fuel from lava buckets");
        for (int i = 0; i < 81; i++) {
            helper.assertTrue(pattern.charAt(i) == 'c' ? ItemStack.matches(f.slot(i), new ItemStack(Items.BUCKET)) : f.slot(i).isEmpty(),
                    "bucket returned to original slot " + i);
        }
        helper.succeed();
    }

    static void bottles(GameTestHelper helper) {
        var f = new TierCraftScenario(helper, ModBlocks.extreme_crafting_table.get());
        var chest = f.chest(f.pos.below());
        Item[] items = { Items.APPLE, Items.GOLDEN_APPLE, Items.MELON_SLICE, Items.GLISTERING_MELON_SLICE, Items.SWEET_BERRIES,
                Items.CHORUS_FRUIT, Items.CARROT, Items.GOLDEN_CARROT, Items.POTATO, Items.POISONOUS_POTATO, Items.BEETROOT,
                Items.KELP, Items.NETHER_WART, Items.COCOA_BEANS, Items.PITCHER_POD, Items.HONEY_BOTTLE, Items.CACTUS,
                Items.BAMBOO, Items.SUGAR_CANE, Items.SEA_PICKLE, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, Items.CRIMSON_FUNGUS,
                Items.WARPED_FUNGUS, Items.WHEAT, Items.PUMPKIN, ModItems.neutron_nugget.get() };
        for (int i = 0; i < items.length; i++) f.put(54 + i, items[i], items[i] == Items.HONEY_BOTTLE ? 2 : 1);
        var before = f.grid();
        f.power(true);
        f.expectGrid(before, 1);
        helper.assertTrue(chest.countItem(ModItems.ultimate_stew.get()) == 1 && chest.countItem(Items.GLASS_BOTTLE) == 1,
                "occupied honey slot preserves one honey bottle and exports the glass bottle");
        helper.succeed();
    }

    static void manual(GameTestHelper helper, ServerPlayer player) {
        var f = new TierCraftScenario(helper, ModBlocks.extreme_crafting_table.get());
        player.setPos(f.pos.getX() + 0.5, f.pos.getY() + 1.0, f.pos.getZ() + 0.5);
        var menu = (TierCraftMenu) f.table.createMenu(1, player.getInventory());
        helper.assertTrue(menu.slots.size() == 118 && menu.getSlot(0).getItem().isEmpty(), "JEI result + 81 + 36");
        for (int i = 0; i < 81; i++) {
            var input = menu.getSlot(i + 1);
            helper.assertTrue(input.getContainerSlot() == i && input.container != player.getInventory(), "JEI grid index " + i);
            input.set(new ItemStack(Items.STONE));
            helper.assertTrue(f.slot(i).is(Items.STONE), "grid backing slot " + i);
            input.set(ItemStack.EMPTY);
        }
        for (int i = 82; i < 118; i++) helper.assertTrue(menu.getSlot(i).container == player.getInventory(), "JEI inventory range");
        f.ingredients(1);
        menu.slotsChanged(menu.getSlot(1).container);
        helper.assertTrue(menu.canTakeCraftingResult() && menu.getSlot(0).getItem().is(ModItems.star_fuel.get()), "preview");
        var before = f.grid();
        menu.quickMoveStack(player, 0);
        f.expectGrid(before, 1);
        helper.assertTrue(player.getInventory().countItem(ModItems.star_fuel.get()) == 1 && !menu.canTakeCraftingResult(), "manual craft once");
        helper.succeed();
    }
}
