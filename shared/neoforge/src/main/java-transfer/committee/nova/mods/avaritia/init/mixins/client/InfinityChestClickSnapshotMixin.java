package committee.nova.mods.avaritia.init.mixins.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import committee.nova.mods.avaritia.common.container.InfinityChestContainer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiPlayerGameMode.class)
public abstract class InfinityChestClickSnapshotMixin {
    //? if 1.21.11 {
    /*// The chest display is synchronized separately from the player's inventory.
    @WrapOperation(method = "handleInventoryMouseClick", at = @At(value = "INVOKE",
    *///?} else {
    // The chest display is synchronized separately from the player's inventory.
    @WrapOperation(method = "handleContainerInput", at = @At(value = "INVOKE",
    //?}
            target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"),
            require = 2)
    private ItemStack avaritia$readInventorySlotForClick(Slot slot, Operation<ItemStack> original) {
        return slot.container instanceof InfinityChestContainer ? ItemStack.EMPTY : original.call(slot);
    }
}
