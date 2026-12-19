package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.enums.ModCraftTier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TierCraftGameTests {
    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_sculk(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 3);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_nether(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 5);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_end(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 7);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_extreme(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 9);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_legacy(GameTestHelper helper) {
        TierCraftScenario.legacy(helper);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_outputs(GameTestHelper helper) {
        TierCraftScenario.outputs(helper);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_obstructed(GameTestHelper helper) {
        TierCraftScenario.obstructed(helper);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_buckets(GameTestHelper helper) {
        TierCraftScenario.buckets(helper);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_bottles(GameTestHelper helper) {
        TierCraftScenario.bottles(helper);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_actions(GameTestHelper helper) {
        TierCraftScenario.actions(helper);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_manual(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "TierCraftGT");
        var player = FakePlayerFactory.get(helper.getLevel(), profile);
        TierCraftScenario.manual(helper, player);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_feed(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "FeedGT");
        var player = FakePlayerFactory.get(helper.getLevel(), profile);
        TierCraftScenario.feed(helper, player);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_carry(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "CarryGT");
        var player = FakePlayerFactory.get(helper.getLevel(), profile);
        TierCraftScenario.carry(helper, player);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_sculk_mining(GameTestHelper helper) {
        checkMining(helper, ModBlocks.sculk_crafting_table.get(), ModCraftTier.SCULK);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_nether_mining(GameTestHelper helper) {
        checkMining(helper, ModBlocks.nether_crafting_table.get(), ModCraftTier.NETHER);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_end_mining(GameTestHelper helper) {
        checkMining(helper, ModBlocks.end_crafting_table.get(), ModCraftTier.END);
    }

    @GameTest(template = "portable_ui_empty")
    public static void tier_craft_extreme_mining(GameTestHelper helper) {
        checkMining(helper, ModBlocks.extreme_crafting_table.get(), ModCraftTier.EXTREME);
    }

    private static void checkMining(GameTestHelper helper, Block block, ModCraftTier tier) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "TableMiner"));
        player.setOnGround(true);
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        float resistance = block.getExplosionResistance();
        int light = state.getLightEmission(level, pos);
        boolean sound = state.getSoundType(level, pos, player) == tier.sound;
        boolean metal = state.getMapColor(level, pos) == MapColor.METAL;
        boolean bare = state.canHarvestBlock(level, pos, player);
        float progress = state.getDestroyProgress(player, level, pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
        boolean wood = state.canHarvestBlock(level, pos, player);
        helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && wood && light == 15,
                tier + " wooden pickaxe=" + wood + ", light=" + light);
        helper.assertTrue(hardness == tier.hardness && resistance == tier.resistance && sound && metal
                        && state.requiresCorrectToolForDrops() && !bare && progress > 0 && progress < 1,
                tier + " hardness=" + hardness + ", resistance=" + resistance + ", sound=" + sound
                        + ", metal=" + metal + ", bare harvest=" + bare + ", progress=" + progress);

        // The tool gates the table drop. Only a break without a carrier spills the grid.
        for (var tool : new ItemStack[]{ItemStack.EMPTY, new ItemStack(Items.DIAMOND_PICKAXE)}) {
            level.setBlockAndUpdate(pos, state);
            var table = (TierCraftTile) level.getBlockEntity(pos);
            table.getInventory().setStackInSlot(0, new ItemStack(Items.FLINT, 3));
            player.setItemInHand(InteractionHand.MAIN_HAND, tool);
            helper.assertTrue(player.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), tier + " break failed");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.1));
            int tables = 0, flint = 0;
            for (var entity : drops) {
                var stack = entity.getItem();
                if (stack.is(block.asItem())) tables += stack.getCount();
                else if (stack.is(Items.FLINT)) flint += stack.getCount();
                else helper.fail("Unexpected drop " + stack);
                entity.discard();
            }
            helper.assertTrue(tables == (tool.isEmpty() ? 0 : 1) && flint == (tool.isEmpty() ? 3 : 0),
                    tier + " tool=" + tool + ", tables=" + tables + ", flint=" + flint);
        }
        helper.succeed();
    }

    static final boolean LEGACY_INPUT = false;

    static java.util.function.BooleanSupplier inputConnected(ServerLevel level, TierCraftTile table) {
        var cache = net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(
                net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, level, table.getBlockPos(), Direction.UP);
        return () -> cache.getCapability() != null;
    }

    static int supply(ServerLevel level, TierCraftTile table, Direction side, ItemStack input, boolean simulate) {
        var handler = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, table.getBlockPos(), side);
        if (!table.feed.enabled()) {
            if (handler != null) throw new AssertionError("disabled table exposes an input");
            return 0;
        }
        return input.getCount() - net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(handler, input, simulate).getCount();
    }

    static boolean setBlockDrops(ServerLevel level, boolean enabled) {
        var rule = level.getGameRules().getRule(GameRules.RULE_DOBLOCKDROPS);
        boolean previous = rule.get();
        rule.set(enabled, level.getServer());
        return previous;
    }

    static TierCraftTile roundTrip(ServerLevel level, TierCraftTile table,
                                   java.util.function.Consumer<net.minecraft.nbt.CompoundTag> edit) {
        var tag = table.saveWithFullMetadata(level.registryAccess());
        edit.accept(tag);
        return (TierCraftTile) BlockEntity.loadStatic(table.getBlockPos(), table.getBlockState(), tag, level.registryAccess());
    }

    static ServerPlayer observer(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "ObserverGT");
        return FakePlayerFactory.get(helper.getLevel(), profile);
    }
}
