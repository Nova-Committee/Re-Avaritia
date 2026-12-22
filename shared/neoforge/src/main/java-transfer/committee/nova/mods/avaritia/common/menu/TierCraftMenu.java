package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.api.common.crafting.ITierCraftingRecipe;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import committee.nova.mods.avaritia.common.container.ModCraftContainer;
import committee.nova.mods.avaritia.common.container.slot.ModCraftResultSlot;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.init.registry.ModMenus;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import committee.nova.mods.avaritia.init.registry.enums.ModCraftTier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
//? if 1.21.11 {
/*import net.minecraft.world.inventory.ClickType;
*///?} else {
import net.minecraft.world.inventory.ContainerInput;
//?}
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * @Project: Re-Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2022/2/19 19:42
 * @Description: 1.0
 */
public class TierCraftMenu extends TierCraftPreviewMenu {
    private final Level world;
    private final Player player;
    private final ModCraftTier tier;
    private final TierCraftTile craftTile;
    private final ModCraftContainer craftContainer;

    private TierCraftMenu(MenuType<?> type, int id, Inventory playerInventory, FriendlyByteBuf buf, ModCraftTier tier) {
        this(type, id, playerInventory, buf.readBlockPos(), tier);
    }

    public TierCraftMenu(MenuType<?> type, int id, Inventory playerInventory, BlockPos pos,
                         ModCraftTier tier
    ) {
        super(type, id, playerInventory, pos);
        this.player = playerInventory.player;
        this.world = playerInventory.player.level();
        this.tier = tier;
        this.craftTile = getTileEntity();

        this.craftContainer = new ModCraftContainer(this, this.craftTile.getInventory(), tier.size);

        this.addSlot(new ModCraftResultSlot(this.player, this, craftContainer, this.result, 0, tier.outX, tier.outY));

        int i, j;
        for (i = 0; i < tier.size; i++) {
            for (j = 0; j < tier.size; j++) {
                this.addSlot(new TierCraftInputSlot(craftContainer, j + i * tier.size, tier.mainX + j * 18, tier.mainY + i * 18));
            }
        }

        for (i = 0; i < 3; i++) {
            for (j = 0; j < 9; j++) {
                //? if 26.4 {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, tier.playerInvX + j * 18, tier.playerInvY + i * 18, Slot.Section.INVENTORY));
                //?} else {
                /*this.addSlot(new Slot(playerInventory, j + i * 9 + 9, tier.playerInvX + j * 18, tier.playerInvY + i * 18));
                *///?}
            }
        }

        for (j = 0; j < 9; j++) {
            //? if 26.4 {
            this.addSlot(new Slot(playerInventory, j, tier.hotBarX + j * 18, tier.hotBarY, Slot.Section.HOTBAR));
            //?} else {
            /*this.addSlot(new Slot(playerInventory, j, tier.hotBarX + j * 18, tier.hotBarY));
            *///?}
        }

        this.watchInputs(craftContainer, this::assembleCurrentResult);
        this.slotsChanged(craftContainer);
    }

    public static TierCraftMenu sculk(int windowId, Inventory playerInventory, FriendlyByteBuf buf) {
        return new TierCraftMenu(ModMenus.sculk_crafting_tile_table.get(), windowId, playerInventory, buf, ModCraftTier.SCULK);
    }

    public static TierCraftMenu sculk(int windowId, Inventory playerInventory, BlockPos pos) {
        return new TierCraftMenu(ModMenus.sculk_crafting_tile_table.get(), windowId, playerInventory, pos, ModCraftTier.SCULK);
    }

    public static TierCraftMenu nether(int windowId, Inventory playerInventory, FriendlyByteBuf buf) {
        return new TierCraftMenu(ModMenus.nether_crafting_tile_table.get(), windowId, playerInventory, buf, ModCraftTier.NETHER);
    }

    public static TierCraftMenu nether(int windowId, Inventory playerInventory, BlockPos pos) {
        return new TierCraftMenu(ModMenus.nether_crafting_tile_table.get(), windowId, playerInventory, pos, ModCraftTier.NETHER);
    }

    public static TierCraftMenu end(int windowId, Inventory playerInventory, FriendlyByteBuf buf) {
        return new TierCraftMenu(ModMenus.end_crafting_tile_table.get(), windowId, playerInventory, buf, ModCraftTier.END);
    }

    public static TierCraftMenu end(int windowId, Inventory playerInventory, BlockPos pos) {
        return new TierCraftMenu(ModMenus.end_crafting_tile_table.get(), windowId, playerInventory, pos, ModCraftTier.END);
    }

    public static TierCraftMenu extreme(int windowId, Inventory playerInventory, FriendlyByteBuf buf) {
        return new TierCraftMenu(ModMenus.extreme_crafting_table.get(), windowId, playerInventory, buf, ModCraftTier.EXTREME);
    }

    public static TierCraftMenu extreme(int windowId, Inventory playerInventory, BlockPos pos) {
        return new TierCraftMenu(ModMenus.extreme_crafting_table.get(), windowId, playerInventory, pos, ModCraftTier.EXTREME);
    }

    @Override
    public void slotsChanged(@NotNull Container matrix) {
        if (this.world instanceof ServerLevel) {
            this.result.setItem(0, this.assembleCurrentResult());
        }
        super.slotsChanged(matrix);
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return super.stillValid(player)
                && this.craftTile != null
                && !this.craftTile.isRemoved()
                && this.world.getBlockEntity(this.getBlockPos()) == this.craftTile;
    }

    public boolean canTakeCraftingResult() {
        if (!(this.world instanceof ServerLevel)) {
            return true;
        }

        var currentResult = this.assembleCurrentResult();
        var displayedResult = this.result.getItem(0);
        var valid = matchesDisplayedResult(
                currentResult.getCount(),
                displayedResult.getCount(),
                ItemStack.isSameItemSameComponents(currentResult, displayedResult)
        );
        if (!valid) {
            this.result.setItem(0, currentResult);
            this.captureChanges();
            this.broadcastChanges();
        }
        return valid;
    }

    static boolean matchesDisplayedResult(int currentCount, int displayedCount, boolean sameItemAndComponents) {
        return currentCount > 0 && currentCount == displayedCount && sameItemAndComponents;
    }

    public static ItemStack assembleRecipe(ServerLevel serverLevel, RecipeHolder<ITierCraftingRecipe> recipe, TierInput inventory) {
        //? if 1.21.11 {
        /*return recipe.value().assemble(inventory, serverLevel.registryAccess());
        *///?} else {
        return recipe.value().assemble(inventory);
        //?}
    }

    private ItemStack assembleCurrentResult() {
        if (!(this.world instanceof ServerLevel serverLevel)
                || !this.stillValid(this.player)
                || this.craftContainer.isEmpty() || this.craftTile.containsPackedTable()) {
            return ItemStack.EMPTY;
        }

        var inventory = this.craftContainer.asCraftInput();
        return serverLevel.recipeAccess()
                .getRecipeFor(ModRecipeTypes.CRAFTING_TABLE_RECIPE.get(), inventory, serverLevel)
                .map(recipe -> assembleRecipe(serverLevel, recipe, inventory))
                .orElse(ItemStack.EMPTY);
    }

    @Override
    //? if 1.21.11 {
    /*public void clicked(int slotId, int button, @NotNull ClickType input, @NotNull Player player) {
    *///?} else {
    public void clicked(int slotId, int button, @NotNull ContainerInput input, @NotNull Player player) {
    //?}
        if (slotId == 0 && !this.canTakeCraftingResult()) {
            return;
        }
        super.clicked(slotId, button, input, player);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int slotNumber) {
        if (slotNumber == 0 && !this.canTakeCraftingResult()) {
            return ItemStack.EMPTY;
        }

        var itemstack = ItemStack.EMPTY;
        var slot = this.slots.get(slotNumber);

        var in_slots = tier.size * tier.size + 1;
        var inv_slots = tier.size * tier.size + 1 + 36;

        if (slot.hasItem()) {
            var itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            var before = slotNumber == 0 ? snapshotGrid(in_slots) : null;
            if (slotNumber == 0) {
                if (!fitsResult(itemstack1, in_slots, inv_slots)
                        || !this.moveItemStackTo(itemstack1, in_slots, inv_slots, true)) {
                    return ItemStack.EMPTY;
                }

                slot.onQuickCraft(itemstack1, itemstack);
            } else if (slotNumber >= in_slots && slotNumber < inv_slots) {
                if (!this.moveItemStackTo(itemstack1, 1, in_slots, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(itemstack1, in_slots, inv_slots, false)) {
                return ItemStack.EMPTY;
            }

            if (itemstack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (itemstack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, itemstack1);
            if (before != null && unchangedGrid(before)) return ItemStack.EMPTY;
        }

        return itemstack;
    }

}
