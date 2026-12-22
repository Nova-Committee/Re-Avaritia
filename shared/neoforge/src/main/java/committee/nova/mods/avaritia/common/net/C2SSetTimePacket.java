package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.common.menu.InfinityClockMenu;
import committee.nova.mods.avaritia.Const;
//? if 1.21.11 {
import committee.nova.mods.avaritia.common.item.misc.InfinityClockTimes;
//?}
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import org.jetbrains.annotations.NotNull;

/**
 * S2CSingularitiesPacket
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/2 12:58
 * Version: 1.0
 */
public record C2SSetTimePacket(int time) implements CustomPacketPayload {
    public static final Type<C2SSetTimePacket> TYPE = new Type<>(Const.rl("c2s_set_time"));

    public static final StreamCodec<RegistryFriendlyByteBuf, C2SSetTimePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            C2SSetTimePacket::time,
            C2SSetTimePacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Handler implements IPayloadHandler<C2SSetTimePacket> {
        @Override
        public void handle(@NotNull C2SSetTimePacket packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && InfinityClockMenu.canSetTime(player, packet.time())) {
                    //? if 1.21.1 {
                    /*player.getServer().getAllLevels().forEach(level -> {

                        long currentDayTime = level.getDayTime();
                        long currentDays = currentDayTime / 24000L;
                        long newTime = currentDays * 24000L + packet.time;
                        level.setDayTime(newTime);
                    });
                    *///?} else {
                    var server = player.level().getServer();
                    // 1.21.11 keeps day time per level, so every level is aligned directly
                    // (26.1 de-duplicated by the shared WorldClock instead).
                    server.getAllLevels().forEach(level -> level.setDayTime(
                            InfinityClockTimes.resolveSelectedDayTime(level.getDayTime(), packet.time())));
                    //?}
                }

            });
        }
    }



}
