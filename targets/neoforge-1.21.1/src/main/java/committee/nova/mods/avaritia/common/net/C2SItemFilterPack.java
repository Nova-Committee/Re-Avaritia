package committee.nova.mods.avaritia.common.net;

import committee.nova.mods.avaritia.Const;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import org.jetbrains.annotations.NotNull;

/** Serverbound edits to a held tool's registry-keyed custom-data filters. */
public record C2SItemFilterPack(ItemStack stack, int action) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<C2SItemFilterPack> TYPE = new CustomPacketPayload.Type<>(Const.rl("c2s_item_filter"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SItemFilterPack> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC,
            C2SItemFilterPack::stack,
            ByteBufCodecs.INT,
            C2SItemFilterPack::action,
            C2SItemFilterPack::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Handler implements IPayloadHandler<C2SItemFilterPack> {
        @Override
        public void handle(@NotNull C2SItemFilterPack packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                        && ToolFilterStorage.apply(player.getMainHandItem(), packet.stack(), packet.action())) {
                    player.getInventory().setChanged();
                    player.containerMenu.broadcastChanges();
                }
            });
        }
    }
}
