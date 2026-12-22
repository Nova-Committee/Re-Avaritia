package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.CompressorParcel;
import committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=26.3 {
import net.minecraft.util.Prediction;
//?}
import net.minecraft.world.item.ItemStack;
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
public record C2SCompressorEjectPacket(BlockPos pos) implements CustomPacketPayload {
    public static final Type<C2SCompressorEjectPacket> TYPE = new Type<>(Const.rl("c2s_compressor_eject"));

    public static final StreamCodec<RegistryFriendlyByteBuf, C2SCompressorEjectPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            C2SCompressorEjectPacket::pos,
            C2SCompressorEjectPacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Handler implements IPayloadHandler<C2SCompressorEjectPacket> {
        @Override
        public void handle(@NotNull C2SCompressorEjectPacket packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) packet.apply(player);
            });
        }
    }

    public void apply(ServerPlayer player) {
        if (player == null || !(player.level() instanceof ServerLevel level)) return;
        if (!(player.containerMenu instanceof NeutronCompressorMenu menu)
                || !pos.equals(menu.getBlockPos()) || !level.hasChunkAt(pos)
                || !menu.stillValid(player) || !level.mayInteract(player, pos)) return;
        if (!(level.getBlockEntity(pos) instanceof NeutronCompressorTile compressor)) return;

        if (compressor.isRecipeLocked()) {
            player.sendSystemMessage(Component.translatable("tooltip.avaritia.compressor_eject.message_1"));
            return;
        }
        if (compressor.getMaterialCount() > 0) {
            ItemStack materialStack = compressor.getMaterialStack();
            if (!materialStack.isEmpty()) {
                var clusters = CompressorParcel.eject(level, materialStack, compressor.getMaterialCount());
                if (clusters.isEmpty() || clusters.get(0).isEmpty()) return;
                compressor.clearMaterials();
                for (var cluster : clusters) {
                    int free = player.getInventory().getFreeSlot();
                    if (free >= 0) player.getInventory().setItem(free, cluster);
                    //? if >=26.3 {
                    else player.drop(cluster, false, Prediction.SERVER_ONLY);
                    //?} else {
                    /*else player.drop(cluster, false);
                    *///?}
                }

                // 发送成功消息
                player.sendSystemMessage(Component.translatable("tooltip.avaritia.compressor_eject.message_2"));
            }
        } else if (compressor.hasMaterialStack()) {
            compressor.clearMaterials();
        } else {
            // 没有材料可弹出
            player.sendSystemMessage(Component.translatable("tooltip.avaritia.compressor_eject.message_3"));
        }
    }
}
