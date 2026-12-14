package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.item.tools.infinity.InfinitySwordItem;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.init.registry.ModDamageTypes;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.util.InfinityDamageUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.function.Consumer;

/** Real lifecycle fixtures; a loaded Jonn must drop its actual trophy, not a simulated substitute. */
@EventBusSubscriber(modid = "avaritia_gametest")
public final class DeathLootGameTests {
    private static final String[] TESTS = {"ordinary_player_kill", "infinity_player_kill", "finite_infinity_sword_kill",
            "canceled_death_notifies_once", "canceled_incoming_notifies_once"};

    private DeathLootGameTests() {
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        for (int index = 0; index < TESTS.length; index++) {
            final int scenario = index;
            event.register(Registries.TEST_FUNCTION, Const.rl("death_loot_" + TESTS[index]),
                    () -> helper -> checkDeath(helper, scenario != 0, scenario != 2, scenario == 3, scenario == 4));
        }
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition> environment = event.registerEnvironment(
                Const.rl("death_loot"), new TestEnvironmentDefinition.AllOf(java.util.List.of()));
        for (String name : TESTS) {
            Identifier id = Const.rl("death_loot_" + name);
            ResourceKey<Consumer<GameTestHelper>> function = ResourceKey.create(Registries.TEST_FUNCTION, id);
            event.registerTest(id, new FunctionGameTestInstance(function,
                    new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 40, 0, true)));
        }
    }

    // The 1x1x1 templates are at least six blocks apart. Give each a disjoint five-block
    // loot area in its own chunk, including the cow's width and the two-block query margin.
    private static int lootOffset(int coordinate) {
        int local = Math.floorMod(coordinate, 16);
        int center = local < 5 ? 2 : local < 11 ? 7 : 13;
        return center - local;
    }

    private static void checkDeath(GameTestHelper helper, boolean infinity, boolean endless, boolean cancelDeath, boolean cancelIncoming) {
        var origin = helper.absolutePos(BlockPos.ZERO);
        // Keep the query above drops from the preceding row of death tests.
        var site = origin.offset(lootOffset(origin.getX()), 9, lootOffset(origin.getZ()));
        var level = helper.getLevel();
        helper.assertTrue(level.isPositionEntityTicking(site), "loot area must be entity-ticking before spawning");
        var player = GameTestPlayers.create(helper, "LootProbe");
        player.setPos(site.getX() + 0.5D, site.getY(), site.getZ() + 1.5D);
        var victim = helper.spawn(EntityType.COW, site.subtract(origin));
        try {
            helper.assertTrue(victim.blockPosition().equals(site) && level.getEntity(victim.getUUID()) == victim,
                    "cow must be tracked at the selected site before damage");
            helper.assertTrue(level.noCollision(player) && level.noCollision(victim), "loot fixture must be unobstructed");
            var lootArea = victim.getBoundingBox().inflate(2.0D);
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, lootArea).isEmpty(),
                    "loot area must be empty before damage");
            victim.setNoAi(true);
            checkKill(helper, player, victim, lootArea, infinity, endless, cancelDeath, cancelIncoming);
        } finally {
            victim.discard();
        }
        helper.succeed();
    }

    private static void checkKill(GameTestHelper helper, ServerPlayer player, LivingEntity victim, AABB lootArea,
                                  boolean infinity, boolean endless, boolean cancelDeath, boolean cancelIncoming) {
        var source = infinity ? player.damageSources().source(ModDamageTypes.INFINITY, victim, player)
                : player.damageSources().playerAttack(player);
        int[] deaths = {0};
        int[] drops = {0};
        // Keep the live collections so later drop listeners can finish adding their items.
        var events = new ArrayList<LivingDropsEvent>();
        var diamonds = new ArrayList<ItemEntity>();
        // A drops listener can hand back an existing entity, even after moving it into the empty area.
        var freshDrops = Collections.newSetFromMap(new IdentityHashMap<ItemEntity, Boolean>());
        Consumer<EntityJoinLevelEvent> joinListener = event -> {
            if (event.getLevel() != helper.getLevel() || event.loadedFromDisk()
                    || !(event.getEntity() instanceof ItemEntity item) || item.isAddedToLevel()
                    || !lootArea.intersects(item.getBoundingBox())) {
                return;
            }
            if (events.stream().flatMap(dropsEvent -> dropsEvent.getDrops().stream()).anyMatch(drop -> drop == item)) {
                freshDrops.add(item);
            }
        };
        Consumer<LivingDeathEvent> deathListener = event -> {
            if (event.getEntity() == victim) {
                deaths[0]++;
                helper.assertTrue(event.getSource().getEntity() == player,
                        "death source must retain the exact ServerPlayer killer");
                if (cancelDeath) {
                    event.setCanceled(true);
                    victim.setHealth(victim.getMaxHealth());
                }
            }
        };
        Consumer<LivingDropsEvent> dropListener = event -> {
            if (event.getEntity() == victim) {
                drops[0]++;
                events.add(event);
                helper.assertTrue(event.isRecentlyHit(), "forced kill must retain player loot attribution");
                var diamond = new ItemEntity(helper.getLevel(), victim.getX(), victim.getY(), victim.getZ(),
                        new ItemStack(Items.DIAMOND));
                diamonds.add(diamond);
                event.getDrops().add(diamond);
            }
        };
        Consumer<LivingIncomingDamageEvent> incomingListener = event -> {
            if (cancelIncoming && event.getEntity() == victim) {
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, deathListener);
        NeoForge.EVENT_BUS.addListener(dropListener);
        NeoForge.EVENT_BUS.addListener(incomingListener);
        NeoForge.EVENT_BUS.addListener(joinListener);
        boolean previous = ModConfig.isSwordAttackEndless.get();
        try {
            ModConfig.isSwordAttackEndless.set(endless);
            if (infinity) {
                if (endless) {
                    InfinityDamageUtils.forceKill(helper.getLevel(), victim, source);
                } else {
                    var sword = (InfinitySwordItem) ModItems.infinity_sword.get();
                    sword.onLeftClickEntity(new ItemStack(sword), player, victim);
                }
            } else {
                victim.hurtServer(helper.getLevel(), source, 100.0F);
            }
            helper.assertTrue(victim.dead && victim.getHealth() == 0.0F, "victim must enter terminal death state");
            helper.assertTrue(deaths[0] == 1, "death hook must fire exactly once");
            helper.assertTrue(drops[0] == 1, "death loot hook must fire exactly once");
            helper.assertTrue(countItem(helper, victim, Items.DIAMOND) == 1,
                    "third-party LivingDrops additions must reach the world exactly once");
            helper.assertTrue(countItem(helper, victim, Items.BEEF) > 0,
                    "vanilla mob loot must remain present alongside third-party drops");
            if (ModList.get().isLoaded("trophymanager") && !cancelDeath) {
                int trophies = helper.getLevel().getEntitiesOfClass(ItemEntity.class, victim.getBoundingBox().inflate(2.0D),
                        item -> BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString()
                                .equals("trophymanager:trophy")).stream().mapToInt(item -> item.getItem().getCount()).sum();
                helper.assertTrue(trophies == 1,
                        "real Jonn trophy must drop exactly once; use General dropChanceMobs/Boss=1, allowFakePlayer=true");
            }
            var expected = new ArrayList<>(events.getFirst().getDrops());
            helper.assertTrue(expected.contains(diamonds.getFirst()), "the added diamond must remain in this cow's drops");
            checkItems(helper, victim, expected);
            helper.assertTrue(freshDrops.containsAll(expected), "this cow's drops must be newly added entities");
            // Repeating a terminal attack must not duplicate death or loot callbacks.
            InfinityDamageUtils.forceKill(helper.getLevel(), victim, source);
            helper.assertTrue(deaths[0] == 1 && drops[0] == 1, "terminal targets must not emit repeated hooks");
            checkItems(helper, victim, expected);
        } finally {
            ModConfig.isSwordAttackEndless.set(previous);
            NeoForge.EVENT_BUS.unregister(deathListener);
            NeoForge.EVENT_BUS.unregister(dropListener);
            NeoForge.EVENT_BUS.unregister(incomingListener);
            NeoForge.EVENT_BUS.unregister(joinListener);
            discardItems(helper, freshDrops);
            discardItems(helper, diamonds);
        }
    }

    private static void checkItems(GameTestHelper helper, LivingEntity victim, Collection<ItemEntity> expected) {
        var level = helper.getLevel();
        var actual = level.getEntitiesOfClass(ItemEntity.class, victim.getBoundingBox().inflate(2.0D));
        helper.assertTrue(actual.size() == expected.size() && expected.stream().allMatch(item ->
                        level.getEntity(item.getUUID()) == item && actual.contains(item)),
                "world drops must match this cow's drop event exactly");
    }

    private static void discardItems(GameTestHelper helper, Collection<ItemEntity> items) {
        for (var item : items) {
            if (helper.getLevel().getEntity(item.getUUID()) == item) {
                item.discard();
            }
        }
    }

    private static int countItem(GameTestHelper helper, LivingEntity victim, net.minecraft.world.item.Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, victim.getBoundingBox().inflate(2.0D),
                entity -> entity.getItem().is(item)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }
}
