package committee.nova.mods.avaritia.common.block;

import committee.nova.mods.avaritia.api.common.block.BaseBlock;
import committee.nova.mods.avaritia.init.registry.enums.ModResourceBlocks;
import net.minecraft.core.BlockPos;
//? if 1.21.1 {
/*import net.minecraft.world.level.LevelReader;
*///?} else if >=26.1.2 {
import net.minecraft.world.level.BlockGetter;
//?} else {
/*import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
*///?}
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
//? if >=1.21.11 {
import org.jspecify.annotations.NonNull;
//?}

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
    //? if 1.21.1 {
    /*public float getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
    *///?} else if >=26.1.2 {
    public float getEnchantPowerBonus(@NonNull BlockState state, @NonNull BlockGetter level, @NonNull BlockPos pos) {
    //?} else {
    /*public float getEnchantPowerBonus(@NonNull BlockState state, @NonNull LevelReader level, @NonNull BlockPos pos) {
    *///?}
        return this.type.enchantPower;
    }
}
