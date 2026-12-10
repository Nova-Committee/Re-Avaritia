package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.entity.ImmortalItemEntity;
import committee.nova.mods.avaritia.common.item.tools.crystal.CrystalShovelItem;
import committee.nova.mods.avaritia.common.menu.InfinityClockMenu;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.net.C2SSetTimePacket;
import committee.nova.mods.avaritia.common.net.ClientPacketProxy;
import committee.nova.mods.avaritia.common.net.NbtDataPack;
import committee.nova.mods.avaritia.common.net.channel.C2SChannelActionPack;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.Channel;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.init.handler.AbilityHandler;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.ToolUtils;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "avaritia_gametest", bus = EventBusSubscriber.Bus.MOD)
public final class Issue451GameTests {
    private static final String TEMPLATE = "portable_ui_empty";

    private static final Component BATTERY_NAME = Component.literal("Issue 451 test battery");
    private static final EnergyStorage BATTERY = new EnergyStorage(400);

    private Issue451GameTests() {
    }

    @SubscribeEvent
    public static void registerTestBattery(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, unused) -> BATTERY_NAME.equals(stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) ? BATTERY : null,
                Items.PRISMARINE_SHARD);
    }

    @GameTest(template = TEMPLATE)
    public static void channelEnergyActionsChargeTheCarriedItem(GameTestHelper helper) {
        var location = new BlockPos(2, 2, 2);
        helper.setBlock(location, ModBlocks.tesseract.get());
        var position = helper.absolutePos(location);
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ChannelEnergyGT"));
        player.moveTo(position.getX() + 0.5, position.getY(), position.getZ() + 0.5, 0, 0);
        var manager = ServerChannelManager.getInstance();
        manager.tryAddChannel(player, "FE regression", false);
        var channel = manager.getChannel(player.getUUID(), 0);
        var tile = (TesseractTile) helper.getLevel().getBlockEntity(position);
        tile.setChannelOwner(player.getUUID());
        tile.setChannelId(0);
        var menu = new TesseractMenu(1, player, tile, -1);
        player.containerMenu = menu;
        var carried = new ItemStack(Items.PRISMARINE_SHARD);
        carried.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, BATTERY_NAME);
        menu.setCarried(carried);
        var handler = new C2SChannelActionPack.Handler();
        var context = payloadContext(player, PacketFlow.SERVERBOUND);
        try {
            channel.addEnergy(100);
            handler.handle(new C2SChannelActionPack(1, StorageUtils.Action.LEFT_CLICK_DUMMY_SLOT,
                    "energy", "blackholestorage:forge_energy"), context);
            helper.assertTrue(BATTERY.getEnergyStored() == 0 && channel.getFEAmount() == 100,
                    "the historical namespace must never charge the item");
            handler.handle(new C2SChannelActionPack(1, StorageUtils.Action.LEFT_CLICK_DUMMY_SLOT,
                    "energy", Channel.FORGE_ENERGY_ID), context);
            helper.assertTrue(BATTERY.getEnergyStored() == 100 && channel.getFEAmount() == 0,
                    "clicking the native FE row charges the item and debits the channel once");
            channel.addEnergy(300);
            handler.handle(new C2SChannelActionPack(1, StorageUtils.Action.LEFT_SHIFT_DUMMY_SLOT,
                    "energy", Channel.FORGE_ENERGY_ID), context);
            helper.assertTrue(BATTERY.getEnergyStored() == 400 && channel.getFEAmount() == 0,
                    "shift-clicking the native FE row uses the same channel key");
        } finally {
            menu.setCarried(ItemStack.EMPTY);
            player.containerMenu = player.inventoryMenu;
            channel.removeListener(player, menu);
            channel.removeEnergy((long) channel.getFEAmount());
            manager.tryRemoveChannel(player.getUUID(), 0);
            BATTERY.extractEnergy(400, false);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rejectsTimeWithoutOpenMenuOrOutsideDay(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "ClockTest"), ClientInformation.createDefault());
        var context = payloadContext(player, PacketFlow.SERVERBOUND);
        var handler = new C2SSetTimePacket.Handler();
        long originalTime = level.getDayTime();
        player.getInventory().setItem(0, new ItemStack(ModItems.infinity_clock.get()));
        handler.handle(new C2SSetTimePacket(1234), context);
        helper.assertTrue(!InfinityClockMenu.canSetTime(player, 1234) && level.getDayTime() == originalTime,
                "a clock in inventory alone must not authorize changing time");
        player.containerMenu = new InfinityClockMenu(1, player.getInventory());
        helper.assertTrue(InfinityClockMenu.canSetTime(player, 0) && InfinityClockMenu.canSetTime(player, 23999),
                "the active menu authorizes exactly the valid day interval");
        handler.handle(new C2SSetTimePacket(-1), context);
        handler.handle(new C2SSetTimePacket(24000), context);
        helper.assertTrue(level.getDayTime() == originalTime, "out-of-range packets must preserve time");
        player.getInventory().setItem(0, ItemStack.EMPTY);
        helper.assertTrue(!InfinityClockMenu.canSetTime(player, 1234), "a stale menu must lose authorization");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nbtFlowUsesOnlyTheIntendedRecipient(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "NbtRouteTest"), ClientInformation.createDefault());
        var oldReceiver = ClientPacketProxy.screenData;
        AtomicReference<CompoundTag> screen = new AtomicReference<>();
        var tag = new CompoundTag();
        tag.putString("marker", "round trip");
        try {
            ClientPacketProxy.screenData = screen::set;
            var handler = new NbtDataPack.Handler();
            var packet = new NbtDataPack(tag);
            var menu = new TestReceiverMenu();
            player.containerMenu = menu;
            handler.handle(packet, payloadContext(player, PacketFlow.SERVERBOUND));
            helper.assertTrue(tag.equals(menu.received) && screen.get() == null,
                    "serverbound data goes to the open server menu and never reaches the client proxy");
            menu.received = null;
            handler.handle(packet, payloadContext(player, PacketFlow.CLIENTBOUND));
            helper.assertTrue(tag.equals(screen.get()) && menu.received == null,
                    "clientbound data reaches only the client proxy");
        } finally {
            ClientPacketProxy.screenData = oldReceiver;
        }
        helper.succeed();
    }

    private static final class TestReceiverMenu extends net.minecraft.world.inventory.AbstractContainerMenu
            implements committee.nova.mods.avaritia.api.iface.IDataReceiver {
        private CompoundTag received;

        private TestReceiverMenu() {
            super(null, 1);
        }

        @Override
        public void receive(CompoundTag tag) {
            received = tag;
        }

        @Override
        public boolean stillValid(net.minecraft.world.entity.player.Player player) {
            return true;
        }

        @Override
        public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) {
            return ItemStack.EMPTY;
        }
    }

    private static IPayloadContext payloadContext(ServerPlayer player, PacketFlow flow) {
        return (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(), new Class<?>[]{IPayloadContext.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "player" -> player;
                    case "flow" -> flow;
                    case "enqueueWork" -> {
                        ((Runnable) args[0]).run();
                        yield CompletableFuture.completedFuture(null);
                    }
                    default -> throw new AssertionError(method);
                });
    }

    @GameTest(template = TEMPLATE)
    public static void bootModifierStaysCleanAndPotionEffectsSurvive(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var speed = new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 3);
        player.addEffect(speed);
        CrystalShovelItem.applyPassiveEffects(player);
        var haste = player.getEffect(MobEffects.DIG_SPEED);
        helper.assertTrue(player.getEffect(MobEffects.MOVEMENT_SPEED) == speed && speed.getDuration() == 600,
                "the shovel must preserve stronger, longer external speed");
        helper.assertTrue(haste != null && haste.getDuration() == 45, "the shovel grants finite haste");
        CrystalShovelItem.applyPassiveEffects(player);
        helper.assertTrue(player.getEffect(MobEffects.DIG_SPEED) == haste && haste.getDuration() == 45,
                "the same native effect is retained above the refresh threshold");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.infinity_boots.get()));
        var step = player.getAttribute(Attributes.STEP_HEIGHT);
        AbilityHandler.updateAbilities(new PlayerTickEvent.Post(player));
        var modifier = step.getModifier(Const.rl("avaritia_boots"));
        helper.assertTrue(modifier != null && modifier.amount() > 0, "wearing boots adds the step-height bonus");
        player.getAttributes().getAttributesToSync().clear();
        AbilityHandler.updateAbilities(new PlayerTickEvent.Post(player));
        helper.assertTrue(!player.getAttributes().getAttributesToSync().contains(step) && step.getModifier(modifier.id()) == modifier,
                "a steady equipped tick must leave the attribute clean");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        AbilityHandler.updateAbilities(new PlayerTickEvent.Post(player));
        helper.assertTrue(step.getModifier(modifier.id()) == null, "unequipping removes only the boot modifier");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nativeEnchantmentsAreStableAcrossConcurrentReaders(GameTestHelper helper) {
        var lookup = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var sharpness = lookup.getOrThrow(Enchantments.SHARPNESS);
        var sword = new ItemStack(ModItems.infinity_sword.get());
        var results = IntStream.range(0, 64).parallel().mapToObj(i -> sword.copy().getAllEnchantments(lookup)).toList();
        var expected = results.getFirst();
        helper.assertTrue(!expected.isEmpty() && results.stream().allMatch(result -> result == expected),
                "concurrent native lookups must receive the same immutable innate enchants");
        sword.enchant(sharpness, 2);
        helper.assertTrue(sword.getAllEnchantments(lookup).getLevel(sharpness) >= 2,
                "an unrelated enchantment must survive innate merging");
        helper.assertTrue(new ItemStack(Items.STICK).getAllEnchantments(lookup).isEmpty(), "ordinary items retain vanilla enchantments");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void singularityRecipeRejectsSparseAndDuplicateGrids(GameTestHelper helper) {
        var listener = committee.nova.mods.avaritia.core.singularity.SingularityReloadListener.INSTANCE;
        var templates = listener.getAllSingularities().values().stream()
                .filter(singularity -> singularity.getIngredient() != net.minecraft.world.item.crafting.Ingredient.EMPTY)
                .map(committee.nova.mods.avaritia.util.SingularityUtils::getItemForSingularity).toList();
        helper.assertTrue(templates.size() > 1 && templates.size() <= 81, "expected at least two native singularities");
        var input = net.minecraft.core.NonNullList.withSize(81, ItemStack.EMPTY);
        var recipe = new committee.nova.mods.avaritia.common.crafting.recipe.EternalSingularityCraftRecipe(net.minecraft.core.NonNullList.create(), 1);
        var tier = committee.nova.mods.avaritia.init.registry.enums.ModCraftTier.EXTREME.ordinal();
        helper.assertTrue(!recipe.matches(committee.nova.mods.avaritia.api.common.crafting.TierInput.of(9, 9, input, tier), helper.getLevel()),
                "an empty grid fails the native recipe");
        for (int i = 0; i < templates.size(); i++) input.set(i, templates.get(i));
        helper.assertTrue(recipe.matches(committee.nova.mods.avaritia.api.common.crafting.TierInput.of(9, 9, input, tier), helper.getLevel()),
                "one of each native singularity still matches");
        input.set(1, input.getFirst().copy());
        helper.assertTrue(!recipe.matches(committee.nova.mods.avaritia.api.common.crafting.TierInput.of(9, 9, input, tier), helper.getLevel()),
                "matching count alone does not make a duplicate singularity valid");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void craftingInventoryRevisionChangesOnMutation(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, committee.nova.mods.avaritia.init.registry.ModBlocks.extreme_crafting_table.get());
        var tile = (committee.nova.mods.avaritia.common.tile.TierCraftTile) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        long version = tile.getInventoryRevision();
        tile.getInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
        helper.assertTrue(tile.getInventoryRevision() != version, "Jade's cached result must lose its revision on slot mutation");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void miningRequiresActualTagIntersection(GameTestHelper helper) {
        var stone = Blocks.STONE.defaultBlockState();
        helper.assertTrue(ToolUtils.canUseTool(stone, Set.of(BlockTags.MINEABLE_WITH_PICKAXE)), "a shared tag authorizes mining");
        helper.assertTrue(!ToolUtils.canUseTool(stone, Set.of(BlockTags.MINEABLE_WITH_AXE)), "disjoint tags must deny mining");
        helper.assertTrue(!ToolUtils.canUseTool(stone, Set.of()), "an empty accepted set authorizes nothing");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void harvestCombinesEveryMatureCropIntoOneCluster(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos origin = new BlockPos(3, 2, 3);
        for (int offset = -1; offset <= 1; offset++) {
            BlockPos pos = origin.offset(offset, 0, 0);
            helper.setBlock(pos.below(), Blocks.SOUL_SAND);
            helper.setBlock(pos, Blocks.NETHER_WART.defaultBlockState().setValue(net.minecraft.world.level.block.NetherWartBlock.AGE, 3));
        }
        ToolUtils.rangeHarvest(helper.getLevel(), player, new ItemStack(ModItems.infinity_hoe.get()),
                helper.absolutePos(origin), 1, 0);
        var clusters = player.getInventory().items.stream().filter(stack -> stack.is(ModItems.matter_cluster.get())).toList();
        helper.assertTrue(clusters.size() == 1, "three harvested crops must be packed together");
        helper.assertTrue(committee.nova.mods.avaritia.common.item.resources.MatterClusterItem.getClusterSize(clusters.getFirst()) >= 6,
                "the single cluster must include the drops from all three crops");
        for (int offset = -1; offset <= 1; offset++) {
            helper.assertTrue(helper.getBlockState(origin.offset(offset, 0, 0)).getValue(net.minecraft.world.level.block.NetherWartBlock.AGE) == 0,
                    "harvesting must reset each plant");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bucketMigratesLegacyFluidsOnceAndKeepsForeignData(GameTestHelper helper) {
        var bucket = new ItemStack(ModItems.infinity_bucket.get());
        var tag = new CompoundTag();
        tag.putString("other_mod", "preserve");
        var data = net.minecraft.world.item.component.CustomData.of(tag);
        var key = net.minecraft.core.component.DataComponents.CUSTOM_DATA;
        bucket.set(key, data);
        committee.nova.mods.avaritia.common.item.misc.InfinityBucketItem.migrateLegacyFluids(bucket, helper.getLevel().registryAccess());
        helper.assertTrue(bucket.get(key) == data, "unrelated custom data stays in place");
        var oldFluid = new CompoundTag();
        oldFluid.putString("Id", "minecraft:water");
        oldFluid.putInt("Amount", 1000);
        var oldFluids = new net.minecraft.nbt.ListTag();
        oldFluids.add(oldFluid);
        tag.put("Fluids", oldFluids);
        bucket.set(key, net.minecraft.world.item.component.CustomData.of(tag));
        var fluidsKey = committee.nova.mods.avaritia.init.registry.ModDataComponents.INFINITY_BUCKET_FLUIDS.get();
        committee.nova.mods.avaritia.common.item.misc.InfinityBucketItem.migrateLegacyFluids(bucket, helper.getLevel().registryAccess());
        var migrated = bucket.get(fluidsKey);
        var remaining = bucket.get(key);
        helper.assertTrue(migrated != null && remaining.contains("other_mod") && !remaining.contains("Fluids"),
                "a legacy fluid entry migrates without deleting third-party data");
        committee.nova.mods.avaritia.common.item.misc.InfinityBucketItem.migrateLegacyFluids(bucket, helper.getLevel().registryAccess());
        helper.assertTrue(bucket.get(fluidsKey) == migrated && bucket.get(key) == remaining, "migrated data is left alone");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void directDropConvertsExactlyOnceWithoutLosingComponents(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var stack = new ItemStack(ModItems.infinity_sword.get());
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("451 retained name"));
        var original = new ItemEntity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, stack);
        original.setNeverPickUp();
        helper.assertTrue(level.addFreshEntity(original), "the producer must receive a successful spawn result");
        helper.runAfterDelay(2, () -> {
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3),
                    item -> ItemStack.isSameItemSameComponents(item.getItem(), stack));
            helper.assertTrue(original.isRemoved() && drops.size() == 1 && drops.getFirst() instanceof ImmortalItemEntity,
                    "the original and replacement must never coexist after conversion");
            helper.assertTrue(drops.getFirst().getItem().getCount() == 1 && drops.getFirst().hasPickUpDelay(),
                    "conversion must preserve count, custom name and pickup delay");
            drops.getFirst().discard();
            helper.succeed();
        });
    }
}
