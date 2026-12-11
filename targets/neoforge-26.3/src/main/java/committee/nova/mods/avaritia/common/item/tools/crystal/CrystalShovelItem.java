package committee.nova.mods.avaritia.common.item.tools.crystal;

import committee.nova.mods.avaritia.init.registry.ModItems;

import committee.nova.mods.avaritia.api.iface.ITooltip;
import committee.nova.mods.avaritia.init.registry.ModRarities;
import committee.nova.mods.avaritia.init.registry.ModToolTiers;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;


/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/3/31 10:25
 * Version: 1.0
 */
public class CrystalShovelItem extends Item implements ITooltip {
    public CrystalShovelItem() {
        super(ModItems.properties()
                        .rarity(ModRarities.EPIC)
                        .stacksTo(1)
                        .fireResistant()
                        .shovel(ModToolTiers.CRYSTAL, 0, ModToolTiers.CRYSTAL.speed())
        );
    }

    @Override
    public boolean hasDescTooltip() {
        return true;
    }

    @Override
    public boolean isFoil(@NotNull ItemStack pStack) {
        return false;
    }

    @Override
    public void inventoryTick(@NotNull ItemStack pStack, @NotNull ServerLevel pLevel, @NotNull Entity pEntity, EquipmentSlot pSlot) {
        super.inventoryTick(pStack, pLevel, pEntity, pSlot);
        if (pEntity instanceof Player player && pSlot == EquipmentSlot.MAINHAND && player.getMainHandItem() == pStack) {
            applyPassiveEffects(player);
        }
    }
    public static void applyPassiveEffects(Player player) {
        refreshEffect(player, MobEffects.HASTE);
        refreshEffect(player, MobEffects.SPEED);
        if (player.hasEffect(MobEffects.SLOWNESS)) {
            player.removeEffect(MobEffects.SLOWNESS);
        }
        if (player.hasEffect(MobEffects.MINING_FATIGUE)) {
            player.removeEffect(MobEffects.MINING_FATIGUE);
        }
    }

    private static void refreshEffect(Player player, Holder<MobEffect> effect) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || (current.getDuration() >= 0 && current.getDuration() <= 45
                && (current.getAmplifier() < 2 || current.getAmplifier() == 2 && current.getDuration() <= 25))) {
            player.addEffect(new MobEffectInstance(effect, 45, 2, false, true));
        }
    }

}
