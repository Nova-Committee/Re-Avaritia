package committee.nova.mods.avaritia.common.net.channel;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.container.DummyChannelContainer.Entry;
import committee.nova.mods.avaritia.common.container.DummyChannelContainer.Kind;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.ContainerInput;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

/** The slot bounds the active grid. The resource, including components, identifies the selection. */
public record C2SChannelClickPack(int containerId, int visibleSlot, int button, ContainerInput input,
                                  Kind kind, ItemResource item, FluidResource fluid) implements CustomPacketPayload {
    public static final Type<C2SChannelClickPack> TYPE = new Type<>(Const.rl("c2s_tesseract_click"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SChannelClickPack> STREAM_CODEC = StreamCodec.of(
            (buffer, click) -> {
                buffer.writeVarInt(click.containerId);
                buffer.writeVarInt(click.visibleSlot);
                buffer.writeVarInt(click.button);
                buffer.writeByte(click.input.ordinal());
                buffer.writeByte(click.kind.ordinal());
                if (click.kind == Kind.ITEM) ItemResource.STREAM_CODEC.encode(buffer, click.item);
                if (click.kind == Kind.FLUID) FluidResource.STREAM_CODEC.encode(buffer, click.fluid);
            }, buffer -> {
                int container = buffer.readVarInt();
                int slot = buffer.readVarInt();
                int button = buffer.readVarInt();
                int action = buffer.readUnsignedByte();
                int resource = buffer.readUnsignedByte();
                if (action >= ContainerInput.values().length || resource >= Kind.values().length) {
                    throw new io.netty.handler.codec.DecoderException("Invalid Tesseract click");
                }
                var input = ContainerInput.values()[action];
                var kind = Kind.values()[resource];
                return new C2SChannelClickPack(container, slot, button, input, kind,
                        kind == Kind.ITEM ? ItemResource.STREAM_CODEC.decode(buffer) : ItemResource.EMPTY,
                        kind == Kind.FLUID ? FluidResource.STREAM_CODEC.decode(buffer) : FluidResource.EMPTY);
            });

    public C2SChannelClickPack(int containerId, int slot, int button, ContainerInput input, Entry entry) {
        this(containerId, slot, button, input, entry.kind(), entry.item(), entry.fluid());
    }

    @Override public Type<C2SChannelClickPack> type() { return TYPE; }

    public static void handle(C2SChannelClickPack packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var menu = ChannelPayloadGuard.storage(context, packet.containerId);
            if (menu != null) menu.clickResource(packet);
        });
    }
}
