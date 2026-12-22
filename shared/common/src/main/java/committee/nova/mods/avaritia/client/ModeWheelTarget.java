package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;

/** Keep the selected hotbar slot even for the off hand. Normal stack synchronization may replace the ItemStack. */
record ModeWheelTarget(int slot, InteractionHand hand, ModeWheelCatalog.ItemSpec item) {
    static ModeWheelTarget read(Minecraft minecraft, InteractionHand hand) {
        var player = minecraft.player;
        if (player == null) return null;
        var stack = player.getItemInHand(hand);
        var key = stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null) return null;
        //? if >=1.21.11 {
        int slot = player.getInventory().getSelectedSlot();
        //?} else {
        /*int slot = player.getInventory().selected;
        *///?}
        return resolve(slot, hand, key.getNamespace(), key.getPath());
    }

    static ModeWheelTarget resolve(int slot, InteractionHand hand, String namespace, String path) {
        if (!Const.MOD_ID.equals(namespace)) return null;
        var item = ModeWheelCatalog.item(path).orElse(null);
        return item == null ? null : new ModeWheelTarget(slot, hand, item);
    }

    InteractionHand opposite() {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }
}
