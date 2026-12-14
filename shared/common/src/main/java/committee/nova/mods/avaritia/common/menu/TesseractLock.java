package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.Channel;
import committee.nova.mods.avaritia.core.channel.ServerChannel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;

import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Read-only view of a device. Server actions keep their original menu state. */
final class TesseractLock extends DataSlot {
    private final BooleanSupplier read;
    private final BooleanSupplier active;
    private boolean shown;
    private boolean received;

    static TesseractLock watch(TesseractMenu menu, Player player, TesseractTile tile, UUID owner,
                               Channel channel, boolean initial) {
        if (!(player instanceof ServerPlayer) || tile == null) return new TesseractLock(initial, null, null);
        return new TesseractLock(initial, tile::isLocked, () -> player.containerMenu == menu
                && !tile.isRemoved() && tile.getLevel() == player.level()
                && player.level().hasChunkAt(tile.getBlockPos())
                && player.level().getBlockEntity(tile.getBlockPos()) == tile
                && owner.equals(tile.getTerminalOwner())
                && channel instanceof ServerChannel bound && !bound.isRemoved() && tile.peekChannel() == bound);
    }

    TesseractLock(boolean initial, BooleanSupplier read, BooleanSupplier active) {
        this.shown = initial;
        this.read = read;
        this.active = active;
    }

    boolean current() {
        if (read != null) {
            boolean next = read.getAsBoolean();
            if (next != shown && active.getAsBoolean()) shown = next;
        }
        return shown;
    }

    // Only menus without a pre-existing lock slot use this opt-in encoding.
    // Vanilla starts the remote slot at zero. Both opening values must acknowledge the subscription.
    @Override public int get() { return current() ? 2 : 1; }

    @Override public void set(int value) {
        if (read != null || (value != 1 && value != 2)) return;
        shown = value == 2;
        received = true;
    }

    boolean icon(boolean predicted) { return received ? shown : predicted; }
}
