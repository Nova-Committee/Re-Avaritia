package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.iface.ITileIO;
import committee.nova.mods.avaritia.core.io.SideConfiguration;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if forge {
/*import net.minecraftforge.network.NetworkEvent;
*///?} else {
import committee.nova.mods.avaritia.api.common.net.PacketContext;
//?}

import java.util.function.Supplier;

/**
 * 方块配置更新数据包
 * Description: 客户端发送方块配置更新到服务端
 * @author cnlimiter
 * Date: 2025/11/01
 * Version: 1.0
 */
public class C2SSideConfigPacket {
    private final BlockPos pos;
    private final SideConfiguration sideConfig;

    public C2SSideConfigPacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.sideConfig = SideConfiguration.fromNetwork(buf);
    }

    public C2SSideConfigPacket(BlockPos pos, SideConfiguration sideConfig) {
        this.pos = pos;
        this.sideConfig = sideConfig;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        this.sideConfig.toNetwork(buf);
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
            if (player == null || !(player.containerMenu instanceof committee.nova.mods.avaritia.api.common.menu.BaseTileMenu<?> menu)
                    || !menu.getBlockPos().equals(pos) || !menu.stillValid(player)
                    || !player.level().hasChunkAt(pos) || !player.level().mayInteract(player, pos)) return;
            //?} else {
            /*if (player == null || !(player.containerMenu instanceof committee.nova.mods.avaritia.api.common.menu.BaseTileMenu<?> menu)
                    || !menu.getBlockPos().equals(pos) || !menu.stillValid(player)
                    || !player.level().hasChunkAt(pos) || !player.mayInteract(player.level(), pos)) return;
            *///?}
            if (player.level() instanceof ServerLevel level) {
                BlockEntity tile = level.getBlockEntity(this.pos);

                if (tile instanceof ITileIO tileIO) {
                    //? if forge {
                    /*// 验证玩家是否有权限配置这个方块
                    if (level.getBlockEntity(this.pos) == null) {
                        return; // 没有权限
                    }
                    *///?}
                    // 应用新的配置
                    tileIO.setSideConfiguration(sideConfig);

                    Const.LOGGER.debug("方块配置已更新");

                    // 标记方块实体为已更改，触发保存
                    tileIO.setIOChange();

                    // 同步给附近的所有玩家
                    NetworkHandler.sendSideConfigSync(level, pos, sideConfig);
                }
            }

        });
        ctx.get().setPacketHandled(true);
    }
}
