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
    @SuppressWarnings("unchecked")
    private static List<ItemStack> getDrops(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        try {
            var method = Block.class.getMethod("getDrops", BlockState.class, ServerLevel.class, BlockPos.class,
                    net.minecraft.world.level.block.entity.BlockEntity.class, net.minecraft.world.entity.Entity.class,
                    ItemStack.class);
            return (List<ItemStack>) method.invoke(null, state, level, pos, null, player, ItemStack.EMPTY);
        } catch (ReflectiveOperationException ignored) {
            try {
                var method = Block.class.getMethod("getDrops", BlockState.class, ServerLevel.class, BlockPos.class,
                        net.minecraft.world.level.block.entity.BlockEntity.class);
                return (List<ItemStack>) method.invoke(null, state, level, pos, null);
            } catch (ReflectiveOperationException legacy) {
                return List.of();
            }
        }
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
