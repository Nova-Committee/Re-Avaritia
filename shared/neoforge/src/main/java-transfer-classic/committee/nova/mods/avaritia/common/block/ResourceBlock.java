package committee.nova.mods.avaritia.common.block;

import committee.nova.mods.avaritia.api.common.block.BaseBlock;
import committee.nova.mods.avaritia.init.registry.enums.ModResourceBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
//? if 1.21.11 {
/*import net.minecraft.world.level.LevelReader;
*///?}
import net.minecraft.world.level.block.SoundType;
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
        super(MapColor.METAL, SoundType.METAL, type.hardness, type.resistance, type.lightLevel);
        this.type = type;
    }
    public ResourceBlock(ModResourceBlocks type, BlockBehaviour.Properties properties) {
        super( MapColor.METAL, SoundType.METAL, type.hardness, type.resistance, type.lightLevel);
        this.type = type;
    }

    @Override
    //? if 26.1.2 {
    public float getEnchantPowerBonus(@NonNull BlockState state, @NonNull BlockGetter level, @NonNull BlockPos pos) {
    //?} else {
    /*public float getEnchantPowerBonus(@NonNull BlockState state, @NonNull LevelReader level, @NonNull BlockPos pos) {
    *///?}
        return this.type.enchantPower;
    }
}
