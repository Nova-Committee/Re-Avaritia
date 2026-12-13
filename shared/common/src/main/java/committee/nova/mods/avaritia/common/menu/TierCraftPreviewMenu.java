package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.api.common.menu.BaseTileMenu;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/** The grid belongs to the block, but each viewer owns a separate result slot. */
abstract class TierCraftPreviewMenu extends BaseTileMenu<TierCraftTile> {
    final ResultContainer result = new ResultContainer();
    private Container inputs;
    private Supplier<ItemStack> assemble;
    private ItemStack[] lastInputs;

    TierCraftPreviewMenu(MenuType<?> type, int id, Inventory inventory, BlockPos pos) {
        super(type, id, inventory, pos);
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
