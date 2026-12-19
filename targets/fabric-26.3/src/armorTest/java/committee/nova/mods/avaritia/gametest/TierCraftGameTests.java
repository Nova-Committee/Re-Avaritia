package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.UUID;

public final class TierCraftGameTests {
    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_sculk(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 3);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_nether(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 5);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_end(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 7);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_extreme(GameTestHelper helper) {
        TierCraftScenario.pulse(helper, 9);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_legacy(GameTestHelper helper) {
        TierCraftScenario.legacy(helper);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_outputs(GameTestHelper helper) {
        TierCraftScenario.outputs(helper);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_obstructed(GameTestHelper helper) {
        TierCraftScenario.obstructed(helper);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_buckets(GameTestHelper helper) {
        TierCraftScenario.buckets(helper);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_bottles(GameTestHelper helper) {
        TierCraftScenario.bottles(helper);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_actions(GameTestHelper helper) {
        TierCraftScenario.actions(helper);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_manual(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "TierCraftGT");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        TierCraftScenario.manual(helper, player);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_feed(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "FeedGT");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player, cookie);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        TierCraftScenario.feed(helper, player);
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void tier_craft_carry(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "CarryGT");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player, cookie);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        TierCraftScenario.carry(helper, player);
    }

    static final boolean LEGACY_INPUT = true;

    static java.util.function.BooleanSupplier inputConnected(ServerLevel level, TierCraftTile table) {
        return () -> net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, table.getBlockPos(), Direction.UP) != null;
    }

    static int supply(ServerLevel level, TierCraftTile table, Direction side, ItemStack input, boolean simulate) {
        var storage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, table.getBlockPos(), side);
        var resource = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(input);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            if (simulate) {
                try (var nested = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openNested(tx)) {
                    storage.insert(resource, input.getCount(), nested);
                }
            }
            int count = (int) storage.insert(resource, input.getCount(), tx);
            if (simulate && table.feed.enabled() && count == 3 && input.getCount() == 5) {
                var opposite = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, table.getBlockPos(), side.getOpposite());
                try (var nested = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openNested(tx)) {
                    if (opposite.insert(resource, 1, nested) != 0) throw new AssertionError("sides must share staged changes");
                }
            }
            if (!simulate) tx.commit();
            return count;
        }
    }

    static boolean setBlockDrops(ServerLevel level, boolean enabled) {
        var rules = level.getGameRules();
        boolean previous = rules.get(GameRules.BLOCK_DROPS);
        rules.set(GameRules.BLOCK_DROPS, enabled, level.getServer());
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
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var level = helper.getLevel();
        return new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
    }
}
