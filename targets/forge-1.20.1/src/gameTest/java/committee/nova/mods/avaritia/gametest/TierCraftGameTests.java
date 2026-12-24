package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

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
    public static void tier_craft_catalyst(GameTestHelper helper) {
        CatalystRemainderChecks.check(helper);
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

    static final boolean LEGACY_INPUT = true;

    static java.util.function.BooleanSupplier inputConnected(ServerLevel level, TierCraftTile table) {
        return () -> table.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent();
    }

    static int supply(ServerLevel level, TierCraftTile table, Direction side, ItemStack input, boolean simulate) {
        var handler = table.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, side).orElseThrow(AssertionError::new);
        if (handler.getSlots() != table.feed.slots() + (table.feed.enabled() ? 1 : 0)) {
            throw new AssertionError("unexpected public slot count " + handler.getSlots());
        }
        return input.getCount() - net.minecraftforge.items.ItemHandlerHelper.insertItem(handler, input, simulate).getCount();
    }

    static boolean setBlockDrops(ServerLevel level, boolean enabled) {
        var rule = level.getGameRules().getRule(GameRules.RULE_DOBLOCKDROPS);
        boolean previous = rule.get();
        rule.set(enabled, level.getServer());
        return previous;
    }

    static TierCraftTile roundTrip(ServerLevel level, TierCraftTile table,
                                   java.util.function.Consumer<net.minecraft.nbt.CompoundTag> edit) {
        var tag = table.saveWithFullMetadata();
        edit.accept(tag);
        return (TierCraftTile) BlockEntity.loadStatic(table.getBlockPos(), table.getBlockState(), tag);
    }

    static net.minecraft.server.level.ServerPlayer observer(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "ObserverGT");
        return FakePlayerFactory.get(helper.getLevel(), profile);
    }
}
