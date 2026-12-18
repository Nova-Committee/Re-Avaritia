package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** One journal per table for every face. Stage by replacing stacks and publish only the final commit. */
public final class TierCraftFeedStorage extends SnapshotParticipant<List<ItemStack>> implements Storage<ItemVariant> {
    private final TierCraftTile table;
    private final TierCraftFeed feed;
    private final List<StorageView<ItemVariant>> views;

    public static void register() {
        ItemStorage.SIDED.registerForBlockEntity((table, side) -> {
            if (table.transferStorage == null) table.transferStorage = new TierCraftFeedStorage(table);
            return (TierCraftFeedStorage) table.transferStorage;
        }, ModTileEntities.mod_craft_tile.get());
    }

    private TierCraftFeedStorage(TierCraftTile table) {
        this.table = table;
        this.feed = table.feed;
        var slots = new ArrayList<StorageView<ItemVariant>>(feed.slots());
        for (int i = 0; i < feed.slots(); i++) slots.add(new View(i));
        views = List.copyOf(slots);
    }

    @Override protected List<ItemStack> createSnapshot() { return List.copyOf(table.getInventory().getStacks()); }

    @Override protected void readSnapshot(List<ItemStack> snapshot) {
        var stacks = table.getInventory().getStacks();
        for (int i = 0; i < snapshot.size(); i++) stacks.set(i, snapshot.get(i));
    }

    @Override protected void onFinalCommit() { if (feed.live()) table.setChangedAndDispatch(); }

    @Override public Iterator<StorageView<ItemVariant>> iterator() { return views.iterator(); }

    @Override public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        if (maxAmount == 0 || !feed.live()) return 0;
        int amount = (int) Math.min(maxAmount, Integer.MAX_VALUE);
        var stack = resource.toStack();
        if (feed.enabled()) return feed.distribute(stack, amount, (i, n) -> add(i, stack, n, tx));
        // Without a layout the ordinary container fills existing stacks first.
        int left = amount;
        for (int pass = 0; pass < 2 && left > 0; pass++) {
            for (int i = 0; i < feed.slots() && left > 0; i++) {
                if (table.getInventory().getStackInSlot(i).isEmpty() != (pass == 1)) continue;
                int n = Math.min(left, feed.room(i, stack));
                if (n > 0) left -= add(i, stack, n, tx);
            }
        }
        return amount - left;
    }

    private int add(int slot, ItemStack stack, int amount, TransactionContext tx) {
        updateSnapshots(tx);
        var stacks = table.getInventory().getStacks();
        stacks.set(slot, stack.copyWithCount(stacks.get(slot).getCount() + amount));
        return amount;
    }

    @Override public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        long left = maxAmount;
        for (var view : views) {
            if (left == 0) break;
            left -= view.extract(resource, left, tx);
        }
        return maxAmount - left;
    }

    private final class View implements StorageView<ItemVariant> {
        private final int slot;
        View(int slot) { this.slot = slot; }
        private ItemStack current() { return feed.live() ? table.getInventory().getStackInSlot(slot) : ItemStack.EMPTY; }
        @Override public boolean isResourceBlank() { return current().isEmpty(); }
        @Override public ItemVariant getResource() { return ItemVariant.of(current()); }
        @Override public long getAmount() { return current().getCount(); }
        @Override public long getCapacity() {
            int limit = feed.enabled() ? feed.limit(slot) : -1;
            return limit < 0 ? table.getInventory().getSlotLimit(slot) : limit;
        }
        @Override public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            var stack = current();
            if (maxAmount == 0 || stack.isEmpty() || !resource.matches(stack)) return 0;
            int n = (int) Math.min(maxAmount, stack.getCount());
            updateSnapshots(tx);
            table.getInventory().getStacks().set(slot, stack.copyWithCount(stack.getCount() - n));
            return n;
        }
    }
}
