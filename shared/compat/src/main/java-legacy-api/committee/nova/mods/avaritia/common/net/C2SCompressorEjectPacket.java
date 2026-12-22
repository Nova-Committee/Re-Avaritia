package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.common.tile.CompressorParcel;
import committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if forge {
/*import net.minecraftforge.network.NetworkEvent;
*///?} else {
import committee.nova.mods.avaritia.api.common.net.PacketContext;
//?}

import java.util.function.Supplier;

/**
 * 中子压缩器弹出材料数据包
 * Description: 用于弹出配方材料的数据包
 * @author cnlimiter
 * Date: 2025/11/01
 * Version: 1.0
 */
public class C2SCompressorEjectPacket {
    private final BlockPos pos;

    public C2SCompressorEjectPacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
    }

    public C2SCompressorEjectPacket(BlockPos pos) {
        this.pos = pos;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
    }

    //? if forge {
    /*public void run(Supplier<NetworkEvent.Context> ctx) {
    *///?} else {
    public void run(Supplier<PacketContext> ctx) {
    //?}
        var context = ctx.get();
        context.enqueueWork(() -> apply(context.getSender()));
        context.setPacketHandled(true);
    }

    public void apply(ServerPlayer player) {
        if (player == null) return;
        Level level = player.level();
        if (!(player.containerMenu instanceof NeutronCompressorMenu menu)
                || !pos.equals(menu.getBlockPos()) || !level.hasChunkAt(pos)
                //? if <26.3 {
                /*|| !menu.stillValid(player) || !player.mayInteract(level, pos)) return;
                *///?} else {
                || !menu.stillValid(player) || !level.mayInteract(player, pos)) return;
                //?}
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
                    //? if <26.3 {
                    /*else player.drop(cluster, false);
                    *///?} else {
                    else player.drop(cluster, false, net.minecraft.util.Prediction.SERVER_ONLY);
                    //?}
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
