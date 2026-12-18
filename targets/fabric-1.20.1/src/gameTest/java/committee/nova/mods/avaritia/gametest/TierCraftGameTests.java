package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.UUID;

public final class TierCraftGameTests {
    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_sculk(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 3);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_nether(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 5);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_end(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 7);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_extreme(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 9);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_legacy(GameTestHelper helper) {
        TierCraftScenario.legacy(helper);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_outputs(GameTestHelper helper) {
        TierCraftScenario.outputs(helper);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_obstructed(GameTestHelper helper) {
        TierCraftScenario.obstructed(helper);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_buckets(GameTestHelper helper) {
        TierCraftScenario.buckets(helper);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_bottles(GameTestHelper helper) {
        TierCraftScenario.bottles(helper);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_actions(GameTestHelper helper) {
        TierCraftScenario.actions(helper);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_manual(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "TierCraftGT");
        var player = NativeTestPlayers.get(helper.getLevel(), profile);
        TierCraftScenario.manual(helper, player);
    }

    @GameTest(template = "avaritia:portable_ui_empty")
    public static void tier_craft_carry(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "CarryGT");
        var player = NativeTestPlayers.get(helper.getLevel(), profile);
        TierCraftScenario.carry(helper, player);
    }

    static boolean setBlockDrops(ServerLevel level, boolean enabled) {
        var rule = level.getGameRules().getRule(GameRules.RULE_DOBLOCKDROPS);
        boolean previous = rule.get();
        rule.set(enabled, level.getServer());
        return previous;
    }

    static TierCraftTile roundTrip(ServerLevel level, TierCraftTile table, boolean legacy) {
        var tag = table.saveWithFullMetadata();
        if (legacy) tag.remove("RedstonePowered");
        return (TierCraftTile) BlockEntity.loadStatic(table.getBlockPos(), table.getBlockState(), tag);
    }

    static net.minecraft.server.level.ServerPlayer observer(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "ObserverGT");
        return NativeTestPlayers.get(helper.getLevel(), profile);
    }
}
