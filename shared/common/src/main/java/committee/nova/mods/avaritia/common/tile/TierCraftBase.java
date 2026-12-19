package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.api.common.tile.BaseInventoryTileEntity;
import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import committee.nova.mods.avaritia.common.block.craft.TierCraftTableBlock;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import committee.nova.mods.avaritia.init.registry.enums.ModCraftTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Shared server-side state for the four tiered grids. */
public abstract class TierCraftBase extends BaseInventoryTileEntity {
    private final ItemStackWrapper inventory;
    public final ModCraftTier tier;
    public final TierCraftFeed feed;
    // Only a pre-redstone save has no history. Its first observation establishes a baseline.
    protected @Nullable Boolean redstonePowered = false;
    private boolean processing;
    private boolean changingGrid;
    // Used only when a drop is obstructed or the world refuses the item entity.
    protected final NonNullList<ItemStack> pending;

    protected TierCraftBase(BlockPos pos, BlockState state) {
        super(ModTileEntities.mod_craft_tile.get(), pos, state);
        if (state.is(ModBlocks.sculk_crafting_table.get())) tier = ModCraftTier.SCULK;
        else if (state.is(ModBlocks.nether_crafting_table.get())) tier = ModCraftTier.NETHER;
        else if (state.is(ModBlocks.end_crafting_table.get())) tier = ModCraftTier.END;
        else tier = ModCraftTier.EXTREME;
        int slots = tier.size * tier.size;
        inventory = ItemStackWrapper.create(slots, slot -> {
            if (!changingGrid) setChangedAndDispatch();
        }, builder -> {});
        inventory.setCanInsert((slot, stack) -> !isPackedTable(stack));
        feed = new TierCraftFeed(this, inventory);
        pending = NonNullList.withSize(slots + 1, ItemStack.EMPTY);
    }

    // Some platforms cache whether an external inventory exists and how many slots it exposes.
    void feedModeChanged() {}

    public static boolean isPackedTable(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof TierCraftTableBlock
                && TierCraftInputs.hasContents(stack);
    }

    public static boolean mayPlace(BlockPlaceContext context) {
        // Creative placement leaves the source stack intact. Never materialize its contents twice.
        return context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild
                || !isPackedTable(context.getItemInHand());
    }

    public final boolean containsPackedTable() {
        for (int i = 0; i < inventory.getSlots(); i++) {
            if (isPackedTable(inventory.getStackInSlot(i))) return true;
        }
        return false;
    }

    // The engine removes the block before resolving player loot. Only this removed instance
    // can hand its grid to the subsequent drop calculation. Live loot queries never drain it.
    private boolean harvesting;
    private @Nullable NonNullList<ItemStack> harvested;

    public final void setHarvesting(boolean harvesting) {
        this.harvesting = harvesting;
    }

    public final void beforeRemoval() {
        if (harvesting && getLevel() instanceof ServerLevel && inventory.getSlots() == tier.size * tier.size
                && !containsPackedTable()) {
            harvesting = false;
            var grid = NonNullList.withSize(inventory.getSlots(), ItemStack.EMPTY);
            if (feed.unlocked()) harvested = grid;
            changingGrid = true;
            try {
                for (int i = 0; i < grid.size(); i++) {
                    var stack = inventory.getStackInSlot(i);
                    if (stack.isEmpty()) continue;
                    grid.set(i, stack.copy());
                    inventory.setStackInSlot(i, ItemStack.EMPTY);
                    harvested = grid;
                }
            } finally {
                changingGrid = false;
            }
        }
        dropPending();
    }

    public final void packDrops(List<ItemStack> drops) {
        var inputs = harvested;
        if (inputs == null) return;
        harvested = null;
        for (var drop : drops) {
            if (drop.is(getBlockState().getBlock().asItem()) && drop.getCount() == 1 && !isPackedTable(drop)) {
                TierCraftInputs.pack(drop, inputs, feed);
                return;
            }
        }
        // A replacement loot table may omit the carrier or return a stack of several.
        if (getLevel() instanceof ServerLevel server) Containers.dropContents(server, getBlockPos(), inputs);
    }

    final void restoreInputs(NonNullList<ItemStack> inputs, @Nullable CompoundTag settings) {
        if (!(getLevel() instanceof ServerLevel server) || isRemoved() || server.getBlockEntity(worldPosition) != this) return;
        if (feed.unlocked() || inputs.size() != inventory.getSlots()
                || inventory.getStacks().stream().anyMatch(s -> !s.isEmpty())) return;
        feed.load(settings);
        redstonePowered = server.hasNeighborSignal(worldPosition);
        changingGrid = true;
        try {
            for (int i = 0; i < inputs.size(); i++) {
                if (!inputs.get(i).isEmpty()) inventory.setStackInSlot(i, inputs.get(i));
            }
        } finally {
            changingGrid = false;
        }
        setChangedAndDispatch();
    }

    @Override
    public @NotNull ItemStackWrapper getInventory() {
        return inventory;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory player) {
        return switch (tier) {
            case SCULK -> TierCraftMenu.sculk(id, player, getBlockPos());
            case NETHER -> TierCraftMenu.nether(id, player, getBlockPos());
            case END -> TierCraftMenu.end(id, player, getBlockPos());
            case EXTREME -> TierCraftMenu.extreme(id, player, getBlockPos());
        };
    }

    /** The recipe may use a trimmed input. Map each remainder back to the original grid. */
    protected record Craft(ItemStack result, List<ItemStack> remaining, int width, int height, int left, int top) {
        boolean fits(int size) {
            return !result.isEmpty() && width > 0 && height > 0 && left >= 0 && top >= 0
                    && left + width <= size && top + height <= size && remaining.size() == width * height;
        }
    }

    @Nullable
    protected abstract Craft match(ServerLevel level, List<ItemStack> snapshot);

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        if (redstonePowered == null && level instanceof ServerLevel serverLevel) {
            // LevelChunk calls setLevel before registering the tile. Read neighbours after registration.
            var server = serverLevel.getServer();
            enqueueSample(server, new TickTask(server.getTickCount(), () -> {
                if (redstonePowered == null && !isRemoved() && getLevel() == serverLevel
                        && serverLevel.isLoaded(worldPosition) && serverLevel.getBlockEntity(worldPosition) == this) {
                    redstonePowered = serverLevel.hasNeighborSignal(worldPosition);
                    setChangedFast();
                }
            }));
        }
    }

    protected abstract void enqueueSample(MinecraftServer server, TickTask task);

    public final void updatePower(ServerLevel level) {
        if (isRemoved() || level.getBlockEntity(getBlockPos()) != this) return;
        boolean powered = level.hasNeighborSignal(getBlockPos());
        boolean rising = powered && Boolean.FALSE.equals(redstonePowered);
        if (redstonePowered == null || redstonePowered != powered) {
            redstonePowered = powered;
            setChangedFast();
        }
        if (processing || (!rising && !hasPending())) return;
        processing = true;
        try {
            if (hasPending()) flushOutput(level);
            if (rising && !hasPending() && !isRemoved()) craftOnce(level);
        } finally {
            processing = false;
        }
    }

    private void craftOnce(ServerLevel level) {
        int size = tier.size;
        if (inventory.getSlots() != size * size || containsPackedTable()) return;
        var grid = inventory.getStacks().stream().map(ItemStack::copy).toList();
        if (grid.stream().allMatch(ItemStack::isEmpty)) return;
        var craft = match(level, grid);
        if (craft == null || !craft.fits(size)) return;
        if (isRemoved() || level.getBlockEntity(getBlockPos()) != this) return;
        for (int i = 0; i < grid.size(); i++) {
            if (!ItemStack.matches(grid.get(i), inventory.getStackInSlot(i))) return;
        }

        changingGrid = true;
        try {
            pending.set(0, craft.result.copy());
            for (int i = 0; i < craft.remaining.size(); i++) {
                int slot = craft.left + i % craft.width + (craft.top + i / craft.width) * size;
                var input = grid.get(slot);
                var remainder = craft.remaining.get(i).copy();
                if (input.isEmpty() && remainder.isEmpty()) continue;
                var next = input.getCount() <= 1 ? ItemStack.EMPTY : input.copyWithCount(input.getCount() - 1);
                if (!remainder.isEmpty() && (next.isEmpty() || ItemStack.matches(next.copyWithCount(1), remainder.copyWithCount(1)))) {
                    int limit = Math.min(inventory.getSlotLimit(slot), remainder.getMaxStackSize());
                    int moved = Math.min(remainder.getCount(), Math.max(0, limit - next.getCount()));
                    next = remainder.copyWithCount(next.getCount() + moved);
                    remainder.shrink(moved);
                }
                inventory.setStackInSlot(slot, next);
                if (!remainder.isEmpty()) pending.set(slot + 1, remainder);
            }
        } finally {
            changingGrid = false;
        }
        flushOutput(level);
        if (isRemoved()) return;
        setChangedAndDispatch();
        for (var player : level.players()) {
            if (player.containerMenu instanceof TierCraftMenu menu && menu.getBlockPos().equals(getBlockPos())
                    && menu.stillValid(player)) {
                menu.slotsChanged(menu.getSlot(1).container);
                menu.broadcastChanges();
            }
        }
    }

    protected final boolean hasPending() {
        for (ItemStack stack : pending) {
            if (!stack.isEmpty()) return true;
        }
        return false;
    }

    private void flushOutput(ServerLevel level) {
        boolean changed = false;
        for (int i = 0; i < pending.size(); i++) {
            ItemStack stack = pending.get(i);
            if (stack.isEmpty()) continue;
            // A neighbour or entity callback can remove this table during delivery.
            int count = stack.getCount();
            pending.set(i, ItemStack.EMPTY);
            var rest = TierCraftOutput.send(level, getBlockPos(), stack);
            if (isRemoved()) {
                if (!rest.isEmpty()) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), rest);
                return;
            }
            pending.set(i, rest);
            changed |= rest.getCount() != count;
        }
        if (changed) setChangedFast();
    }

    public final void dropPending() {
        if (getLevel() instanceof ServerLevel level && hasPending()) {
            Containers.dropContents(level, getBlockPos(), pending);
            pending.clear();
        }
    }
}
