package committee.nova.mods.avaritia.util;

import committee.nova.mods.avaritia.common.net.ItemFilterTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.List;

/** Applies a held tool's filter to secondary blocks and their range drops. */
public final class AreaToolFilter {
    private final CompoundTag entries;
    private final boolean whitelist;

    public AreaToolFilter(CompoundTag entries) {
        this.entries = entries;
        this.whitelist = ItemFilterTags.isWhitelist(entries);
    }

    /** Drops are collected only after the server successfully changes the block. */
    private static List<ItemStack> getDrops(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        // 所有目标的 Block.getDrops 都提供六参重载（1.20.1 起），直接调用可避免反射在
        // Fabric 1.20.1 发行包中因方法名被重映射为 intermediary 而查找失败。
        return Block.getDrops(state, level, pos, level.getBlockEntity(pos), player, player.getMainHandItem());
    }

    public boolean harvest(ServerLevel level, Player player, BlockPos pos, BlockState state,
                           Collection<ItemStack> collected) {
        Item blockItem = state.getBlock().asItem();
        boolean blockListed = contains(blockItem);
        if (!whitelist && blockListed) {
            return false;
        }

        List<ItemStack> drops = getDrops(state, level, pos, player);
        if (drops.isEmpty()) {
            String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
            // Some blocks have an item with the same ID despite producing no loot without a tool.
            if (blockItem != Items.AIR && blockId.equals(id(blockItem))) {
                drops = List.of(new ItemStack(blockItem));
            }
        }
        if (!allowsBlock(blockListed, drops.stream().map(stack -> id(stack.getItem())).toList())
                || !level.destroyBlock(pos, false, player)) {
            return false;
        }

        for (ItemStack drop : drops) {
            if (collectsDrop(blockListed, id(drop.getItem()))) {
                collected.add(drop);
            } else {
                Block.popResource(level, pos, drop);
            }
        }
        return true;
    }

    boolean allowsBlock(boolean blockListed, List<String> dropIds) {
        if (blockListed) {
            return whitelist;
        }
        if (dropIds.isEmpty()) {
            return !whitelist;
        }
        return dropIds.stream().anyMatch(id -> collectsDrop(false, id));
    }

    boolean collectsDrop(boolean blockListed, String dropId) {
        return whitelist && blockListed || whitelist == entries.contains(dropId);
    }

    private boolean contains(Item item) {
        return entries.contains(id(item));
    }

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
