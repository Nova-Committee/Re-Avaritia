package committee.nova.mods.avaritia.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.capabilities.Capabilities;
import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Ae2StorageGameTests {
    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2Network(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "Ae2NetworkGT"));
        var variant = new ItemStack(Items.DIAMOND_PICKAXE);
        variant.setHoverName(Component.literal("AE2 named pickaxe"));
        variant.enchant(Enchantments.UNBREAKING, 3);
        var fluidTag = new CompoundTag();
        fluidTag.putString("identity", "named water");
        Ae2StorageScenario.run(helper, player,
                pos -> level.getBlockEntity(pos).getCapability(Capabilities.STORAGE, Direction.UP).orElseThrow(AssertionError::new),
                AEItemKey.of(variant), AEFluidKey.of(new FluidStack(Fluids.WATER, 1, fluidTag)), (chest, channel) -> {
                    var first = itemWithCaps(variant, 14);
                    var second = itemWithCaps(variant, 27);
                    var source = IActionSource.empty();
                    var bare = AEItemKey.of(Items.DIAMOND_PICKAXE);
                    var actual = AEItemKey.of(new ItemStack(Items.DIAMOND_PICKAXE));
                    helper.assertTrue(!bare.equals(actual) && AEItemKey.of(bare.toStack()).equals(actual),
                            "building a stack normalizes a bare tool to Damage:0");
                    helper.assertTrue(chest.insert(bare, 11, Actionable.SIMULATE, source) == 0
                                    && chest.insert(bare, 11, Actionable.MODULATE, source) == 0
                                    && chest.getAvailableStacks().get(bare) == 0 && chest.getAvailableStacks().get(actual) == 0,
                            "a bare tool must not create stock under another AE2 key");
                    helper.assertTrue(chest.insert(actual, 13, Actionable.SIMULATE, source) == 13
                                    && chest.insert(actual, 13, Actionable.MODULATE, source) == 13
                                    && chest.getAvailableStacks().get(actual) == 13 && chest.getAvailableStacks().get(bare) == 0,
                            "a default tool keeps its real key and exact amount");
                    helper.assertTrue(chest.extract(bare, 7, Actionable.SIMULATE, source) == 0
                                    && chest.extract(bare, 7, Actionable.MODULATE, source) == 0
                                    && chest.getAvailableStacks().get(actual) == 13
                                    && chest.extract(actual, 13, Actionable.SIMULATE, source) == 13
                                    && chest.extract(actual, 13, Actionable.MODULATE, source) == 13
                                    && chest.getAvailableStacks().get(actual) == 0,
                            "only the listed tool key can quote and debit the real stock");
                    helper.assertTrue(!first.equals(second), "ForgeCaps produces distinct AE keys");
                    for (var key : new AEItemKey[]{first, second}) {
                        helper.assertTrue(chest.insert(key, 1, Actionable.MODULATE, source) == 0
                                        && chest.extract(key, 1, Actionable.MODULATE, source) == 0
                                        && channel.insert(key, 1, Actionable.MODULATE, source) == 0
                                        && channel.extract(key, 1, Actionable.MODULATE, source) == 0,
                                "a capability-tagged key cannot alias the legacy persisted item");
                    }
                    helper.assertTrue(chest.getAvailableStacks().get(AEItemKey.of(variant)) == 3,
                            "unsupported capability data does not change the ordinary named item");
                });
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2Subnet(GameTestHelper helper) {
        runSubnet(helper, Ae2StorageScenario.Topology.SAME_SUBNET);
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2TwoSubnets(GameTestHelper helper) {
        runSubnet(helper, Ae2StorageScenario.Topology.DISTINCT_CHANNELS);
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2NestedSubnet(GameTestHelper helper) {
        runSubnet(helper, Ae2StorageScenario.Topology.NESTED);
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2SharedChannelSubnets(GameTestHelper helper) {
        runSubnet(helper, Ae2StorageScenario.Topology.SHARED_CHANNEL);
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2PartitionedSubnet(GameTestHelper helper) {
        runSubnet(helper, Ae2StorageScenario.Topology.PARTITIONS);
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2RejectedSubnetBus(GameTestHelper helper) {
        runSubnet(helper, Ae2StorageScenario.Topology.REJECTED);
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2CyclicSubnets(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "Ae2CycleGT"));
        Ae2StorageScenario.runCycle(helper, player,
                pos -> level.getBlockEntity(pos).getCapability(Capabilities.STORAGE, Direction.UP).orElseThrow(AssertionError::new));
    }

    private static void runSubnet(GameTestHelper helper, Ae2StorageScenario.Topology topology) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Ae2SubnetGT"));
        Ae2StorageScenario.runSubnets(helper, player, topology);
    }

    private static AEItemKey itemWithCaps(ItemStack variant, int amount) {
        var item = AEItemKey.of(variant).toTag();
        var capabilities = new CompoundTag();
        capabilities.putInt("avaritia_gametest:charge", amount);
        item.put("caps", capabilities);
        return AEItemKey.fromTag(item);
    }

    @GameTest(template = "portable_ui_empty")
    public static void nativeOptionalInvalidatesOnSwitchAndDeletion(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "Ae2HandleGT"));
        var owner = player.getUUID();
        var manager = ServerChannelManager.getInstance();
        manager.tryAddChannel(player, "first", false);
        manager.tryAddChannel(player, "second", false);
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.tesseract.get());
        var tile = (TesseractTile) level.getBlockEntity(helper.absolutePos(pos));
        tile.setChannel(owner, 0);
        var old = tile.getCapability(Capabilities.STORAGE, Direction.NORTH);
        tile.setChannel(owner, 0);
        helper.assertTrue(old.isPresent(), "reselecting the same binding preserves the optional");
        tile.setChannel(owner, 1);
        helper.assertTrue(!old.isPresent(), "changing the binding invalidates the held optional");
        var next = tile.getCapability(Capabilities.STORAGE, Direction.NORTH);
        tile.setChannel(null, -1);
        helper.assertTrue(!next.isPresent(), "unbinding invalidates the held optional");
        tile.setChannel(owner, 0);
        var deleted = tile.getCapability(Capabilities.STORAGE, Direction.NORTH);
        manager.tryRemoveChannel(owner, 0);
        helper.assertTrue(!deleted.isPresent(), "deleting the bound channel invalidates the optional immediately");
        var view = tile.getCapability(Capabilities.STORAGE, Direction.NORTH).orElseThrow(AssertionError::new);
        helper.assertTrue(view.insert(AEItemKey.of(Items.GOLD_INGOT), 1, Actionable.MODULATE, IActionSource.empty()) == 0,
                "the unbound native view cannot write to a channel");
        manager.tryRemoveChannel(owner, 1);
        helper.succeed();
    }
}
