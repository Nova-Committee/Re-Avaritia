package committee.nova.mods.avaritia.common.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class CompressorParcelData {
    static CompoundTag read(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().copy() : new CompoundTag();
    }

    static void write(ItemStack stack, CompoundTag tag) {
        stack.setTag(tag);
    }

    static CompoundTag encode(Level level, ItemStack key) {
        return key.save(new CompoundTag());
    }

    static ItemStack decode(Level level, CompoundTag tag) {
        return ItemStack.of(tag);
    }

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameTags(a, b);
    }

    static boolean allowed(ServerLevel level, Player player, BlockPos pos) {
        return player.mayInteract(level, pos);
    }
}
