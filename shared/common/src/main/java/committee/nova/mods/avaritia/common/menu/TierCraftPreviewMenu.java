package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.api.common.menu.BaseTileMenu;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/** The grid belongs to the block, but each viewer owns a separate result slot. */
abstract class TierCraftPreviewMenu extends BaseTileMenu<TierCraftTile> {
    final ResultContainer result = new ResultContainer();
    private final TierCraftTile table;
    private int selectedFeedSlot = -1;
    private Container inputs;
    private Supplier<ItemStack> assemble;
    private ItemStack[] lastInputs;

    TierCraftPreviewMenu(MenuType<?> type, int id, Inventory inventory, BlockPos pos) {
        super(type, id, inventory, pos);
        table = getTileEntity();
    }

    public final boolean isFeedEnabled() { return table.feed.enabled(); }
    public final int feedSlots() { return table.feed.slots(); }
    public final int feedLimit(int slot) { return table.feed.limit(slot); }
    public final ItemStack feedFilter(int slot) { return table.feed.filter(slot); }

    @Override
    public boolean clickMenuButton(@NotNull Player sender, int button) {
        // A selection belongs to this menu and is consumed even by a rejected edit.
        int slot = selectedFeedSlot;
        selectedFeedSlot = -1;
        if (!(level instanceof ServerLevel server) || sender != player || sender.containerMenu != this
                || !sender.isAlive() || sender.isSpectator() || sender.level() != level
                || !server.isLoaded(getBlockPos()) || !stillValid(sender) || getTileEntity() != table
                || !server.mayInteract(sender, getBlockPos()) || !table.canOpen(sender)) return false;
        if (button >= 0 && button < feedSlots()) {
            selectedFeedSlot = button;
            return true;
        }
        return table.feed.configure(button, slot);
    }

    final void watchInputs(Container grid, Supplier<ItemStack> assemble) {
        if (level instanceof ServerLevel) {
            this.inputs = grid;
            this.assemble = assemble;
            this.lastInputs = new ItemStack[grid.getContainerSize()];
        }
    }

    @Override
    public void slotsChanged(@NotNull Container matrix) {
        // The concrete menu has already assembled the initial or actively edited result.
        if (inputs != null) captureChanges();
        super.slotsChanged(matrix);
    }

    final boolean captureChanges() {
        boolean changed = false;
        for (int i = 0; i < lastInputs.length; i++) {
            var current = inputs.getItem(i);
            // Shift-merging may mutate the existing stack without replacing the slot.
            if (lastInputs[i] == null || !ItemStack.matches(lastInputs[i], current)) {
                lastInputs[i] = current.copy();
                changed = true;
            }
        }
        return changed;
    }

    // Vanilla repeats QUICK_MOVE while the output still matches. Stop if all inputs were returned.
    final ItemStack[] snapshotGrid(int end) {
        ItemStack[] before = new ItemStack[end - 1];
        for (int i = 1; i < end; i++) before[i - 1] = getSlot(i).getItem().copy();
        return before;
    }

    final boolean unchangedGrid(ItemStack[] before) {
        for (int i = 0; i < before.length; i++) {
            if (!ItemStack.matches(before[i], getSlot(i + 1).getItem())) return false;
        }
        return true;
    }

    // A quick transfer must have room for the complete result before committing its ingredients.
    final boolean fitsResult(ItemStack result, int start, int end) {
        int needed = result.getCount();
        for (int i = start; i < end; i++) {
            var slot = getSlot(i);
            var current = slot.getItem();
            if (!slot.mayPlace(result)) continue;
            if (!current.isEmpty() && !ItemStack.matches(current.copyWithCount(1), result.copyWithCount(1))) continue;
            needed -= Math.max(0, Math.min(slot.getMaxStackSize(result), result.getMaxStackSize()) - current.getCount());
            if (needed <= 0) return true;
        }
        return false;
    }

    private void refreshPreview() {
        // slotsChanged calls broadcastChanges itself. Only update this menu's preview here.
        if (inputs != null && stillValid(player) && captureChanges()) {
            result.setItem(0, assemble.get());
        }
    }

    @Override
    public void broadcastChanges() {
        refreshPreview();
        super.broadcastChanges();
    }

    @Override
    public void broadcastFullState() {
        refreshPreview();
        super.broadcastFullState();
    }

    @Override
    public void sendAllDataToRemote() {
        // Vanilla also sends a full snapshot directly when attaching a synchronizer.
        refreshPreview();
        super.sendAllDataToRemote();
    }
}
