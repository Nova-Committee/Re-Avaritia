package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Map;
import java.util.function.Consumer;

@EventBusSubscriber(modid = "avaritia_gametest")
public final class TierCraftGameTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("tier_craft_sculk", h -> TierCraftScenario.pulse(h, 3)),
            Map.entry("tier_craft_nether", h -> TierCraftScenario.pulse(h, 5)),
            Map.entry("tier_craft_end", h -> TierCraftScenario.pulse(h, 7)),
            Map.entry("tier_craft_extreme", h -> TierCraftScenario.pulse(h, 9)),
            Map.entry("tier_craft_legacy", TierCraftScenario::legacy),
            Map.entry("tier_craft_outputs", TierCraftScenario::outputs),
            Map.entry("tier_craft_obstructed", TierCraftScenario::obstructed),
            Map.entry("tier_craft_buckets", TierCraftScenario::buckets),
            Map.entry("tier_craft_bottles", TierCraftScenario::bottles),
            Map.entry("tier_craft_actions", TierCraftScenario::actions),
            Map.entry("tier_craft_manual", h -> TierCraftScenario.manual(h, GameTestPlayers.create(h, "TierCraftGT"))),
            Map.entry("tier_craft_feed", h -> TierCraftScenario.feed(h, GameTestPlayers.create(h, "FeedGT"))),
            Map.entry("tier_craft_carry", h -> TierCraftScenario.carry(h, GameTestPlayers.create(h, "CarryGT"))));

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        TESTS.forEach((name, function) -> event.register(Registries.TEST_FUNCTION, Const.rl(name), () -> function));
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Const.rl("tier_craft"), new TestEnvironmentDefinition.AllOf(java.util.List.of()));
        for (var name : TESTS.keySet()) {
            var id = Const.rl(name);
            var function = ResourceKey.<Consumer<GameTestHelper>>create(Registries.TEST_FUNCTION, id);
            event.registerTest(id, new FunctionGameTestInstance(function,
                    new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 100, 0, true)));
        }
    }

    static final boolean LEGACY_INPUT = false;

    static java.util.function.BooleanSupplier inputConnected(ServerLevel level, TierCraftTile table) {
        var cache = net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(
                net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, level, table.getBlockPos(), Direction.UP);
        return () -> cache.getCapability() != null;
    }

    static int supply(ServerLevel level, TierCraftTile table, Direction side, ItemStack input, boolean simulate) {
        var handler = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, table.getBlockPos(), side);
        if (!table.feed.enabled()) {
            if (handler != null) throw new AssertionError("disabled table exposes an input");
            return 0;
        }
        var resource = net.neoforged.neoforge.transfer.item.ItemResource.of(input);
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            if (simulate) {
                try (var nested = net.neoforged.neoforge.transfer.transaction.Transaction.open(tx)) {
                    handler.insert(resource, input.getCount(), nested);
                }
            }
            int count = handler.insert(resource, input.getCount(), tx);
            if (simulate && table.feed.enabled() && count == 3 && input.getCount() == 5) {
                var opposite = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, table.getBlockPos(), side.getOpposite());
                try (var nested = net.neoforged.neoforge.transfer.transaction.Transaction.open(tx)) {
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
        return GameTestPlayers.create(helper, "ObserverGT");
    }
}
