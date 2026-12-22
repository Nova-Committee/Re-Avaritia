package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if forge {
/*import net.minecraftforge.network.NetworkEvent;
*///?} else {
import committee.nova.mods.avaritia.api.common.net.PacketContext;
//?}

import java.util.function.Supplier;

/**
 * 中子压缩器锁定配方切换数据包
 * Description: 用于切换锁定配方状态的数据包
 * @author cnlimiter
 * Date: 2025/11/01
 * Version: 1.0
 */
public class C2SCompressorLockPacket {
    private BlockPos pos;
    private boolean lockState;

    public C2SCompressorLockPacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.lockState = buf.readBoolean();
    }

    public C2SCompressorLockPacket(BlockPos pos, boolean lockState) {
        this.pos = pos;
        this.lockState = lockState;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeBoolean(this.lockState);
    }

    //? if forge {
    /*public void run(Supplier<NetworkEvent.Context> ctx) {
    *///?} else {
    public void run(Supplier<PacketContext> ctx) {
    //?}
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            //? if forge {
            /*if (player == null) return;
            *///?} else if >=26.3 {
            if (player == null || !(player.containerMenu instanceof committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu menu)
                    || !menu.getBlockPos().equals(pos) || !menu.stillValid(player)
                    || !player.level().hasChunkAt(pos) || !player.level().mayInteract(player, pos)) return;
            //?} else {
            /*if (player == null || !(player.containerMenu instanceof committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu menu)
                    || !menu.getBlockPos().equals(pos) || !menu.stillValid(player)
                    || !player.level().hasChunkAt(pos) || !player.mayInteract(player.level(), pos)) return;
            *///?}

            Level level = player.level();
            BlockEntity tile = level.getBlockEntity(this.pos);

            if (tile instanceof NeutronCompressorTile compressor) {
                // 如果是锁定操作且当前有有效配方，则锁定
                if (this.lockState && compressor.hasRecipe() && compressor.hasMaterialStack()) {
                    compressor.setRecipeLock(true, compressor.getActiveRecipe());
                    player.sendSystemMessage(Component.translatable("tooltip.avaritia.compressor_lock.message_1"));
                }
                // 如果是解锁操作，则解锁
                else if (!this.lockState) {
                    compressor.setRecipeLock(false, null);
                    player.sendSystemMessage(Component.translatable("tooltip.avaritia.compressor_lock.message_2"));
                } else if (!compressor.hasMaterialStack()){
                    // 如果没有有效配方，则发送错误消息
                    player.sendSystemMessage(Component.translatable("tooltip.avaritia.compressor_lock.message_3"));
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
