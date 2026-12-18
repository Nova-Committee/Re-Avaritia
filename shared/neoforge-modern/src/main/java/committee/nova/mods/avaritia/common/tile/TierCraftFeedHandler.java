package committee.nova.mods.avaritia.common.tile;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A supplier may address one slot or let the table distribute a whole offer. Both use its existing journal. */
public final class TierCraftFeedHandler implements ResourceHandler<ItemResource> {
    private final TierCraftTile tile;
    private final TierCraftFeed feed;

    public TierCraftFeedHandler(TierCraftTile tile) {
        this.tile = tile;
        this.feed = tile.feed;
    }

    @Override public int size() { return feed.slots(); }

    private boolean visible() { return feed.enabled() && feed.live(); }

    @Override public ItemResource getResource(int slot) {
        return visible() ? tile.getInventory().getResource(slot) : ItemResource.EMPTY;
    }

    @Override public long getAmountAsLong(int slot) {
        return visible() ? tile.getInventory().getAmountAsLong(slot) : 0;
    }

    @Override public long getCapacityAsLong(int slot, ItemResource resource) {
        if (!visible()) return 0;
        if (!resource.isEmpty()) return feed.capacity(slot, resource.toStack());
        return feed.limit(slot) < 0 ? tile.getInventory().getSlotLimit(slot) : feed.limit(slot);
    }

    @Override public boolean isValid(int slot, ItemResource resource) {
        return !resource.isEmpty() && getCapacityAsLong(slot, resource) > 0;
    }

    @Override public int insert(int slot, ItemResource resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (!visible() || amount == 0) return 0;
        int room = feed.room(slot, resource.toStack());
        return room == 0 ? 0 : tile.getInventory().insert(slot, resource, Math.min(amount, room), tx);
    }

    @Override public int insert(ItemResource resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        return feed.distribute(resource.toStack(), amount, (i, n) -> tile.getInventory().insert(i, resource, n, tx));
    }

    @Override public int extract(int slot, ItemResource resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        return 0;
    }
}
