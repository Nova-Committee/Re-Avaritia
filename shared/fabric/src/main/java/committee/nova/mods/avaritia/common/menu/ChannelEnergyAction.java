package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.common.net.channel.C2SChannelActionPack;
import committee.nova.mods.avaritia.core.channel.ClientChannel;
import committee.nova.mods.avaritia.core.channel.ServerChannel;
import committee.nova.mods.avaritia.core.io.EnergyStorage;
import committee.nova.mods.avaritia.core.io.EnergyStorageProvider;
import committee.nova.mods.avaritia.core.io.StorageAccess;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.util.StorageUtils.Action;

/** The FE row only transfers energy. An unsupported click never falls through to item storage. */
public final class ChannelEnergyAction {
    private static final int CLICK_LIMIT = 1_000_000;
    private static final int SHIFT_ATTEMPTS = 1024;

    private ChannelEnergyAction() {}

    public static boolean supports(String id, int action) {
        return "avaritia:forge_energy".equals(id) && switch (action) {
            case Action.LEFT_CLICK_DUMMY_SLOT, Action.Right_CLICK_DUMMY_SLOT,
                    Action.LEFT_SHIFT_DUMMY_SLOT, Action.Right_SHIFT_DUMMY_SLOT -> true;
            default -> false;
        };
    }

    private static boolean canTransfer(TesseractMenu menu, String id, int action) {
        return supports(id, action) && !menu.channel.isRemoved() && menu.channel.getRealFEAmount() > 0
                && !menu.player.isSpectator() && menu.getCarried().getCount() == 1
                && menu.getCarried().getItem() instanceof EnergyStorageProvider;
    }

    static void request(TesseractMenu menu, String[] row, int button, boolean shift) {
        if (!(menu.channel instanceof ClientChannel) || (button != 0 && button != 1)) return;
        int action = shift ? (button == 0 ? Action.LEFT_SHIFT_DUMMY_SLOT : Action.Right_SHIFT_DUMMY_SLOT)
                : (button == 0 ? Action.LEFT_CLICK_DUMMY_SLOT : Action.Right_CLICK_DUMMY_SLOT);
        // The server owns both the carried stack and FE, including a provider's transfer limits.
        if (canTransfer(menu, row[1], action)) {
            NetworkHandler.CHANNEL.sendToServer(new C2SChannelActionPack(menu.containerId, action, row));
        }
    }

    static void transfer(TesseractMenu menu, String id, int action) {
        if (!(menu.channel instanceof ServerChannel channel) || !canTransfer(menu, id, action)) return;
        boolean charge = action == Action.LEFT_CLICK_DUMMY_SLOT || action == Action.LEFT_SHIFT_DUMMY_SLOT;
        boolean shift = action == Action.LEFT_SHIFT_DUMMY_SLOT || action == Action.Right_SHIFT_DUMMY_SLOT;
        int available = charge ? channel.getFEAmount() : channel.canStorageFEAmount();
        if (available <= 0) return;

        var stack = menu.getCarried().copy();
        StorageAccess.energy(stack).ifPresent(cell -> {
            int moved = move(cell, charge, shift, available);
            if (moved <= 0) return;
            if (charge) channel.removeEnergy((long) moved);
            else channel.addEnergy(moved);
            menu.setCarried(stack);
        });
    }

    static int move(EnergyStorage cell, boolean charge, boolean shift, int available) {
        if (charge ? !cell.canReceive() : !cell.canExtract()) return 0;
        int limit = shift ? available : Math.min(available, CLICK_LIMIT);
        int moved = 0;
        for (int i = 0; i < (shift ? SHIFT_ATTEMPTS : 1) && moved < limit; i++) {
            int request = limit - moved;
            if (!charge) request = Math.min(request, cell.getEnergyStored());
            if (request <= 0) break;
            int amount = charge ? cell.receiveEnergy(request, false) : cell.extractEnergy(request, false);
            if (amount < 0 || amount > request) return 0;
            if (amount == 0) break;
            moved += amount;
        }
        return moved;
    }
}
