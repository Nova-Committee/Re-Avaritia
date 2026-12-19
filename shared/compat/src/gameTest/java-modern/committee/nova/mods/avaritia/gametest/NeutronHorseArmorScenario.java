package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

/** Exercise both native location triggers without ticking unrelated mobs or water. */
final class NeutronHorseArmorScenario {
    static void check(GameTestHelper h, EntityType<? extends Mob> type) {
        var level = h.getLevel();
        var frost = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FROST_WALKER);
        var body = EquipmentSlot.BODY;
        var ground = new BlockPos(1, 1, 1);
        var water = ground.east(2);
        var covered = ground.south(2);
        h.setBlock(ground, Blocks.STONE);
        h.setBlock(water, Blocks.WATER);
        h.setBlock(covered, Blocks.WATER);
        h.setBlock(covered.above(), Blocks.STONE);
        var horse = h.spawn(type, ground.above());
        horse.setNoAi(true);
        horse.setOnGround(true);
        var armor = new ItemStack(ModItems.neutron_horse_armor.get());
        h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(frost, armor) == 10, "innate Frost Walker must be level X");
        h.assertTrue(!frost.value().matchingSlot(body), "Frost Walker must not accept all body armor");
        horse.setItemSlot(EquipmentSlot.MAINHAND, armor.copy());
        horse.setItemSlot(body, new ItemStack(Items.DIAMOND_HORSE_ARMOR));
        EnchantmentHelper.runLocationChangedEffects(level, horse);
        h.assertTrue(h.getBlockState(water).is(Blocks.WATER), "hand or ordinary armor froze water");
        horse.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        horse.setItemSlot(body, armor);
        horse.setOnGround(false);
        EnchantmentHelper.runLocationChangedEffects(level, horse);
        h.assertTrue(h.getBlockState(water).is(Blocks.WATER), "airborne horse froze water");
        horse.setOnGround(true);
        EnchantmentHelper.runLocationChangedEffects(level, armor, horse, body);
        h.assertTrue(h.getBlockState(water).is(Blocks.FROSTED_ICE), "equipping neutron horse armor did not freeze water");
        h.setBlock(water, Blocks.WATER);
        EnchantmentHelper.runLocationChangedEffects(level, horse);
        h.assertTrue(h.getBlockState(water).is(Blocks.FROSTED_ICE), "horse movement did not freeze water");
        h.assertTrue(h.getBlockState(covered).is(Blocks.WATER), "covered water froze");
        horse.setItemSlot(body, ItemStack.EMPTY);
        EnchantmentHelper.stopLocationBasedEffects(armor, horse, body);
        h.setBlock(water, Blocks.WATER);
        EnchantmentHelper.runLocationChangedEffects(level, horse);
        h.assertTrue(h.getBlockState(water).is(Blocks.WATER), "unequipped horse froze new water");
        h.succeed();
    }
}
