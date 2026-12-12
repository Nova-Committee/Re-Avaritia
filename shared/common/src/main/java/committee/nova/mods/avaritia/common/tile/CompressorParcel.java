package committee.nova.mods.avaritia.common.tile;

import com.mojang.serialization.Codec;
import committee.nova.mods.avaritia.common.item.resources.MatterClusterItem;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A return from one compressor ledger. It never uses ordinary cluster contents or capacity. */
public final class CompressorParcel {
    private static final String MARKER = "AvaritiaCompressorReturn";
    private static final String COUNT = "Remaining";
    private static final String KEY = "Template";

    private CompressorParcel() {}

    public static boolean marked(ItemStack stack) {
        return stack.getItem() instanceof MatterClusterItem && CompressorParcelData.read(stack).contains(MARKER);
    }

    private static CompoundTag payload(ItemStack stack) {
        if (stack.getCount() == 1 && stack.getItem() instanceof MatterClusterItem
                && CompressorParcelData.read(stack).get(MARKER) instanceof CompoundTag data) return data;
        return new CompoundTag();
    }

    public static int remaining(ItemStack stack) {
        var tag = payload(stack).get(COUNT);
        if (!(tag instanceof IntTag)) return 0;
        return Math.max(0, Codec.INT.parse(NbtOps.INSTANCE, tag).result().orElse(0));
    }

    public static ItemStack template(Level level, ItemStack stack) {
        if (!(payload(stack).get(KEY) instanceof CompoundTag tag)) return ItemStack.EMPTY;
        var key = CompressorParcelData.decode(level, tag);
        return key.getCount() == 1 && !(key.getItem() instanceof MatterClusterItem) ? key : ItemStack.EMPTY;
    }

    public static ItemStack pack(Level level, ItemStack key, int amount) {
        if (key.isEmpty() || key.getItem() instanceof MatterClusterItem || amount < 1) return ItemStack.EMPTY;
        var cluster = new ItemStack(ModItems.matter_cluster.get());
        var data = new CompoundTag();
        data.put(KEY, CompressorParcelData.encode(level, key.copyWithCount(1)));
        data.putString("Name", key.getHoverName().getString());
        data.putInt(COUNT, amount);
        var root = new CompoundTag();
        root.put(MARKER, data);
        CompressorParcelData.write(cluster, root);
        return cluster;
    }

    private static void debit(ItemStack stack, int amount) {
        if (amount <= 0) return;
        int left = remaining(stack) - amount;
        var root = CompressorParcelData.read(stack);
        var data = (CompoundTag) root.get(MARKER);
        data.putInt(COUNT, left);
        CompressorParcelData.write(stack, root);
        if (left == 0) stack.shrink(1);
    }

    public static boolean tooltip(ItemStack stack, Consumer<Component> out) {
        if (!marked(stack)) return false;
        var name = payload(stack).get("Name");
        String label = name == null ? "?" : Codec.STRING.parse(NbtOps.INSTANCE, name).result().orElse("?");
        out.accept(Component.literal(label + " × " + remaining(stack)));
        out.accept(Component.translatable("tooltip.avaritia.compressor_return.take"));
        out.accept(Component.translatable("tooltip.avaritia.compressor_return.deposit"));
        return true;
    }

    public static int unpack(Level level, Player player, ItemStack parcel) {
        if (!(level instanceof ServerLevel) || player == null || player.isSpectator()) return 0;
        int stored = remaining(parcel);
        var key = template(level, parcel);
        if (stored <= 0 || key.isEmpty()) return 0;
        int budget = Math.min(stored, Math.min(64, key.getMaxStackSize()));
        var inventory = player.getInventory();
        int moved = 0;
        // Inventory.add may destroy a creative player's remainder. Count only actual slot writes.
        for (int pass = 0; pass < 2 && moved < budget; pass++) {
            for (int i = 0; i < 36 && moved < budget; i++) {
                var current = inventory.getItem(i);
                if (pass == 0 ? current.isEmpty() || !CompressorParcelData.same(key, current) : !current.isEmpty()) continue;
                int add = Math.min(budget - moved, Math.min(64, key.getMaxStackSize()) - current.getCount());
                if (add <= 0) continue;
                inventory.setItem(i, key.copyWithCount(current.getCount() + add));
                moved += add;
            }
        }
        debit(parcel, moved);
        if (moved > 0) inventory.setChanged();
        return moved;
    }

    public static int deposit(Level level, BlockPos pos, Player player, ItemStack parcel) {
        if (!(level instanceof ServerLevel server) || player == null || player.isSpectator()
                || !server.hasChunkAt(pos) || !CompressorParcelData.allowed(server, player, pos)
                || !(server.getBlockEntity(pos) instanceof NeutronCompressorTile tile)
                || !tile.isUsableByPlayer(player) || !tile.canOpen(player)) return 0;
        int moved = tile.returnInput(template(level, parcel), remaining(parcel));
        debit(parcel, moved);
        if (moved > 0) player.getInventory().setChanged();
        return moved;
    }

    public static List<ItemStack> eject(Level level, ItemStack key, int amount) {
        int size = Math.min(64, key.getMaxStackSize());
        if (size <= 0 || amount <= 0 || key.getItem() instanceof MatterClusterItem) return List.of();
        if (amount > 64 * size) return List.of(pack(level, key, amount));
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < amount; i += size) stacks.add(key.copyWithCount(Math.min(size, amount - i)));
        return MatterClusterItem.makeClusters(stacks);
    }

    static void drop(ServerLevel level, BlockPos pos, ItemStack key, int amount) {
        if (amount <= 0 || key.isEmpty()) return;
        var drop = amount <= Math.min(64, key.getMaxStackSize()) ? key.copyWithCount(amount) : pack(level, key, amount);
        Block.popResource(level, pos, drop);
    }
}
