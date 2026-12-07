package committee.nova.mods.avaritia.common.item.misc;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.network.NetworkHooks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class InfinityUpgradeItemTest {
    private Player player;
    private Abilities abilities;
    private ItemStack stack;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        try (var ignored = mockStatic(NetworkHooks.class)) {
            Bootstrap.bootStrap();
        }
    }

    @BeforeEach
    void makeStackAndPlayer() {
        player = mock(Player.class);
        abilities = new Abilities();
        when(player.getAbilities()).thenReturn(abilities);
        stack = new ItemStack(Items.FLINT_AND_STEEL);
    }

    @Test
    void chargesEachTierAndKeepsTheExhaustedStack() {
        int limit = stack.getMaxDamage();
        stack.setDamageValue(limit - 6);

        InfinityUpgradeItem.damageUpgrade(stack, 1, player);
        assertEquals(limit - 5, stack.getDamageValue());
        InfinityUpgradeItem.damageUpgrade(stack, 1, player);
        assertEquals(limit - 4, stack.getDamageValue());
        InfinityUpgradeItem.damageUpgrade(stack, 4, player);

        assertEquals(1, stack.getCount());
        assertEquals(limit, stack.getDamageValue());
    }

    @Test
    void lastUpgradeClampsDamageWhenItsCostExceedsRemainingDurability() {
        stack.setDamageValue(stack.getMaxDamage() - 1);

        InfinityUpgradeItem.damageUpgrade(stack, 4, player);

        assertEquals(1, stack.getCount());
        assertEquals(stack.getMaxDamage(), stack.getDamageValue());
    }

    @Test
    void normalizesOverflowAndRemovesOnlyTheUnbreakableFlag() {
        stack.setDamageValue(stack.getMaxDamage() + 3);
        stack.getOrCreateTag().putBoolean("Unbreakable", true);
        stack.getOrCreateTag().putString("marker", "keep");

        InfinityUpgradeItem.normalizeStack(stack);

        assertFalse(stack.getOrCreateTag().contains("Unbreakable"));
        assertEquals("keep", stack.getOrCreateTag().getString("marker"));
        assertEquals(stack.getMaxDamage(), stack.getDamageValue());
        assertEquals(1, stack.getCount());
    }

    @Test
    void creativePlayerKeepsTheStackAndItsDamage() {
        abilities.instabuild = true;
        int damage = stack.getMaxDamage() - 1;
        stack.setDamageValue(damage);

        InfinityUpgradeItem.damageUpgrade(stack, 4, player);

        assertEquals(1, stack.getCount());
        assertEquals(damage, stack.getDamageValue());
    }

    @Test
    void unbreakingRollsForEachPointBeforeClamping() {
        RandomSource random = mock(RandomSource.class);
        when(player.getRandom()).thenReturn(random);
        when(random.nextInt(4)).thenReturn(1, 1, 1, 0);
        stack.enchant(Enchantments.UNBREAKING, 3);
        stack.setDamageValue(stack.getMaxDamage() - 1);

        InfinityUpgradeItem.damageUpgrade(stack, 4, player);

        assertEquals(stack.getMaxDamage(), stack.getDamageValue());
        assertEquals(1, stack.getCount());
    }
}
