package committee.nova.mods.avaritia.common.item.misc;

import committee.nova.mods.avaritia.common.item.resources.ResourceItem;
import committee.nova.mods.avaritia.common.tile.NeutronCollectorTile;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModRarities;
import committee.nova.mods.avaritia.init.registry.enums.CollectorTier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;


/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2025/3/25 19:21
 * @Description:
 */
public class InfinityUpgradeItem extends ResourceItem {
    public InfinityUpgradeItem() {
        super(ModRarities.LEGEND.getValue(), true,
                new Properties()
                        .durability(16)

                );
    }

    @Override
    public boolean isFoil(@NotNull ItemStack pStack) {
        return false;
    }

    @Override
    public boolean isValidRepairItem(@NotNull ItemStack pStack, @NotNull ItemStack pRepairCandidate) {
        return pRepairCandidate.is(ModItems.star_fuel.get());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (!level.isClientSide) {
            normalizeStack(stack);
        }
    }

    static void normalizeStack(ItemStack stack) {
        if (stack.has(DataComponents.UNBREAKABLE)) {
            stack.remove(DataComponents.UNBREAKABLE);
        }
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext pContext) {
        var level = pContext.getLevel();
        var blockpos = pContext.getClickedPos();
        var blockstate = level.getBlockState(blockpos);
        var tile = pContext.getLevel().getBlockEntity(pContext.getClickedPos());
        var player = pContext.getPlayer();
        var itemInHand = pContext.getItemInHand();
        if (tile instanceof TierCraftTile table && player != null && player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) {
                if (!table.feed.unlock(pContext)) return InteractionResult.FAIL;
                level.playSound(serverPlayer, blockpos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer && player.isCrouching()
                && (tile instanceof NeutronCollectorTile || tile instanceof NeutronCompressorTile)) {
            normalizeStack(itemInHand);
            if (itemInHand.getDamageValue() >= itemInHand.getMaxDamage()) {
                return InteractionResult.FAIL;
            }
        }
        if (tile instanceof NeutronCompressorTile compressorTile && player instanceof ServerPlayer serverPlayer && serverPlayer.isCrouching()) {
            switch (compressorTile.getTier()) {
                case DEFAULT -> {
                    if (!compressorTile.upgradeTo(ModBlocks.dense_neutron_compressor.get().withPropertiesOf(blockstate))) return InteractionResult.FAIL;
                    level.playSound(serverPlayer, blockpos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS);
                    itemInHand.setDamageValue(Math.min(itemInHand.getDamageValue() + 1, itemInHand.getMaxDamage()));
                    return InteractionResult.SUCCESS;
                }
                case DENSE -> {
                    if (!compressorTile.upgradeTo(ModBlocks.denser_neutron_compressor.get().withPropertiesOf(blockstate))) return InteractionResult.FAIL;
                    level.playSound(serverPlayer, blockpos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS);
                    itemInHand.setDamageValue(Math.min(itemInHand.getDamageValue() + 1, itemInHand.getMaxDamage()));
                    return InteractionResult.SUCCESS;
                }
                case DENSER -> {
                    if (!compressorTile.upgradeTo(ModBlocks.densest_neutron_compressor.get().withPropertiesOf(blockstate))) return InteractionResult.FAIL;
                    level.playSound(serverPlayer, blockpos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS);
                    itemInHand.setDamageValue(Math.min(itemInHand.getDamageValue() + 1, itemInHand.getMaxDamage()));
                    return InteractionResult.SUCCESS;
                }
                default -> {
                    return InteractionResult.PASS;
                }
            }
        }else if (tile instanceof NeutronCollectorTile collectorTile && player instanceof ServerPlayer serverPlayer && serverPlayer.isCrouching()) {
            switch (collectorTile.getTier()) {
                case DEFAULT -> {
                    collectorTile.setTier(CollectorTier.DENSE);
                    level.setBlockAndUpdate(blockpos, ModBlocks.dense_neutron_collector.get().withPropertiesOf(blockstate));
                    level.playSound(serverPlayer, blockpos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS);
                    collectorTile.setSideConfiguration(collectorTile.getSideConfiguration());
                    itemInHand.setDamageValue(Math.min(itemInHand.getDamageValue() + 1, itemInHand.getMaxDamage()));
                    return InteractionResult.SUCCESS;
                }
                case DENSE -> {
                    collectorTile.setTier(CollectorTier.DENSER);
                    level.setBlockAndUpdate(blockpos, ModBlocks.denser_neutron_collector.get().withPropertiesOf(blockstate));
                    level.playSound(serverPlayer, blockpos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS);
                    collectorTile.setSideConfiguration(collectorTile.getSideConfiguration());
                    itemInHand.setDamageValue(Math.min(itemInHand.getDamageValue() + 1, itemInHand.getMaxDamage()));
                    return InteractionResult.SUCCESS;
                }
                case DENSER -> {
                    collectorTile.setTier(CollectorTier.DENSEST);
                    level.setBlockAndUpdate(blockpos, ModBlocks.densest_neutron_collector.get().withPropertiesOf(blockstate));
                    level.playSound(serverPlayer, blockpos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS);
                    collectorTile.setSideConfiguration(collectorTile.getSideConfiguration());
                    itemInHand.setDamageValue(Math.min(itemInHand.getDamageValue() + 1, itemInHand.getMaxDamage()));
                    return InteractionResult.SUCCESS;
                }
                default -> {
                    return InteractionResult.PASS;
                }
            }
        } else {
            return super.useOn(pContext);
        }
    }

}
