package committee.nova.mods.avaritia.common.item.misc;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
        when(player.level()).thenReturn(mock(Level.class));
        when(player.getAbilities()).thenReturn(abilities);
        when(player.getRandom()).thenReturn(RandomSource.create());
        stack = new ItemStack(Items.FLINT_AND_STEEL);
    }

    @Test
    void chargesEachTierAndBreaksAtTheLimitInTheMainHand() {
        int limit = stack.getMaxDamage();
        stack.setDamageValue(limit - 6);

        InfinityUpgradeItem.damageUpgrade(stack, 1, player, InteractionHand.MAIN_HAND);
        assertEquals(limit - 5, stack.getDamageValue());
        InfinityUpgradeItem.damageUpgrade(stack, 1, player, InteractionHand.MAIN_HAND);
        assertEquals(limit - 4, stack.getDamageValue());
        verify(player, never()).broadcastBreakEvent(any(InteractionHand.class));

        InfinityUpgradeItem.damageUpgrade(stack, 4, player, InteractionHand.MAIN_HAND);
        assertTrue(stack.isEmpty());
        verify(player).broadcastBreakEvent(InteractionHand.MAIN_HAND);
    }

    @Test
    void breaksInsteadOfLeavingNegativeDurabilityAndReportsTheOffHand() {
        stack.setDamageValue(stack.getMaxDamage() - 1);

        InfinityUpgradeItem.damageUpgrade(stack, 4, player, InteractionHand.OFF_HAND);

        assertTrue(stack.isEmpty());
        verify(player).broadcastBreakEvent(InteractionHand.OFF_HAND);
    }

    @Test
    void removesAlreadyExhaustedLegacyStackEvenWithUnbreaking() {
        RandomSource random = mock(RandomSource.class);
        when(player.getRandom()).thenReturn(random);
        when(random.nextInt(4)).thenReturn(1);
        stack.setDamageValue(stack.getMaxDamage() + 3);
        stack.enchant(Enchantments.UNBREAKING, 3);

        InfinityUpgradeItem.damageUpgrade(stack, 4, player, InteractionHand.OFF_HAND);

        assertTrue(stack.isEmpty());
        verify(player).broadcastBreakEvent(InteractionHand.OFF_HAND);
    }

    @Test
    void creativePlayerKeepsTheStackAndItsDamage() {
        abilities.instabuild = true;
        int damage = stack.getMaxDamage() - 1;
        stack.setDamageValue(damage);

        InfinityUpgradeItem.damageUpgrade(stack, 4, player, InteractionHand.MAIN_HAND);

        assertEquals(1, stack.getCount());
        assertEquals(damage, stack.getDamageValue());
        verify(player, never()).broadcastBreakEvent(any(InteractionHand.class));
    }
}
