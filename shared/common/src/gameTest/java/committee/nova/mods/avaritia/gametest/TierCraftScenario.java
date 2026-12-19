package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.util.AreaToolFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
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
        var fresh = TierCraftGameTests.roundTrip(level, table, tag -> {
            if (legacy) tag.remove("RedstonePowered");
        });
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

    static void actions(GameTestHelper helper) {
        TierActionWireChecks.check(helper);
        var f = new TierCraftScenario(helper, ModBlocks.extreme_crafting_table.get());
        var player = TierCraftGameTests.observer(helper);
        player.setPos(f.pos.getX() + 0.5, f.pos.getY() + 1, f.pos.getZ() + 0.5);
        var menu = (TierCraftMenu) f.table.createMenu(1, player.getInventory());
        var chest = f.chest(f.pos.below());
        // Offset, mirrored, and two crafts away from breaking. The tool is recipe slot zero.
        var tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamageValue(tool.getMaxDamage() - 2);
        f.put(61, Items.MELON, 2);
        f.table.getInventory().setStackInSlot(62, tool);
        menu.slotsChanged(menu.getSlot(1).container);
        helper.assertTrue(menu.getSlot(0).getItem().is(Items.MELON_SLICE)
                && menu.getSlot(0).getItem().getCount() == 9, "mirrored damage recipe preview");
        for (int i = 82; i < 118; i++) menu.getSlot(i).set(new ItemStack(Items.STONE, 64));
        menu.getSlot(117).set(new ItemStack(Items.MELON_SLICE, 56));
        var before = f.grid();
        helper.assertTrue(menu.quickMoveStack(player, 0).isEmpty()
                && player.getInventory().countItem(Items.MELON_SLICE) == 56, "reject partial shift output");
        f.expectGrid(before, 0);
        menu.getSlot(117).set(ItemStack.EMPTY);
        menu.quickMoveStack(player, 0);
        helper.assertTrue(player.getInventory().countItem(Items.MELON_SLICE) == 9 && f.slot(61).getCount() == 1
                && f.slot(62).is(Items.IRON_PICKAXE) && f.slot(62).getDamageValue() == f.slot(62).getMaxDamage() - 1,
                "one shift craft must damage only the tool in its real slot");
        f.power(true);
        helper.assertTrue(chest.countItem(Items.MELON_SLICE) == 9 && f.slot(61).isEmpty() && f.slot(62).isEmpty(),
                "the last point breaks the tool on the next pulse");
        f.power(false);
        f.put(72, Items.STICK, 3);
        f.put(4, Items.FLINT, 1);
        menu.slotsChanged(menu.getSlot(1).container);
        helper.assertTrue(menu.getSlot(0).getItem().is(Items.EMERALD), "shapeless preview");
        menu.getSlot(117).set(ItemStack.EMPTY);
        menu.quickMoveStack(player, 0);
        helper.assertTrue(f.slot(72).is(Items.STICK) && f.slot(72).getCount() == 3 && f.slot(4).is(Items.CLAY_BALL)
                && player.getInventory().countItem(Items.EMERALD) == 1, "keep one unit and replace by declaration index");
        f.put(4, Items.FLINT, 1);
        f.power(true);
        helper.assertTrue(chest.countItem(Items.EMERALD) == 1 && f.slot(72).getCount() == 3 && f.slot(4).is(Items.CLAY_BALL),
                "shapeless automation must agree with the menu");
        f.power(false);
        f.put(4, Items.FLINT, 1);
        f.rememberOne(player);
        f.power(true);
        f.supply(new ItemStack(Items.STICK), 0, false);
        f.supply(new ItemStack(Items.FLINT), 0, false);
        helper.assertTrue(chest.countItem(Items.EMERALD) == 2 && f.slot(72).getCount() == 3 && f.slot(4).is(Items.CLAY_BALL),
                "input limits must not truncate a kept stack or reject a replacement");
        f.power(false);
        f.set(f.pos, Blocks.AIR);
        new TierCraftScenario(helper, ModBlocks.extreme_crafting_table.get()).blockedFeedAndTool(player);
        helper.succeed();
    }

    private void rememberOne(ServerPlayer player) {
        useUpgrade(player, new ItemStack(ModItems.infinity_upgrade.get()), true, true);
        var menu = openFeed(player, 27);
        helper.assertTrue(menu.clickMenuButton(player, 83) && menu.clickMenuButton(player, 84), "remember and limit");
        player.containerMenu = player.inventoryMenu;
    }

    private void blockedFeedAndTool(ServerPlayer player) {
        for (var face : Direction.values()) set(pos.relative(face), Blocks.STONE);
        int prior = drops(Items.MELON_SLICE, pos, 1);
        put(61, Items.MELON, 1);
        var tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamageValue(tool.getMaxDamage() - 2);
        table.getInventory().setStackInSlot(62, tool);
        rememberOne(player);
        power(true);
        helper.assertTrue(slot(61).isEmpty() && slot(62).getDamageValue() == tool.getMaxDamage() - 1,
                "blocked output only wears the tool once");
        supply(new ItemStack(Items.IRON_PICKAXE), 0, false);
        supply(new ItemStack(Items.MELON, 3), 1, true);
        supply(new ItemStack(Items.MELON, 3), 1, false);
        var stocked = grid();
        reload(false);
        var output = chest(pos.below());
        set(pos.west(), Blocks.GLASS);
        expectGrid(stocked, 0);
        helper.assertTrue(output.countItem(Items.MELON_SLICE) == 9, "restore and flush once");
        power(false);
        power(true);
        helper.assertTrue(output.countItem(Items.MELON_SLICE) == 18 && slot(61).isEmpty() && slot(62).isEmpty(),
                "second pulse breaks tool");
        supply(new ItemStack(Items.IRON_PICKAXE), 1, false);
        supply(new ItemStack(Items.MELON, 2), 1, false);
        helper.assertTrue(output.countItem(Items.MELON_SLICE) == 18 && slot(62).getDamageValue() == 0 && slot(61).getCount() == 1,
                "refilling does not retrigger a high signal");
        power(false);
        power(true);
        helper.assertTrue(output.countItem(Items.MELON_SLICE) == 27 && slot(62).is(Items.IRON_PICKAXE)
                && slot(62).getDamageValue() == 1 && slot(61).isEmpty() && drops(Items.MELON_SLICE, pos, 1) == prior,
                "third pulse must yield nine more slices and wear the new tool once");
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

    static void feed(GameTestHelper helper, ServerPlayer player) {
        for (Block block : List.of(ModBlocks.sculk_crafting_table.get(), ModBlocks.nether_crafting_table.get(),
                ModBlocks.end_crafting_table.get(), ModBlocks.extreme_crafting_table.get())) {
            var f = new TierCraftScenario(helper, block);
            f.set(f.pos.below(), Blocks.STONE);
            player.setPos(f.pos.getX() + 0.5, f.pos.getY(), f.pos.getZ() - 1.5);
            f.feedLifecycle(player, block);
        }
        var f = new TierCraftScenario(helper, ModBlocks.extreme_crafting_table.get());
        f.ingredients(1);
        f.useUpgrade(player, new ItemStack(ModItems.infinity_upgrade.get()), true, true);
        var menu = f.openFeed(player, 7);
        helper.assertTrue(menu.clickMenuButton(player, 94), "apply the star fuel pattern in one request");
        var original = f.grid();
        for (int i = 0; i < original.size(); i++) {
            if (!original.get(i).isEmpty()) menu.getSlot(i + 1).set(ItemStack.EMPTY);
        }
        menu.broadcastChanges();
        f.expectGrid(original, 1);
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "no preview before the hopper runs");
        var chest = f.chest(f.pos.below());
        f.set(f.pos.above(), Blocks.HOPPER);
        var hopper = (Container) f.level.getBlockEntity(f.pos.above());
        hopper.setItem(0, new ItemStack(ModBlocks.refined_coal_block.get(), 8));
        hopper.setItem(1, new ItemStack(ModItems.eternal_singularity.get()));
        helper.runAfterDelay(84, () -> {
            helper.assertTrue(hopper.isEmpty(), "actual hopper must supply 8 + 1");
            f.expectGrid(original, 0);
            f.set(f.pos.above(), Blocks.AIR);
            menu.broadcastChanges();
            helper.assertTrue(menu.getSlot(0).getItem().is(ModItems.star_fuel.get()), "supplier refreshes preview");
            f.power(true);
            f.expectGrid(original, 1);
            helper.assertTrue(chest.countItem(ModItems.star_fuel.get()) == 1, "one output");
            f.supply(new ItemStack(ModBlocks.refined_coal_block.get(), 8), 8, false);
            f.supply(new ItemStack(ModItems.eternal_singularity.get()), 1, false);
            f.expectGrid(original, 0);
            helper.assertTrue(chest.countItem(ModItems.star_fuel.get()) == 1, "held power must not craft");
            f.power(false);
            f.power(true);
            f.expectGrid(original, 1);
            helper.assertTrue(chest.countItem(ModItems.star_fuel.get()) == 2, "second pulse");
            player.containerMenu = player.inventoryMenu;
            helper.succeed();
        });
    }

    private TierCraftMenu openFeed(ServerPlayer player, int id) {
        var menu = (TierCraftMenu) table.createMenu(id, player.getInventory());
        player.containerMenu = menu;
        return menu;
    }

    private void supply(ItemStack input, int expected, boolean simulate) {
        var before = grid();
        var copy = input.copy();
        long revision = table.getInventoryRevision();
        if (simulate) {
            for (var side : Direction.values()) {
                int quoted = TierCraftGameTests.supply(level, table, side, input, true);
                helper.assertTrue(quoted == expected, "wrong quote from " + side + ": " + quoted);
                expectGrid(before, 0);
            }
        }
        int moved = TierCraftGameTests.supply(level, table, Direction.UP, input, simulate);
        helper.assertTrue(moved == expected && ItemStack.matches(input, copy), "expected " + expected + " moved " + moved);
        if (simulate || expected == 0) {
            expectGrid(before, 0);
            helper.assertTrue(revision == table.getInventoryRevision(), "simulation or refusal dirtied inventory");
        }
    }

    private void useUpgrade(ServerPlayer player, ItemStack stack, boolean crouch, boolean success) {
        var before = grid();
        int damage = stack.getDamageValue();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(crouch);
        try {
            var result = stack.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(result.consumesAction() == success, "unexpected upgrade result " + result);
            helper.assertTrue(player.getMainHandItem() == stack && stack.getCount() == 1
                    && stack.getDamageValue() == damage + (success ? 1 : 0), "charge exactly one point on success");
            expectGrid(before, 0);
        } finally {
            player.setShiftKeyDown(false);
        }
    }

    private void damagedLayouts() {
        // Edit copies of an enabled layout without disturbing the two live viewers.
        for (String fault : List.of("missing", "numeric", "fraction", "overflow", "flag", "short", "unknown")) {
            var copy = TierCraftGameTests.roundTrip(level, table, tag -> {
                var feed = (CompoundTag) tag.get("AvaritiaCraftingFeed");
                var slots = (ListTag) feed.get("slots");
                var first = (CompoundTag) slots.get(0);
                switch (fault) {
                    case "missing" -> feed.remove("upgraded");
                    case "numeric" -> feed.putInt("upgraded", 1);
                    case "fraction" -> first.putDouble("limit", 1.5);
                    case "overflow" -> first.putLong("limit", 4294967297L);
                    case "flag" -> feed.putInt("enabled", 0);
                    case "short" -> slots.remove(0);
                    case "unknown" -> first.putString("item", "avaritia:missing_feed_filter");
                }
            });
            boolean locked = fault.equals("missing") || fault.equals("numeric");
            helper.assertTrue(copy.feed.unlocked() == !locked && copy.feed.enabled() == !locked
                    && copy.feed.limit(0) == (locked ? -1 : 0) && copy.feed.limit(copy.feed.slots() - 1) == (locked ? -1 : 0)
                    && ItemStack.matches(copy.getInventory().getStackInSlot(0), slot(0)), "malformed feed: " + fault);
        }
    }

    private void applyOne(ServerPlayer player, TierCraftMenu menu, TierCraftMenu viewer, int last) {
        var carried = new ItemStack(Items.DIAMOND, 3);
        menu.setCarried(carried.copy());
        var original = grid();
        long revision = table.getInventoryRevision();
        player.getAbilities().mayBuild = false;
        try {
            helper.assertTrue(!menu.clickMenuButton(player, 94), "cannot apply without build permission");
        } finally {
            player.getAbilities().mayBuild = true;
        }
        helper.assertTrue(!viewer.isFeedEnabled() && viewer.feedLimit(0) == -1
                && table.getInventoryRevision() == revision, "denied apply left no settings");
        helper.assertTrue(menu.clickMenuButton(player, 94) && viewer.isFeedEnabled()
                && table.getInventoryRevision() == revision + 1, "one request must commit the limited layout once");
        for (int i = 0; i <= last; i++) {
            var sample = original.get(i);
            helper.assertTrue(sample.isEmpty() ? viewer.feedLimit(i) == 0 && viewer.feedFilter(i).isEmpty()
                    : viewer.feedLimit(i) == 1 && viewer.feedFilter(i).is(sample.getItem()), "wrong applied rule " + i);
        }
        expectGrid(original, 0);
        helper.assertTrue(ItemStack.matches(carried, menu.getCarried()), "apply must not consume the cursor");
        // Remove the samples after editing. A late request must not overwrite a suspended layout.
        helper.assertTrue(menu.clickMenuButton(player, last) && menu.clickMenuButton(player, 91)
                && menu.clickMenuButton(player, last) && menu.clickMenuButton(player, 88)
                && viewer.feedLimit(last) == 8 && menu.clickMenuButton(player, 82), "custom limit before empty apply");
        for (int i = 0; i <= last; i++) menu.getSlot(i + 1).set(ItemStack.EMPTY);
        revision = table.getInventoryRevision();
        helper.assertTrue(menu.clickMenuButton(player, last) && !menu.clickMenuButton(player, 94)
                && !menu.clickMenuButton(player, 87) && table.getInventoryRevision() == revision
                && !viewer.isFeedEnabled() && viewer.feedLimit(last) == 8 && viewer.feedFilter(last).is(Items.GOLD_INGOT)
                && viewer.feedLimit(1) == 0 && ItemStack.matches(carried, menu.getCarried()), "empty apply must be inert");
        menu.setCarried(ItemStack.EMPTY);
        put(last, Items.IRON_INGOT, 2);
        helper.assertTrue(menu.clickMenuButton(player, 94) && viewer.isFeedEnabled()
                && viewer.feedLimit(last) == 1 && viewer.feedFilter(last).is(Items.IRON_INGOT)
                && viewer.feedLimit(0) == 0 && slot(last).getCount() == 2, "replace from current inputs only");
        menu.getSlot(last + 1).set(ItemStack.EMPTY);
        helper.assertTrue(!menu.clickMenuButton(player, 94) && viewer.isFeedEnabled() && viewer.feedLimit(last) == 1
                && viewer.feedFilter(last).is(Items.IRON_INGOT), "empty apply preserves an active pattern");
        helper.assertTrue(menu.clickMenuButton(player, 83) && viewer.isFeedEnabled()
                && viewer.feedLimit(last) == 0 && viewer.feedFilter(last).isEmpty(), "legacy empty pattern stays compatible");
    }

    private void feedLifecycle(ServerPlayer player, Block block) {
        reload(true);
        int last = table.tier.size * table.tier.size - 1;
        var a = openFeed(player, 2);
        var connected = TierCraftGameTests.inputConnected(level, table);
        helper.assertTrue(connected.getAsBoolean() == TierCraftGameTests.LEGACY_INPUT, "locked input exposure");
        var peer = TierCraftGameTests.observer(helper);
        peer.setPos(player.getX(), player.getY(), player.getZ());
        var b = openFeed(peer, 3);
        helper.assertTrue(!a.isFeedUnlocked() && !a.isFeedEnabled() && a.feedSlots() == last + 1
                && a.feedLimit(last) == -1, "legacy rules");
        for (int i = 0; i <= 92; i++) helper.assertTrue(!a.clickMenuButton(player, i), "locked button " + i);
        supply(new ItemStack(Items.GOLD_INGOT, 5), TierCraftGameTests.LEGACY_INPUT ? 5 : 0, true);
        put(0, Items.IRON_INGOT, 9);
        helper.assertTrue(!a.clickMenuButton(player, 94), "locked table must reject apply even with samples");
        var kit = new ItemStack(ModItems.infinity_upgrade.get());
        var other = kit.copy();
        useUpgrade(player, kit, false, false);
        kit.setDamageValue(kit.getMaxDamage());
        useUpgrade(player, kit, true, false);
        kit.setDamageValue(kit.getMaxDamage() - 1);
        player.getAbilities().mayBuild = false;
        try {
            useUpgrade(player, kit, true, false);
        } finally {
            player.getAbilities().mayBuild = true;
        }
        player.setPos(player.getX() + 16, player.getY(), player.getZ());
        useUpgrade(player, kit, true, false);
        player.setPos(peer.getX(), peer.getY(), peer.getZ());
        helper.assertTrue(!a.isFeedUnlocked(), "refused upgrade");
        useUpgrade(player, kit, true, true);
        useUpgrade(peer, other, true, false);
        useUpgrade(player, other.copy(), true, false);
        helper.assertTrue(connected.getAsBoolean() == TierCraftGameTests.LEGACY_INPUT, "upgrade alone must not change input");
        helper.assertTrue(a.isFeedUnlocked() && b.isFeedUnlocked() && !b.isFeedEnabled()
                && b.feedFilter(0).isEmpty() && b.feedLimit(0) == -1 && slot(0).getCount() == 9,
                "unlock must not copy, activate or truncate the grid");
        helper.assertTrue(!a.clickMenuButton(peer, 81) && !a.clickMenuButton(player, -1)
                && !a.clickMenuButton(player, 86) && !a.clickMenuButton(player, 93), "foreign, invalid or stale edit");
        player.setPos(player.getX() + 16, player.getY(), player.getZ());
        helper.assertTrue(!a.clickMenuButton(player, 81) && !a.clickMenuButton(player, 94), "remote edit");
        player.setPos(peer.getX(), peer.getY(), peer.getZ());
        helper.assertTrue(!a.clickMenuButton(peer, 94) && !a.clickMenuButton(player, 95), "foreign apply or unknown button");
        put(last, Items.GOLD_INGOT, 1);
        applyOne(player, a, b, last);
        helper.assertTrue(connected.getAsBoolean() && a.clickMenuButton(player, 85)
                && connected.getAsBoolean() == TierCraftGameTests.LEGACY_INPUT, "apply and clear update cached input");
        put(0, Items.IRON_INGOT, 9);
        put(last / 2, Items.IRON_INGOT, 1);
        put(last, Items.IRON_INGOT, 1);
        var original = grid();
        helper.assertTrue(a.clickMenuButton(player, 83) && b.isFeedEnabled() && b.feedLimit(1) == 0
                && b.feedFilter(last).is(Items.IRON_INGOT) && b.feedLimit(last) == -1, "copy actual layout without a cap");
        damagedLayouts();
        helper.assertTrue(connected.getAsBoolean(), "cached input must connect on enable");
        helper.assertTrue(a.clickMenuButton(player, 82) && connected.getAsBoolean() == TierCraftGameTests.LEGACY_INPUT,
                "cached input must return to its previous state on disable");
        helper.assertTrue(a.clickMenuButton(player, 81) && connected.getAsBoolean(), "cached input must reconnect");
        helper.assertTrue(a.clickMenuButton(player, 0) && b.clickMenuButton(peer, last)
                && b.clickMenuButton(peer, 92) && a.clickMenuButton(player, 87)
                && a.feedLimit(last) == 1 && b.feedLimit(0) == 0, "independent selections");
        helper.assertTrue(a.clickMenuButton(player, 0) && a.clickMenuButton(player, 92)
                && a.clickMenuButton(player, 84) && a.feedLimit(1) == 0, "limit without reopening holes");
        expectGrid(original, 0);
        supply(new ItemStack(Items.IRON_INGOT), 0, false);
        for (int i = 0; i <= last; i++) a.getSlot(i + 1).set(ItemStack.EMPTY);
        var carrier = mine(player, block);
        tryCreativePlacement(player, carrier);
        helper.assertTrue(!a.clickMenuButton(player, 85), "removed table");
        place(player, carrier);
        helper.assertTrue(!a.clickMenuButton(player, 85) && !a.clickMenuButton(player, 94), "replaced table");
        reload(false);
        var menu = openFeed(player, 4);
        helper.assertTrue(menu.isFeedEnabled() && menu.feedLimit(last) == 1 && menu.feedLimit(1) == 0
                && menu.feedFilter(last).is(Items.IRON_INGOT) && grid().stream().allMatch(ItemStack::isEmpty), "empty carrier");
        helper.assertTrue(menu.clickMenuButton(player, last) && menu.clickMenuButton(player, 91)
                && menu.feedLimit(last) == 9 && !menu.clickMenuButton(player, 91), "single-use selection");
        helper.assertTrue(menu.clickMenuButton(player, last) && menu.clickMenuButton(player, 90)
                && menu.feedLimit(last) == 1, "reduce by eight");
        helper.assertTrue(menu.clickMenuButton(player, last) && menu.clickMenuButton(player, 89)
                && menu.feedLimit(last) == 2 && menu.clickMenuButton(player, last)
                && menu.clickMenuButton(player, 88) && menu.feedLimit(last) == 1, "adjust by one");
        helper.assertTrue(menu.clickMenuButton(player, 82) && !menu.isFeedEnabled(), "suspend layout");
        supply(new ItemStack(Items.GOLD_INGOT, 5), TierCraftGameTests.LEGACY_INPUT ? 5 : 0, true);
        helper.assertTrue(menu.clickMenuButton(player, 81) && menu.feedFilter(last).is(Items.IRON_INGOT), "resume layout");
        supply(new ItemStack(Items.GOLD_INGOT, 5), 0, false);
        supply(new ItemStack(Items.IRON_INGOT, 5), 3, true);
        supply(new ItemStack(Items.IRON_INGOT, 5), 3, false);
        for (int i = 0; i <= last; i++) {
            helper.assertTrue(slot(i).getCount() == (i == 0 || i == last / 2 || i == last ? 1 : 0), "distribution " + i);
        }
        var loaded = mine(player, block);
        place(player, loaded);
        menu = openFeed(player, 5);
        helper.assertTrue(menu.isFeedEnabled() && menu.feedLimit(last) == 1 && slot(last).getCount() == 1, "loaded carrier");
        // A cursor stack is not a sample. Only the selected rule may change, even after permission loss.
        var carried = new ItemStack(Items.DIAMOND, 3);
        menu.setCarried(carried.copy());
        helper.assertTrue(menu.clickMenuButton(player, 0), "select before permission loss");
        player.getAbilities().mayBuild = false;
        try {
            helper.assertTrue(!menu.clickMenuButton(player, 86), "check permission again when editing");
        } finally {
            player.getAbilities().mayBuild = true;
        }
        helper.assertTrue(!menu.clickMenuButton(player, 86) && menu.feedFilter(0).is(Items.IRON_INGOT)
                && menu.feedLimit(0) == 1, "refused edit consumes its own selection");
        menu.getSlot(1).set(ItemStack.EMPTY);
        supply(new ItemStack(Items.GOLD_INGOT, 2), 0, false);
        helper.assertTrue(menu.clickMenuButton(player, 0) && menu.clickMenuButton(player, 86)
                && menu.feedFilter(0).isEmpty() && menu.feedLimit(0) == -1 && menu.feedLimit(1) == 0
                && menu.feedLimit(last) == 1 && menu.feedFilter(last).is(Items.IRON_INGOT), "free one slot only");
        supply(new ItemStack(Items.GOLD_INGOT, 2), 2, false);
        helper.assertTrue(slot(0).is(Items.GOLD_INGOT) && slot(0).getCount() == 2 && menu.clickMenuButton(player, 0)
                && menu.clickMenuButton(player, 88) && menu.feedLimit(0) == 63 && menu.clickMenuButton(player, 0)
                && menu.clickMenuButton(player, 91) && menu.feedLimit(0) == 64, "clamp to the stack limit");
        helper.assertTrue(menu.clickMenuButton(player, 0) && menu.clickMenuButton(player, 92)
                && slot(0).getCount() == 2 && ItemStack.matches(menu.getCarried(), carried), "preserve overfill and cursor");
        menu.setCarried(ItemStack.EMPTY);
        menu.getSlot(1).set(new ItemStack(Items.IRON_INGOT, 34));
        helper.assertTrue(slot(0).getCount() == 34 && menu.clickMenuButton(player, 85) && !menu.isFeedEnabled()
                && menu.feedFilter(last).isEmpty() && menu.feedLimit(1) == -1 && slot(0).getCount() == 34, "manual and reset");
        for (int i = 0; i <= last; i++) menu.getSlot(i + 1).set(ItemStack.EMPTY);
        var cleared = mine(player, block);
        place(player, new ItemStack(block));
        helper.assertTrue(!table.feed.unlocked(), "replacement at same position is locked");
        useUpgrade(player, kit, true, false);
        helper.assertTrue(!table.feed.unlocked(), "spent upgrade cannot unlock a second table");
        mine(player, block);
        place(player, cleared);
        reload(false);
        menu = openFeed(player, 6);
        helper.assertTrue(menu.isFeedUnlocked() && !menu.isFeedEnabled() && menu.feedLimit(last) == -1,
                "cleared, empty table still owns its upgrade");
        helper.assertTrue(menu.clickMenuButton(player, 81), "start free distribution");
        supply(new ItemStack(Items.IRON_INGOT, 3), 3, false);
        helper.assertTrue(slot(0).getCount() == 1 && slot(1).getCount() == 1 && slot(2).getCount() == 1, "spread before top-up");
        player.containerMenu = player.inventoryMenu;
        peer.containerMenu = peer.inventoryMenu;
        helper.assertTrue(!menu.clickMenuButton(player, 85), "closed menu");
        mine(player, block);
    }

    static void carry(GameTestHelper helper, ServerPlayer player) {
        for (Block block : List.of(ModBlocks.sculk_crafting_table.get(), ModBlocks.nether_crafting_table.get(),
                ModBlocks.end_crafting_table.get(), ModBlocks.extreme_crafting_table.get())) {
            var f = new TierCraftScenario(helper, block);
            player.setPos(f.pos.getX() + 0.5, f.pos.getY(), f.pos.getZ() - 1.5);
            f.set(f.pos.below(), Blocks.STONE);
            int last = f.table.tier.size * f.table.tier.size - 1;
            f.put(0, Items.FLINT, 3);
            f.put(last / 2, Items.IRON_PICKAXE, 1);
            f.slot(last / 2).setDamageValue(42);
            f.put(last, Items.EMERALD, 2);
            var before = f.grid();
            f.reload(true);
            f.expectGrid(before, 0);
            var menu = (TierCraftMenu) f.table.createMenu(1, player.getInventory());
            var packed = f.mine(player, block);
            helper.assertTrue(!menu.stillValid(player), "the original menu must close");
            helper.assertTrue(!ItemStack.matches(packed, new ItemStack(block)), "loaded table merged with empty table");
            f.tryCreativePlacement(player, packed);
            f.place(player, packed.copy());
            f.expectGrid(before, 0);
            f.reload(false);
            f.expectGrid(before, 0);
            helper.assertTrue(ItemStack.matches(packed, f.mine(player, block)), "second harvest changed cargo");
            f.place(player, new ItemStack(block));
            helper.assertTrue(f.grid().stream().allMatch(ItemStack::isEmpty), "old empty table");
            var empty = new ItemStack(block);
            var other = (TierCraftMenu) f.table.createMenu(2, player.getInventory());
            helper.assertTrue(other.getSlot(1).mayPlace(empty) && !other.getSlot(1).mayPlace(packed), "manual nesting");
            var inventory = f.table.getInventory();
            helper.assertTrue(inventory.insertItem(0, empty.copy(), true).isEmpty()
                    && ItemStack.matches(inventory.insertItem(0, packed.copy(), false), packed) && f.slot(0).isEmpty(), "automatic nesting");
            helper.assertTrue(ItemStack.matches(empty, f.mine(player, block)), "empty drop changed");
            f.place(player, empty.copy());
            f.put(0, Items.EMERALD, 3);
            helper.assertTrue(!ItemStack.matches(packed, f.mine(player, block)), "different inputs merged");
            f.place(player, empty.copy());
            f.put(last, Items.FLINT, 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertTrue(player.gameMode.destroyBlock(f.pos) && f.level.isEmptyBlock(f.pos), "bare hand break");
            var loose = f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.pos).inflate(0.1));
            helper.assertTrue(loose.size() == 1 && ItemStack.matches(loose.get(0).getItem(), new ItemStack(Items.FLINT, 3)),
                    "bare hands must recover inputs without a carrier");
            loose.get(0).discard();
            f.areaHarvest(player, block, packed, before);
            if (last == 80) {
                var pending = new TierCraftScenario(helper, ModBlocks.sculk_crafting_table.get());
                pending.carryPending(player);
                pending.power(false);
                f.smithingIngredient(player, packed);
            }
        }
        helper.succeed();
    }

    private void carryPending(ServerPlayer player) {
        power(false);
        for (Direction face : Direction.values()) set(pos.relative(face), Blocks.STONE);
        ingredients(2);
        var original = grid();
        var peer = TierCraftGameTests.observer(helper);
        peer.setPos(player.getX(), player.getY(), player.getZ());
        var b = (TierCraftMenu) table.createMenu(8, peer.getInventory());
        var expected = b.getSlot(0).getItem().copy();
        helper.assertTrue(expected.is(ModItems.diamond_lattice.get()), "preview before blocked redstone");
        long rev = table.getInventoryRevision();
        power(true);
        b.broadcastChanges();
        helper.assertTrue(ItemStack.matches(b.getSlot(0).getItem(), expected) && b.getSlot(1).getItem().getCount() == 1
                && table.getInventoryRevision() == rev + 1, "second craft remains available after a single batch");
        expectGrid(original, 1);
        reload(false);
        helper.assertTrue(!b.stillValid(peer), "old preview invalid after replacement");
        b = (TierCraftMenu) table.createMenu(10, peer.getInventory());
        var menu = (TierCraftMenu) table.createMenu(4, player.getInventory());
        var result = ModItems.diamond_lattice.get();
        helper.assertTrue(menu.canTakeCraftingResult() && drops(result, pos, 1) == 0, "preview with pending output");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertTrue(player.gameMode.destroyBlock(pos) && !menu.canTakeCraftingResult(), "break expires preview");
        b.broadcastChanges();
        helper.assertTrue(!b.stillValid(peer) && b.quickMoveStack(peer, 0).isEmpty() && peer.getInventory().isEmpty()
                && b.getCarried().isEmpty(), "breaking with pending output never credits peer preview");
        var loose = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.1));
        helper.assertTrue(loose.size() == 2 && drops(result, pos, 1) == 1, "deliver pending once, never the preview");
        var packed = loose.stream().map(ItemEntity::getItem).filter(i -> !i.is(result)).findFirst().orElseThrow().copy();
        loose.forEach(ItemEntity::discard);
        place(player, packed.copy());
        set(pos.west(), Blocks.GLASS);
        expectGrid(original, 1);
        helper.assertTrue(ItemStack.matches(packed, mine(player, ModBlocks.sculk_crafting_table.get())),
                "powered relocation must not craft or deliver twice");
    }

    private void areaHarvest(ServerPlayer player, Block block, ItemStack packed, List<ItemStack> before) {
        place(player, packed.copy());
        var state = level.getBlockState(pos);
        var collected = new ArrayList<ItemStack>();
        var whitelist = new CompoundTag();
        whitelist.putBoolean("Whitelist", true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertTrue(!new AreaToolFilter(whitelist).harvest(level, player, pos, state, collected), "filtered table");
        expectGrid(before, 0);
        var filter = new AreaToolFilter(new CompoundTag());
        helper.assertTrue(filter.harvest(level, player, pos, state, collected) && level.isEmptyBlock(pos), "area harvest");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.1));
        helper.assertTrue(collected.isEmpty() && drops.size() == 1 && ItemStack.matches(packed, drops.get(0).getItem()),
                "area harvest must not duplicate, unpack or wrap a loaded table in a matter cluster");
        drops.get(0).discard();
        place(player, new ItemStack(block));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertTrue(filter.harvest(level, player, pos, level.getBlockState(pos), collected)
                && collected.size() == 1 && ItemStack.matches(collected.get(0), new ItemStack(block)), "ordinary empty table");

        boolean previous = TierCraftGameTests.setBlockDrops(level, false);
        try {
            for (boolean area : new boolean[]{false, true}) {
                place(player, packed.copy());
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                collected.clear();
                if (area) {
                    Block stale = block == ModBlocks.sculk_crafting_table.get()
                            ? ModBlocks.end_crafting_table.get() : ModBlocks.sculk_crafting_table.get();
                    helper.assertTrue(!filter.harvest(level, player, pos, stale.defaultBlockState(), collected),
                            "a stale target must not remove the grid");
                    expectGrid(before, 0);
                    helper.assertTrue(filter.harvest(level, player, pos, level.getBlockState(pos), collected), "range break");
                } else {
                    helper.assertTrue(player.gameMode.destroyBlock(pos), "ordinary break");
                }
                expectLooseInputs(before, area ? "range with block drops off" : "ordinary with block drops off");
                helper.assertTrue(area ? collected.size() == 1 && ItemStack.matches(collected.get(0), new ItemStack(block))
                        : collected.isEmpty(), "only the range collection keeps an empty table");
            }
        } finally {
            TierCraftGameTests.setBlockDrops(level, previous);
        }

        // A loot replacement can omit the carrier. Repeated loot queries must not refund twice.
        place(player, packed.copy());
        table.setHarvesting(true);
        helper.assertTrue(level.destroyBlock(pos, false, player), "remove without carrier");
        table.packDrops(List.of());
        table.packDrops(List.of());
        expectLooseInputs(before, "missing carrier");
    }

    private void expectLooseInputs(List<ItemStack> inputs, String reason) {
        var loose = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.1));
        var expected = inputs.stream().filter(s -> !s.isEmpty()).toList();
        helper.assertTrue(level.isEmptyBlock(pos) && loose.size() == expected.size()
                        && expected.stream().allMatch(s -> loose.stream().anyMatch(e -> ItemStack.matches(s, e.getItem()))),
                reason + " must return all inputs once, got " + loose.stream().map(ItemEntity::getItem).toList());
        loose.forEach(ItemEntity::discard);
    }

    private void tryCreativePlacement(ServerPlayer player, ItemStack packed) {
        player.setItemInHand(InteractionHand.MAIN_HAND, packed.copy());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        player.getAbilities().instabuild = true;
        try {
            packed.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(level.isEmptyBlock(pos) && ItemStack.matches(packed, player.getMainHandItem()),
                    "creative placement must not duplicate the grid");
        } finally {
            player.getAbilities().instabuild = false;
        }
    }

    private void smithingIngredient(ServerPlayer player, ItemStack packed) {
        place(player, new ItemStack(ModBlocks.extreme_crafting_table.get()));
        String pattern = "aaaaaaaaa" + "bccfgfccb" + "bcdhhhdcb" + "lfhijihfl" + "eghjkjhge"
                + "lfhijihfl" + "bcdhhhdcb" + "bccfgfccb" + "bleeeeelb";
        Item[] items = { ModBlocks.neutron.get().asItem(), ModItems.neutron_ingot.get(), ModItems.diamond_lattice.get(),
                ModItems.blaze_cube.get(), ModBlocks.crystal_matrix.get().asItem(), ModItems.infinity_nugget.get(),
                ModItems.infinity_ingot.get(), ModItems.neutron_gear.get(), ModItems.infinity_catalyst.get(), Items.SMITHING_TABLE,
                ModBlocks.extreme_crafting_table.get().asItem(), ModItems.crystal_matrix_ingot.get() };
        for (int i = 0; i < pattern.length(); i++) put(i, items[pattern.charAt(i) - 'a'], 1);
        var menu = (TierCraftMenu) table.createMenu(3, player.getInventory());
        helper.assertTrue(menu.canTakeCraftingResult() && menu.getSlot(0).getItem().is(ModBlocks.extreme_smithing_table.get().asItem()),
                "an empty table must still be a valid ingredient");
        var peer = TierCraftGameTests.observer(helper);
        peer.setPos(player.getX(), player.getY(), player.getZ());
        var b = (TierCraftMenu) table.createMenu(9, peer.getInventory());
        var expected = menu.getSlot(0).getItem().copy();
        helper.assertTrue(ItemStack.matches(expected, b.getSlot(0).getItem()), "peer initially sees empty-table recipe");
        // Change only the tag/components. Keep slot, item type and count identical.
        table.getInventory().setStackInSlot(40, packed.copy());
        b.broadcastChanges();
        helper.assertTrue(b.getSlot(0).getItem().isEmpty() && ItemStack.matches(b.getSlot(41).getItem(), packed), "passive packed rejection");
        table.getInventory().setStackInSlot(40, new ItemStack(ModBlocks.extreme_crafting_table.get()));
        b.broadcastFullState();
        helper.assertTrue(ItemStack.matches(expected, b.getSlot(0).getItem()), "unpacked recipe returns on full sync");
        table.getInventory().setStackInSlot(40, packed.copy());
        b.sendAllDataToRemote();
        helper.assertTrue(b.getSlot(0).getItem().isEmpty() && peer.getInventory().isEmpty(), "packed rejection in direct snapshot");
        var before = grid();
        helper.assertTrue(!menu.canTakeCraftingResult() && menu.getSlot(0).getItem().isEmpty(), "stale recipe preview");
        power(true);
        expectGrid(before, 0);
        helper.assertTrue(drops(ModBlocks.extreme_smithing_table.get().asItem(), pos, 1) == 0, "redstone consumed cargo");
    }

    private ItemStack mine(ServerPlayer player, Block block) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        var state = level.getBlockState(pos);
        helper.assertTrue(!player.isCreative() && player.hasCorrectToolForDrops(state), "need survival and a valid pickaxe");
        var live = Block.getDrops(state, level, pos, table, player, player.getMainHandItem());
        helper.assertTrue(live.size() == 1 && ItemStack.matches(live.get(0), new ItemStack(block)), "query leaked live inputs");
        helper.assertTrue(player.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "survival harvest failed");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.1));
        helper.assertTrue(drops.size() == 1, block + " must carry all inputs, got " + drops.size() + " drops " + drops.stream().map(ItemEntity::getItem).toList());
        var drop = drops.get(0);
        var stack = drop.getItem().copy();
        helper.assertTrue(stack.is(block.asItem()) && stack.getCount() == 1, "expected one table");
        drop.discard();
        return stack;
    }

    private void place(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        stack.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        table = (TierCraftTile) level.getBlockEntity(pos);
        helper.assertTrue(table != null && player.getMainHandItem().isEmpty(), "placement must consume the carrier");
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

        var peer = TierCraftGameTests.observer(helper);
        peer.setPos(player.getX(), player.getY(), player.getZ());
        helper.assertTrue(!player.getUUID().equals(peer.getUUID()), "two distinct players");
        var stale = new java.util.ArrayList<Integer>();
        for (var block : List.of(ModBlocks.sculk_crafting_table.get(), ModBlocks.nether_crafting_table.get(),
                ModBlocks.end_crafting_table.get(), ModBlocks.extreme_crafting_table.get())) {
            f.set(f.pos, Blocks.AIR);
            f = new TierCraftScenario(helper, block);
            if (!f.preview(player, peer)) stale.add(f.table.tier.size);
        }
        helper.assertTrue(stale.isEmpty(), "stale passive preview for grid widths " + stale);
        helper.succeed();
    }

    private static final class ResultChanges implements ContainerListener {
        private final List<ItemStack> changes = new java.util.ArrayList<>();

        @Override
        public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
            if (slot == 0) changes.add(stack.copy());
        }

        @Override
        public void dataChanged(AbstractContainerMenu menu, int id, int value) {}
    }

    private boolean preview(ServerPlayer player, ServerPlayer peer) {
        int mid = table.tier.size * table.tier.size / 2;
        ingredients(1);
        var center = slot(mid).copy();
        table.getInventory().setStackInSlot(mid, ItemStack.EMPTY);
        var a = (TierCraftMenu) table.createMenu(2, player.getInventory());
        var b = (TierCraftMenu) table.createMenu(3, peer.getInventory());
        set(pos.west(), table.getBlockState().getBlock());
        var adjacent = (TierCraftTile) level.getBlockEntity(pos.west());
        var neighbor = TierCraftGameTests.observer(helper);
        neighbor.setPos(player.getX() - 1, player.getY(), player.getZ());
        var other = (TierCraftMenu) adjacent.createMenu(4, neighbor.getInventory());
        var updates = new ResultChanges();
        b.addSlotListener(updates);
        helper.assertTrue(a.stillValid(player) && b.stillValid(peer) && b.getSlot(0).getItem().isEmpty(), "open on incomplete recipe");
        a.getSlot(mid + 1).set(center);
        var result = a.getSlot(0).getItem().copy();
        helper.assertTrue(!result.isEmpty(), "active preview for " + table.tier);
        // B must not click, re-open or invoke any validation before observing the broadcast.
        b.broadcastChanges();
        boolean fresh = ItemStack.matches(result, b.getSlot(0).getItem());
        var idle = b.getSlot(0).getItem();
        for (int i = 0; i < 32; i++) b.broadcastChanges();
        other.broadcastChanges();
        helper.assertTrue(idle == b.getSlot(0).getItem() && other.stillValid(neighbor) && other.getSlot(0).getItem().isEmpty()
                && other.getSlot(mid + 1).getItem().isEmpty(), "idle preview or adjacent table changed");
        a.getSlot(mid + 1).set(ItemStack.EMPTY);
        b.broadcastFullState();
        helper.assertTrue(b.getSlot(0).getItem().isEmpty(), "full sync retained a broken recipe");
        var inventory = table.getInventory();
        inventory.setStackInSlot(mid, center.copy());
        b.broadcastFullState();
        fresh &= ItemStack.matches(result, b.getSlot(0).getItem());
        a.slotsChanged(a.getSlot(1).container);
        var before = grid();
        int count = player.getInventory().countItem(result.getItem());
        a.quickMoveStack(player, 0);
        expectGrid(before, 1);
        b.broadcastChanges();
        fresh &= b.getSlot(0).getItem().isEmpty();
        helper.assertTrue(player.getInventory().countItem(result.getItem()) == count + result.getCount()
                && peer.getInventory().isEmpty() && b.getCarried().isEmpty(), "only one player collected the result");
        if (!fresh) return false;
        helper.assertTrue(updates.changes.size() == 4 && ItemStack.matches(updates.changes.get(0), result)
                && updates.changes.get(1).isEmpty() && ItemStack.matches(updates.changes.get(2), result)
                && updates.changes.get(3).isEmpty(), "observer result changes " + updates.changes);
        ingredients(1);
        b.broadcastChanges();
        slot(mid).shrink(1);
        b.broadcastChanges();
        helper.assertTrue(b.getSlot(0).getItem().isEmpty(), "in-place depletion");
        helper.assertTrue(inventory.insertItem(mid, center.copy(), false).isEmpty(), "external insertion");
        b.sendAllDataToRemote();
        helper.assertTrue(ItemStack.matches(result, b.getSlot(0).getItem()), "direct full snapshot");
        helper.assertTrue(ItemStack.matches(inventory.extractItem(mid, 1, false), center), "external extraction");
        b.broadcastChanges();
        helper.assertTrue(b.getSlot(0).getItem().isEmpty(), "external removal retained a preview");
        inventory.setStackInSlot(mid, center.copy());
        b.broadcastChanges();
        helper.assertTrue(ItemStack.matches(result, b.getSlot(0).getItem()), "restored preview");
        if (table.tier.size == 3) {
            // Shift fills matching stacks before using the first empty slot.
            for (int i : new int[]{0, 2, 6, 8}) put(i, Items.DIAMOND, i == 0 ? 63 : 64);
            b.broadcastChanges();
            var corner = slot(0);
            player.getInventory().setItem(9, new ItemStack(Items.DIAMOND));
            a.quickMoveStack(player, 10);
            b.broadcastChanges();
            helper.assertTrue(slot(0) == corner && corner.getCount() == 64 && slot(1).isEmpty()
                    && player.getInventory().getItem(9).isEmpty() && ItemStack.matches(result, b.getSlot(0).getItem()),
                    "in-place Shift merge");
            corner.shrink(1);
            player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 2));
            a.quickMoveStack(player, 10);
            b.broadcastChanges();
            helper.assertTrue(corner.getCount() == 64 && slot(1).is(Items.DIAMOND) && slot(1).getCount() == 1
                    && player.getInventory().getItem(9).isEmpty() && b.getSlot(0).getItem().isEmpty(), "partial Shift merge");
            a.quickMoveStack(player, 2);
            b.broadcastChanges();
            helper.assertTrue(ItemStack.matches(result, b.getSlot(0).getItem()), "Shift restoration");
            for (int i = 0; i < 9; i++) {
                if (i >= 6) inventory.setStackInSlot(i, ItemStack.EMPTY);
                else put(i, i % 3 == 1 ? Items.NETHER_STAR : ModItems.diamond_lattice.get(), 1);
            }
            var changed = grid();
            helper.assertTrue(b.quickMoveStack(peer, 0).isEmpty() && peer.getInventory().isEmpty()
                    && b.getSlot(0).getItem().is(ModItems.crystal_matrix_ingot.get()), "reject previous recipe before sync");
            expectGrid(changed, 0);
            for (int i = 0; i < 9; i++) inventory.setStackInSlot(i, before.get(i).copy());
            b.broadcastChanges();
            helper.assertTrue(ItemStack.matches(result, b.getSlot(0).getItem()), "passive recipe switch after rejection");
        }
        a.removed(player);
        expectGrid(before, 0);
        var block = table.getBlockState().getBlock();
        int prior = drops(result.getItem(), pos, 1);
        set(pos, Blocks.AIR);
        set(pos, block);
        helper.assertTrue(!b.stillValid(peer) && b.quickMoveStack(peer, 0).isEmpty() && peer.getInventory().isEmpty()
                && drops(result.getItem(), pos, 1) == prior, "replaced table must invalidate the original menu");
        return true;
    }
}
