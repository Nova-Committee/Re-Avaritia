package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.menu.ExtremeAnvilMenu;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InfinityUpgradeRepairGameTests {
    @GameTest(template = "portable_ui_empty")
    public static void upgradeDurabilityAndAnvils(GameTestHelper helper) {
        var level = helper.getLevel();
        var collector = helper.absolutePos(new BlockPos(1, 1, 1));
        var compressor = helper.absolutePos(new BlockPos(2, 1, 1));
        level.setBlockAndUpdate(collector, ModBlocks.neutron_collector.get().defaultBlockState());
        level.setBlockAndUpdate(compressor, ModBlocks.neutron_compressor.get().defaultBlockState());
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "UpgradeRepair"));
        player.experienceLevel = 30;
        player.setShiftKeyDown(true);

        ItemStack upgrade = new ItemStack(ModItems.infinity_upgrade.get());
        helper.assertTrue(upgrade.getMaxDamage() == 16 && !upgrade.getOrCreateTag().getBoolean("Unbreakable"), "registered upgrade must have 16 normal durability");
        upgrade.setDamageValue(15);
        upgrade.getOrCreateTag().putBoolean("Unbreakable", true);
        upgrade.getOrCreateTag().putString("marker", "keep");
        player.setItemInHand(InteractionHand.OFF_HAND, upgrade);
        helper.assertTrue(use(player, InteractionHand.OFF_HAND, collector).consumesAction(), "last charge must upgrade collector");
        helper.assertTrue(level.getBlockState(collector).is(ModBlocks.dense_neutron_collector.get()), "collector must reach dense tier");
        helper.assertTrue(upgrade.getCount() == 1 && upgrade.getDamageValue() == 16 && !upgrade.getOrCreateTag().getBoolean("Unbreakable") && "keep".equals(upgrade.getOrCreateTag().getString("marker")),
                "spent upgrade must keep its count, damage and unrelated data without Unbreakable");
        helper.assertTrue(use(player, InteractionHand.OFF_HAND, compressor) == InteractionResult.FAIL, "spent upgrade must refuse another machine");
        helper.assertTrue(level.getBlockState(compressor).is(ModBlocks.neutron_compressor.get()), "exhaustion must be checked before compressor changes");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        var vanilla = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
        ItemStack partiallyRepaired = repair(helper, player, vanilla, upgrade, 1, 12, 0);
        var extreme = new ExtremeAnvilMenu(2, player.getInventory(), ContainerLevelAccess.NULL);
        ItemStack fullyRepaired = repair(helper, player, extreme, partiallyRepaired, 6, 0, 3);
        helper.assertTrue("keep".equals(fullyRepaired.getOrCreateTag().getString("marker")), "repair must preserve the unrelated data");
        assertRepairEdges(helper, vanilla, fullyRepaired);
        assertRepairEdges(helper, extreme, fullyRepaired);

        ItemStack damaged = fullyRepaired.copy();
        damaged.setDamageValue(2);
        repair(helper, player, vanilla, damaged, 5, 0, 4);
        repair(helper, player, extreme, damaged, 5, 0, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, fullyRepaired);
        helper.assertTrue(use(player, InteractionHand.MAIN_HAND, compressor).consumesAction(), "a repaired upgrade must work in the main hand");
        helper.assertTrue(fullyRepaired.getDamageValue() == 1 && level.getBlockState(compressor).is(ModBlocks.dense_neutron_compressor.get()),
                "repaired upgrade must spend a charge and upgrade the compressor");
        helper.succeed();
    }

    private static InteractionResult use(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        ItemStack item = player.getItemInHand(hand);
        return item.getItem().useOn(new UseOnContext(player, hand, hit));
    }

    private static ItemStack repair(GameTestHelper helper, ServerPlayer player, AnvilMenu menu,
                                    ItemStack item, int fuel, int expectedDamage, int expectedFuel) {
        menu.getSlot(0).set(item.copy());
        menu.getSlot(1).set(new ItemStack(ModItems.star_fuel.get(), fuel));
        ItemStack preview = menu.getSlot(2).getItem();
        helper.assertTrue(preview.is(ModItems.infinity_upgrade.get()) && preview.getDamageValue() == expectedDamage,
                "repair preview must show the correct damage");
        helper.assertTrue(menu.getSlot(1).getItem().getCount() == fuel && menu.getSlot(0).getItem().getDamageValue() == item.getDamageValue(),
                "preview must leave both inputs unchanged");
        menu.clicked(2, 0, ClickType.PICKUP, player);
        ItemStack taken = menu.getCarried();
        helper.assertTrue(taken.is(ModItems.infinity_upgrade.get()) && taken.getDamageValue() == expectedDamage,
                "taking the result must deliver the repaired upgrade");
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().getCount() == expectedFuel,
                "taking the result must consume only the fuel needed for the repair");
        menu.setCarried(ItemStack.EMPTY);
        menu.getSlot(1).set(ItemStack.EMPTY);
        return taken;
    }

    private static void assertRepairEdges(GameTestHelper helper, AnvilMenu menu, ItemStack full) {
        menu.getSlot(0).set(full.copy());
        menu.getSlot(1).set(new ItemStack(ModItems.star_fuel.get(), 4));
        helper.assertTrue(menu.getSlot(2).getItem().isEmpty() && menu.getSlot(1).getItem().getCount() == 4,
                "full upgrade must not produce a repair result or spend fuel");
        ItemStack damaged = full.copy();
        damaged.setDamageValue(4);
        menu.getSlot(0).set(damaged);
        menu.getSlot(1).set(new ItemStack(Items.STICK));
        helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), "wrong material must not repair the upgrade");
        menu.getSlot(0).set(ItemStack.EMPTY);
        menu.getSlot(1).set(ItemStack.EMPTY);
    }
}
