package committee.nova.mods.avaritia.gametest;

import appeng.api.AECapabilities;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Ae2StorageGameTests {
    @GameTest(template = "portable_ui_empty")
    public static void nativeAe2Network(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "Ae2NetworkGT"));
        var variant = new ItemStack(Items.DIAMOND_PICKAXE);
        variant.set(DataComponents.CUSTOM_NAME, Component.literal("AE2 named pickaxe"));
        variant.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.UNBREAKING), 3);
        var fluid = new FluidStack(Fluids.WATER, 1);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal("AE2 named water"));
        Ae2StorageScenario.run(helper, player, pos -> level.getCapability(AECapabilities.ME_STORAGE, pos, Direction.UP),
                AEItemKey.of(variant), AEFluidKey.of(fluid), (chest, channel) -> {
                    var base = AEItemKey.of(Items.DIAMOND_PICKAXE);
                    helper.assertTrue(chest.getAvailableStacks().get(base) == 0, "the full component key stays distinct");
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
                pos -> level.getCapability(AECapabilities.ME_STORAGE, pos, Direction.UP));
    }

    private static void runSubnet(GameTestHelper helper, Ae2StorageScenario.Topology topology) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Ae2SubnetGT"));
        Ae2StorageScenario.runSubnets(helper, player, topology);
    }
}
