package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.common.menu.InfinityClockMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
//? if forge {
/*import net.minecraftforge.network.NetworkEvent;
*///?} else {
import committee.nova.mods.avaritia.api.common.net.PacketContext;
//?}

import java.util.function.Supplier;

public class C2SSetTimePacket {
    private final int time;

    public C2SSetTimePacket(int time) {
        this.time = time;
    }

    public C2SSetTimePacket(FriendlyByteBuf buf) {
        this.time = buf.readInt();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(time);
    }

    //? if forge {
    /*public void run(Supplier<NetworkEvent.Context> ctx) {
    *///?} else {
    public void run(Supplier<PacketContext> ctx) {
    //?}
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !InfinityClockMenu.canSetTime(player, time)) return;

            player.getServer().getAllLevels().forEach(level -> {
                long currentTime = level.getDayTime();
                long currentDay = currentTime / 24000L;
                long newTime = currentDay * 24000L + time;
                level.setDayTime(newTime);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
