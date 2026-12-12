package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
import committee.nova.mods.avaritia.common.block.compressor.NeutronCompressorBlock;
import committee.nova.mods.avaritia.common.item.resources.MatterClusterItem;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** One machine owns one queue. Slot 1 is its ordinary, player-accessible first stack. */
public final class CompressorInput {
    private static final int SCAN_LIMIT = 256;
    private final NeutronCompressorTile tile;
    private final BiPredicate<ItemStack, ItemStack> same;
    private final int[] cursor = new int[Direction.values().length];
    private Reserve reserve = Reserve.EMPTY;
    private boolean pulling;
    private boolean upgrading;

    public record Reserve(ItemStack key, int amount) {
        private static final Reserve EMPTY = new Reserve(ItemStack.EMPTY, 0);
    }

    CompressorInput(NeutronCompressorTile tile, BiPredicate<ItemStack, ItemStack> same) {
        this.tile = tile;
        this.same = same;
    }

    boolean upgrade(ServerLevel server, BlockState next, Consumer<NeutronCompressorTile> restore) {
        var pos = tile.getBlockPos();
        if (tile.isRemoved() || upgrading || pulling || server.getBlockEntity(pos) != tile
                || !(next.getBlock() instanceof NeutronCompressorBlock)) return false;
        upgrading = true;
        try {
            if (!server.setBlockAndUpdate(pos, next)) return false;
            if (!(server.getBlockEntity(pos) instanceof NeutronCompressorTile replacement)) {
                upgrading = false;
                dropContents();
                return false;
            }
            if (replacement == tile) {
                tile.updateTier(next);
            } else {
                restore.accept(replacement);
                tile.clearAfterRemoval();
            }
            replacement.setSideConfiguration(replacement.getSideConfiguration());
            return true;
        } finally {
            upgrading = false;
        }
    }

    void dropContents() {
        if (upgrading || !(tile.getLevel() instanceof ServerLevel server)) return;
        var output = tile.getInventory().getStackInSlot(0).copy();
        var input = key().copyWithCount(1);
        int pending = count();
        int credited = tile.getMaterialCount();
        var material = tile.getMaterialStack();
        tile.clearAfterRemoval();
        // Their sum can exceed Integer.MAX_VALUE. Do not merge the two ledgers.
        CompressorParcel.drop(server, tile.getBlockPos(), input, pending);
        CompressorParcel.drop(server, tile.getBlockPos(), material, credited);
        Block.popResource(server, tile.getBlockPos(), output);
    }

    public int limit() {
        return switch (tile.getTier()) {
            case DEFAULT -> 64;
            case DENSE -> 512;
            case DENSER -> 4096;
            case DENSEST -> Integer.MAX_VALUE;
        };
    }

    private ItemStack front() {
        return tile.getInventory().getStackInSlot(1);
    }

    public ItemStack key() {
        return reserve.amount > 0 ? reserve.key : front();
    }

    public int count() {
        return Math.toIntExact((long) front().getCount() + reserve.amount);
    }

    public Reserve snapshot() {
        return reserve;
    }

    public void restore(Reserve state) {
        reserve = state;
    }

    void load(ItemStack stack, int amount) {
        var visible = front();
        // Invalid extra data must not reinterpret a real stack or overflow the menu counter.
        boolean valid = amount > 0 && stack.getCount() == 1 && !(stack.getItem() instanceof MatterClusterItem)
                && (visible.isEmpty() || same.test(stack, visible))
                && (long) visible.getCount() + amount <= Integer.MAX_VALUE;
        reserve = valid ? new Reserve(stack.copyWithCount(1), amount) : Reserve.EMPTY;
        // Older wrappers could persist oversized integer counts. Normalize before a menu can see one.
        if (!visible.isEmpty() && visible.getCount() > stackSize(visible)) {
            int excess = visible.getCount() - stackSize(visible);
            stage(visible, excess);
            visible.shrink(excess);
        }
    }

    private int stackSize(ItemStack key) {
        return Math.min(tile.getInventory().getSlotLimit(1), key.getMaxStackSize());
    }

    boolean compatible(ItemStack stack) {
        return (front().isEmpty() || same.test(front(), stack))
                && (reserve.amount == 0 || same.test(reserve.key, stack));
    }

    public int quote(ItemStack stack, long requested) {
        if (pulling || tile.isRemoved() || requested <= 0 || stack.isEmpty() || !compatible(stack)) return 0;
        long room = (long) limit() - count();
        return room > 0 && tile.canInsertItem(stack) ? (int) Math.min(requested, room) : 0;
    }

    public int insert(ItemStack stack, long requested, boolean simulate) {
        int accepted = quote(stack, requested);
        if (accepted > 0 && !simulate) {
            stage(stack, accepted);
            commit();
        }
        return accepted;
    }

    public ItemStack insertStack(ItemStack stack, boolean simulate) {
        int accepted = insert(stack, stack.getCount(), simulate);
        if (accepted == 0) return stack;
        return accepted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
    }

    // Transactional inserts change only the immutable reserve until the root commits.
    public void stage(ItemStack stack, int accepted) {
        reserve = new Reserve(reserve.amount == 0 ? stack.copyWithCount(1) : reserve.key,
                Math.toIntExact((long) reserve.amount + accepted));
    }

    public void commit() {
        refill();
        tile.setChanged();
    }

    private void debit(int amount) {
        reserve = amount == reserve.amount ? Reserve.EMPTY : new Reserve(reserve.key, reserve.amount - amount);
    }

    // Refill on the machine tick, never from a slot read or a menu quick-move loop.
    void refill() {
        if (reserve.amount == 0 || !compatible(reserve.key)) return;
        int current = front().getCount();
        int moved = Math.min(reserve.amount, stackSize(reserve.key) - current);
        if (moved <= 0) return;
        var stack = reserve.key.copyWithCount(current + moved);
        debit(moved);
        tile.getInventory().setStackInSlot(1, stack);
    }

    int consume(int wanted) {
        int fromReserve = !front().isEmpty() && compatible(front()) ? Math.min(wanted, reserve.amount) : 0;
        int fromSlot = Math.min(wanted - fromReserve, front().getCount());
        debit(fromReserve);
        if (fromSlot > 0) front().shrink(fromSlot);
        return fromReserve + fromSlot;
    }

    private int demand(ItemStack stack) {
        if (!compatible(stack)) return 0;
        ICompressorRecipe recipe = tile.inputRecipe(stack);
        if (recipe == null) return 0;
        var tier = tile.getTier();
        long required = (long) Math.ceil((double) recipe.getInputCount() * tier.inputAmplifier);
        long room = Math.min(required - tile.getMaterialCount(), (long) limit()) - count();
        if (room <= 0) return 0;
        var output = tile.getInventory().getStackInSlot(0);
        if (!output.isEmpty()) {
            var result = recipe.getResultItem(tile.getLevel().registryAccess());
            if (!same.test(result, output) || output.getCount() + (long) result.getCount() * tier.outputAmplifier
                    > Math.min(output.getMaxStackSize(), tile.getInventory().getSlotLimit(0))) return 0;
        }
        // A pre-existing partial manual stack gets just its missing positions (#386).
        int visible = front().getCount();
        if (reserve.amount == 0 && visible > 0 && visible < stackSize(stack)) {
            room = Math.min(room, stackSize(stack) - visible);
        }
        return (int) room;
    }

    @FunctionalInterface
    interface StackExtraction {
        ItemStack extract(int slot, int count, boolean simulate);
    }

    void pullStacks(Direction side, int slots, IntFunction<ItemStack> peek, StackExtraction extract,
                    BiFunction<Integer, ItemStack, ItemStack> giveBack) {
        if (!(tile.getLevel() instanceof ServerLevel server)) return;
        pull(side, slots, peek, (slot, key, requested) -> {
            // Stack handlers can supply at most one legal stack per visited slot.
            int max = Math.min(requested, Math.min(stackSize(key), peek.apply(slot).getCount()));
            if (max <= 0) return 0;
            var offer = extract.extract(slot, max, true);
            if (offer.isEmpty() || !same.test(offer, key)) return 0;
            int agreed = Math.min(max, offer.getCount());
            var actual = extract.extract(slot, agreed, false);
            if (actual.isEmpty()) return 0;
            if (!same.test(actual, key) || actual.getCount() > agreed || tile.isRemoved()) {
                // A changing source cannot turn a different item into the selected recipe.
                var rest = giveBack.apply(slot, actual);
                CompressorParcel.drop(server, tile.getBlockPos(), rest, rest.getCount());
                return 0;
            }
            int moved = actual.getCount();
            stage(actual, moved);
            commit();
            return moved;
        });
    }

    @FunctionalInterface
    public interface Extraction {
        int take(int slot, ItemStack key, int requested);
    }

    /** Visit each source slot at most once. Large inventories resume on the next IO interval. */
    public void pull(Direction side, int slots, IntFunction<ItemStack> peek, Extraction extraction) {
        if (slots <= 0 || pulling || tile.isRemoved() || count() >= limit()) return;
        if (tile.getMaterialCount() > 0 && (long) tile.getMaterialCount() + count() >= tile.getMaterialsRequired()) return;
        int face = side.ordinal();
        int start = slots > SCAN_LIMIT ? cursor[face] % slots : 0;
        int remaining = 0;
        ItemStack selected = ItemStack.EMPTY;
        pulling = true;
        try {
            for (int step = 0; step < Math.min(slots, SCAN_LIMIT); step++) {
                int slot = (int) (((long) start + step) % slots);
                cursor[face] = slot + 1;
                var offered = peek.apply(slot);
                if (offered.isEmpty() || !selected.isEmpty() && !same.test(selected, offered)) continue;
                var candidate = offered.copyWithCount(1);
                if (selected.isEmpty()) remaining = demand(candidate);
                if (remaining <= 0) continue;
                int moved = extraction.take(slot, candidate, remaining);
                if (moved <= 0) continue;
                selected = candidate;
                remaining -= moved;
                if (remaining <= 0) break;
            }
        } finally {
            pulling = false;
        }
    }
}
