package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public final class InfinityWings {
    private static final WingFades<Player> FADES = new WingFades<>();

    private InfinityWings() {}

    public static void tick(ClientLevel level) {
        FADES.tick(level, level == null ? 0 : level.getGameTime(), level == null ? List.of() : level.players(),
                InfinityWings::equipped, InfinityWings::flying);
    }

    private static boolean equipped(Player player) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() != ModItems.infinity_chestplate.get()) return false;
        //? if >=1.21.11 {
        /*return player.getItemBySlot(EquipmentSlot.HEAD).getItem() == ModItems.infinity_helmet.get()
                && player.getItemBySlot(EquipmentSlot.LEGS).getItem() == ModItems.infinity_pants.get()
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() == ModItems.infinity_boots.get();
        *///?} else {
        return true;
        //?}
    }

    private static boolean flying(Player player) {
        //? if >=1.21.11 {
        /*return player.getAbilities().flying || player.isFallFlying();
        *///?} else {
        return player.getAbilities().flying;
        //?}
    }

    public static float alpha(Player player, float partialTick) {
        return FADES.alpha(player, partialTick);
    }
}
