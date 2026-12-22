package committee.nova.mods.avaritia.common.net.channel;

import committee.nova.mods.avaritia.Const;
//? if fabric {
import committee.nova.mods.avaritia.common.menu.ChannelEnergyAction;
//?}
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
 * @CreateTime: 2025/2/28 12:24
 * @Description:
 */
public class C2SChannelActionPack {
    private final int containerId;
    private final int actionId;
    private final String type;
    private final String id;

    public C2SChannelActionPack(FriendlyByteBuf buf) {
        this.containerId = buf.readInt();
        this.actionId = buf.readInt();
        this.type = buf.readUtf();
        this.id = buf.readUtf();
    }

    public C2SChannelActionPack(int containerId, int actionId, String[] object) {
        this.containerId = containerId;
        this.actionId = actionId;
        this.type = object[0];
        this.id = object[1];
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(containerId);
        buf.writeInt(actionId);
        buf.writeUtf(type);
        buf.writeUtf(id);
    }

    //? if forge {
    /*public void run(Supplier<NetworkEvent.Context> context) {
    *///?} else {
    public void run(Supplier<PacketContext> context) {
    //?}
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            //? if >=26.3 {
            if (!(player.containerMenu instanceof TesseractMenu)) return;
            if (type.equals("energy")) {
                if (player.isSpectator() || !ChannelEnergyAction.supports(id, actionId)) return;
            } else if (actionId < 0 || actionId > 9 || (!type.equals("item") && !type.equals("fluid"))
                    || net.minecraft.resources.Identifier.tryParse(committee.nova.mods.avaritia.util.StorageUtils.getBaseItemId(id)) == null) return;
            //?} else if fabric && 1.20.1 {
            /*if (!(player.containerMenu instanceof TesseractMenu)) return;
            if (type.equals("energy")) {
                if (player.isSpectator() || !ChannelEnergyAction.supports(id, actionId)) return;
            } else if (actionId < 0 || actionId > 9 || (!type.equals("item") && !type.equals("fluid"))
                    || net.minecraft.resources.ResourceLocation.tryParse(committee.nova.mods.avaritia.util.StorageUtils.getBaseItemId(id)) == null) return;
            *///?}
            if (player.containerMenu.containerId != containerId) return;
            if (!player.containerMenu.stillValid(player)) {
                Const.LOGGER.debug("Player {} interacted with invalid menu {}", player, player.containerMenu);
            } else {
                ((TesseractMenu) player.containerMenu).action(actionId, type, id);
                player.containerMenu.broadcastChanges();
            }
        });
        context.get().setPacketHandled(true);
    }
}
