package committee.nova.mods.avaritia.common.block;

import committee.nova.mods.avaritia.api.common.block.BaseBlock;
import committee.nova.mods.avaritia.init.registry.enums.ModResourceBlocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.NonNull;

/**
 * Name: Avaritia-forge / ResourceBlock
 * Author: cnlimiter
 * CreateTime: 2023/8/13 13:20
 * Description:
 */

public class ResourceBlock extends BaseBlock {
    ModResourceBlocks type;
    public ResourceBlock(ModResourceBlocks type) {
        super(MapColor.METAL, BlockSoundSets.METAL, type.hardness, type.resistance, type.lightLevel);
        this.type = type;
    }
    public ResourceBlock(ModResourceBlocks type, BlockBehaviour.Properties properties) {
        super( MapColor.METAL, BlockSoundSets.METAL, type.hardness, type.resistance, type.lightLevel);
        this.type = type;
    }

    @Override
    public float getEnchantPowerBonus(@NonNull BlockState state, @NonNull BlockGetter level, @NonNull BlockPos pos) {
        return this.type.enchantPower;
    }
}
