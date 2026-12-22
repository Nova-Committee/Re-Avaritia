package committee.nova.mods.avaritia.common.net.chest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
//? if forge {
/*import net.minecraftforge.network.NetworkEvent;
*///?} else {
import committee.nova.mods.avaritia.api.common.net.PacketContext;
//?}

import java.util.function.Supplier;

/**
 * @author cnlimiter
 */
public class C2SInfinityChestFilterPack {
    private final int containerId;
    private final String filter;

    public C2SInfinityChestFilterPack(FriendlyByteBuf buf) {
        this.containerId = buf.readInt();
        this.filter = buf.readUtf(64);
    }

    public C2SInfinityChestFilterPack(int containerId, String filter) {
        this.containerId = containerId;
        this.filter = filter;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(containerId);
        buf.writeUtf(filter, 64);
    }

    //? if forge {
    /*public void run(Supplier<NetworkEvent.Context> context) {
    *///?} else {
    public void run(Supplier<PacketContext> context) {
    //?}
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            if (!(player.containerMenu instanceof InfinityChestMenu menu) || menu.containerId != containerId) return;
            if (!menu.stillValid(player)) {
                Const.LOGGER.debug("Player {} interacted with invalid menu {}", player, menu);
            } else {
                menu.filter = filter;
                menu.broadcastChanges();
            }
        });
        context.get().setPacketHandled(true);
    }
}
