package committee.nova.mods.avaritia.common.net.channel;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
//? if forge {
/*import net.minecraftforge.network.NetworkEvent;
*///?} else {
import committee.nova.mods.avaritia.api.common.net.PacketContext;
//?}

import java.util.function.Supplier;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2025/2/28 14:00
 * @Description:
 */
public class C2SChannelFilterPack {

    private final int containerId;
    private final String filter;

    public C2SChannelFilterPack(FriendlyByteBuf buf) {
        this.containerId = buf.readInt();
        this.filter = buf.readUtf(64);
    }

    public C2SChannelFilterPack(int containerId, String filter) {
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
            //? if forge {
            /*if (player == null) return;
            *///?} else {
            if (player == null || !(player.containerMenu instanceof TesseractMenu)) return;
            //?}
            if (player.containerMenu.containerId == containerId) {
                if (!player.containerMenu.stillValid(player)) {
                    Const.LOGGER.debug("Player {} interacted with invalid menu {}", player, player.containerMenu);
                } else {
                    ((TesseractMenu) player.containerMenu).filter = filter;
                    player.containerMenu.broadcastChanges();
                }
            }
        });
        context.get().setPacketHandled(true);
    }
}
