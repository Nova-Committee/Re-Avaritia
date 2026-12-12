package committee.nova.mods.avaritia.core.io;

import committee.nova.mods.avaritia.common.tile.CompressorInput;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** All faces participate in the same journal, including nested transfers on different sides. */
public final class CompressorTransfer extends SnapshotJournal<CompressorInput.Reserve> {
    private final CompressorInput input;

    public CompressorTransfer(CompressorInput input) {
        this.input = input;
    }

    @Override protected CompressorInput.Reserve createSnapshot() { return input.snapshot(); }
    @Override protected void revertToSnapshot(CompressorInput.Reserve state) { input.restore(state); }
    @Override protected void onRootCommit(CompressorInput.Reserve before) { input.commit(); }

    public void pull(ResourceHandler<ItemResource> source, Direction side) {
        try (var tx = Transaction.openRoot()) {
            input.pull(side, source.size(), i -> source.getResource(i).toStack(), (slot, key, amount) -> {
                int moved = source.extract(slot, ItemResource.of(key), amount, tx);
                if (moved > 0) {
                    updateSnapshots(tx);
                    input.stage(key, moved);
                }
                return moved;
            });
            tx.commit();
        }
    }

    public ResourceHandler<ItemResource> view(NeutronCompressorTile tile, Direction side) {
        return new WorldlyContainerWrapper(tile, side) {
            private boolean isInput(int index) {
                if (tile.isRemoved()) return false;
                if (side == null) return index == 1;
                int[] slots = tile.getSlotsForFace(side);
                return index >= 0 && index < slots.length && slots[index] == 1;
            }

            @Override public int size() { return tile.isRemoved() ? 0 : super.size(); }
            @Override public ItemResource getResource(int i) {
                return isInput(i) ? ItemResource.of(input.key()) : super.getResource(i);
            }
            @Override public long getAmountAsLong(int i) {
                return isInput(i) ? input.count() : super.getAmountAsLong(i);
            }
            @Override public long getCapacityAsLong(int i, ItemResource resource) {
                return isInput(i) ? input.limit() : super.getCapacityAsLong(i, resource);
            }
            @Override public boolean isValid(int i, ItemResource resource) {
                return isInput(i) && !resource.isEmpty() && tile.canInsertItem(resource.toStack());
            }
            @Override public int insert(int i, ItemResource resource, int amount, TransactionContext tx) {
                if (!isInput(i) || resource.isEmpty()) return 0;
                ItemStack key = resource.toStack();
                int moved = input.quote(key, amount);
                if (moved > 0) {
                    updateSnapshots(tx);
                    input.stage(key, moved);
                }
                return moved;
            }
            @Override public int extract(int i, ItemResource resource, int amount, TransactionContext tx) {
                return i < 0 || i >= size() || isInput(i) ? 0 : super.extract(i, resource, amount, tx);
            }
        };
    }
}
