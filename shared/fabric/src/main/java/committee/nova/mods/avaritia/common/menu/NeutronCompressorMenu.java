package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.api.common.menu.BaseTileMenu;
import committee.nova.mods.avaritia.api.common.slot.ItemStackWrapperSlot;
import committee.nova.mods.avaritia.api.common.slot.OutputSlot;
import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.init.registry.ModMenus;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import committee.nova.mods.avaritia.api.common.slot.HandlerSlot;
import org.jetbrains.annotations.NotNull;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 18:09
 * Version: 1.0
 */
public class NeutronCompressorMenu extends BaseTileMenu<NeutronCompressorTile> {

    private final ItemStackWrapper boundInventory;
    private final ContainerData progressData;

    public NeutronCompressorMenu(int id, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(id, playerInventory, NeutronCompressorTile.createInventoryHandler(), buffer.readBlockPos(), new SimpleContainerData(CompressorMenuData.SIZE));
    }

    public NeutronCompressorMenu(int id, Inventory playerInventory, ItemStackWrapper inventory, BlockPos pos, ContainerData data) {
        super(ModMenus.compressor.get(), id, playerInventory, pos);
        this.progressData = data;
        this.boundInventory = inventory;
        this.addDataSlots(progressData);
        this.addSlot(new OutputSlot(inventory, 0, 120, 35));
        this.addSlot(new ItemStackWrapperSlot(inventory, 1, 39, 35));
        createInventorySlots(playerInventory);
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (!super.stillValid(player)) return false;
        if (!(level instanceof ServerLevel server)) return true;
        return player.level() == server && server.hasChunkAt(getBlockPos())
                && server.getBlockEntity(getBlockPos()) instanceof NeutronCompressorTile tile
                && tile.getInventory() == boundInventory;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int slotNumber) {
        var itemstack = ItemStack.EMPTY;
        var slot = this.slots.get(slotNumber);

        if (slot.hasItem()) {
            var itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (slotNumber == 0) {
                if (!this.moveItemStackTo(itemstack1, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(itemstack1, itemstack);
            } else if (slotNumber >= 2 && slotNumber < 38) {
                if (!this.moveItemStackTo(itemstack1, 1, 2, false)) {
                    if (slotNumber < 29) {
                        if (!this.moveItemStackTo(itemstack1, 29, 38, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(itemstack1, 2, 29, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!this.moveItemStackTo(itemstack1, 2, 38, false)) {
                return ItemStack.EMPTY;
            }

            if (itemstack1.getCount() == 0) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (itemstack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, itemstack1);
        }

        return itemstack;
    }

    public int getProgress() {
        return CompressorMenuData.readInt(this.progressData, CompressorMenuData.PROGRESS);
    }
    //? if <26.3 {
    /*public NeutronCompressorTile getTileEntity() {
        if (level != null) {
            return level.getBlockEntity(getBlockPos()) instanceof NeutronCompressorTile tile ? tile : null;
        }
        return null;
    }
    *///?}

    public int getMaterialCount() {
        return CompressorMenuData.readInt(this.progressData, CompressorMenuData.MATERIAL_COUNT);
    }

    public int getMaterialsRequired() {
        return CompressorMenuData.readInt(this.progressData, CompressorMenuData.MATERIALS_REQUIRED);
    }

    public int getTimeRequired() {
        return CompressorMenuData.readInt(this.progressData, CompressorMenuData.TIME_REQUIRED);
    }

    //? if >=26.3 {
    public NeutronCompressorTile getTileEntity() {
        if (level != null) {
            return level.getBlockEntity(getBlockPos()) instanceof NeutronCompressorTile tile ? tile : null;
        }
        return null;
    }
    //?}

    public int getInputCount() {
        return CompressorMenuData.readInt(this.progressData, CompressorMenuData.INPUT_COUNT);
    }

    public boolean isRecipeLocked() {
        return this.progressData.get(CompressorMenuData.LOCKED) != 0;
    }
}
