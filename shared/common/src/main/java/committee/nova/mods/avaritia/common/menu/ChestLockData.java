package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import net.minecraft.world.inventory.DataSlot;

import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** A chest lock belongs to the block, even when two blocks share the same inventory. */
public final class ChestLockData extends DataSlot {
    // Old clients have no data slot. Add it on the server only after the viewer requests it.
    public static final int SUBSCRIBE = 3;

    private final InfinityChestTile tile;
    private final UUID owner;
    private final UUID channel;
    private final boolean initial;
    private final BooleanSupplier active;
    private final Consumer<Boolean> display;
    private boolean locked;

    ChestLockData(InfinityChestTile tile, UUID owner, UUID channel, boolean initial,
                  BooleanSupplier active, Consumer<Boolean> display) {
        this.tile = tile;
        this.owner = owner;
        this.channel = channel;
        this.initial = this.locked = initial;
        this.active = active;
        this.display = display;
    }

    boolean lockedAtOpen() {
        return initial;
    }

    @Override
    public int get() {
        if (tile != null && tile.isLocked() != locked && active.getAsBoolean() && !tile.isRemoved()
                && owner.equals(tile.getOwner()) && channel.equals(tile.getChannelID())) {
            locked = tile.isLocked();
            display.accept(locked);
        }
        // Both sides already received the opening value. Vanilla's remote slot starts at zero.
        return locked == initial ? 0 : 1;
    }

    @Override
    public void set(int value) {
        if (tile == null) {
            locked = value == 0 ? initial : !initial;
            display.accept(locked);
        }
    }
}
