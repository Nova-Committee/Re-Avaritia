package committee.nova.mods.avaritia.common.item.tools.infinity;

import committee.nova.mods.avaritia.api.iface.IFilterItem;
import committee.nova.mods.avaritia.api.iface.item.ISwitchable;
import committee.nova.mods.avaritia.api.iface.item.IUndamageable;
import committee.nova.mods.avaritia.api.iface.item.ImmortalDropItem;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModRarities;
import committee.nova.mods.avaritia.init.registry.ModToolTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
//? if >=26.3 {
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
//?} else if 26.1.2 {
/*import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemInstance;
*///?} else {
/*import net.minecraft.world.item.AxeItem;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import static committee.nova.mods.avaritia.util.ToolUtils.canHarvest;
import static committee.nova.mods.avaritia.util.ToolUtils.destroyTree;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/5/15 17:11
 * Version: 1.0
 */
//? if >=26.3 {
public class InfinityAxeItem extends Item implements ISwitchable, IUndamageable, IFilterItem, ImmortalDropItem {
//?} else {
/*public class InfinityAxeItem extends AxeItem implements ISwitchable, IUndamageable, IFilterItem, ImmortalDropItem {
*///?}

    public InfinityAxeItem() {
        //? if >=26.3 {
        super(ModItems.properties()
        //?} else {
        /*super(ModToolTiers.INFINITY,0, ModToolTiers.INFINITY.speed(),
                ModItems.properties()
        *///?}
                        .rarity(ModRarities.COSMIC.getValue())
                        .stacksTo(1)
                        .fireResistant()
                        //? if >=26.3 {
                        .axe(ModToolTiers.INFINITY, 0, ModToolTiers.INFINITY.speed())
                        //?}
        );

    }

    @Override
    public boolean isFoil(@NotNull ItemStack pStack) {
        return false;
    }

    @Override
    public boolean isDamageable(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    //? if 1.21.11 {
    /*public int getEnchantmentLevel(@NonNull ItemStack stack, @NonNull Holder<Enchantment> enchantment) {
    *///?} else {
    public int getEnchantmentLevel(@NonNull ItemInstance stack, @NonNull Holder<Enchantment> enchantment) {
    //?}
        return 0;
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level pLevel, Player player, @NotNull InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            switchMode(pLevel, player, hand, "infinity_axe_range");
            return InteractionResult.SUCCESS;
        }
        return super.use(pLevel, player, hand);
    }

    @Override
    public boolean mineBlock(@NotNull ItemStack stack, @NotNull Level level, @NotNull BlockState state, @NotNull BlockPos pos, @NotNull LivingEntity miningEntity) {
        if (level instanceof ServerLevel serverLevel && isActive(stack, "infinity_axe_range") && canHarvest(state) && miningEntity instanceof ServerPlayer player) {
            destroyTree(player, serverLevel, pos, stack);
        }
        return false;
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (entity instanceof ServerPlayer livingEntity) {
            Level level = livingEntity.level();

            if (!level.isClientSide()) {
                if (livingEntity.isBlocking()) {
                    ItemStack shieldStack = livingEntity.getItemBlockingWith();
                    boolean isInfinityShield = shieldStack.is(ModItems.infinity_shield.get());

                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.EXPLOSION,
                                livingEntity.getX(),
                                livingEntity.getY() + livingEntity.getBbHeight() / 2,
                                livingEntity.getZ(),
                                1, 0.0D, 0.0D, 0.0D, 0.0D);

                        serverLevel.playSound(null, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(),
                                SoundEvents.GENERIC_EXPLODE,
                                SoundSource.BLOCKS,
                                1.0F, 1.0F);
                    }

                    // 如果是无尽盾，只产生粒子效果
                    if (isInfinityShield) {
                        return true;
                    }

                    livingEntity.stopUsingItem();

                    if (shieldStack.getDamageValue() >= shieldStack.getMaxDamage() - 1) {
                        livingEntity.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    } else {
                        shieldStack.setDamageValue(shieldStack.getMaxDamage() - 1);
                    }
                    livingEntity.getCooldowns().addCooldown(shieldStack, 1200);
                }
            }
        }
        return super.onLeftClickEntity(stack, player, entity);
    }
}
