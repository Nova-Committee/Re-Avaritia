package committee.nova.mods.avaritia.api.iface;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
//? if fabric {
/*import net.minecraft.util.ARGB;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 物品/方块染色接口
 */
public interface IColored {
    default int getColor(int index) {
        return -1;
    }

    default int getColor(ItemStack stack, int index) {
        return this.getColor(index);
    }

    record ItemBlockColors(int index) implements ItemTintSource {
        public static final MapCodec<ItemBlockColors> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.optionalFieldOf("index", 0).forGetter(ItemBlockColors::index)
        ).apply(instance, ItemBlockColors::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            Block block = Block.byItem(stack.getItem());
            //? if fabric {
            /*// 26.3 物品 tint 直接写入顶点色，必须与 vanilla tint source 一样保持不透明 ARGB。
            return block instanceof IColored colored ? ARGB.opaque(colored.getColor(stack, this.index)) : -1;
            *///?} else {
            return block instanceof IColored colored ? colored.getColor(stack, this.index) : -1;
            //?}
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return CODEC;
        }
    }

    record ItemColors(int index) implements ItemTintSource {
        public static final MapCodec<ItemColors> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.optionalFieldOf("index", 0).forGetter(ItemColors::index)
        ).apply(instance, ItemColors::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            //? if fabric {
            /*return stack.getItem() instanceof IColored colored ? ARGB.opaque(colored.getColor(stack, this.index)) : -1;
            *///?} else {
            return stack.getItem() instanceof IColored colored ? colored.getColor(stack, this.index) : -1;
            //?}
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return CODEC;
        }
    }

    class BlockColors implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return ((IColored) state.getBlock()).getColor(0);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return ((IColored) state.getBlock()).getColor(0);
        }
    }
}
