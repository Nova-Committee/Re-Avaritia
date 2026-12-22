package committee.nova.mods.avaritia.common.net;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import committee.nova.mods.avaritia.api.common.net.PacketContext;

import java.util.function.Supplier;

/**
 * C2SJEIGhostPacket
 *
 * @author cnlimiter
 * @version 1.0
 * @description
 * @date 2024/3/28 14:02
 */
public class C2SItemFilterPack {
    private static final RegistryOps<Tag> STACK_OPS = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
            .createSerializationContext(NbtOps.INSTANCE);

    private final int action;
    private final ItemStack stack;

    public C2SItemFilterPack(FriendlyByteBuf buf) {
        this.action = buf.readInt();
        CompoundTag tag = buf.readNbt();
        this.stack = tag == null ? ItemStack.EMPTY
                : ItemStack.OPTIONAL_CODEC.parse(STACK_OPS, tag).result().orElse(ItemStack.EMPTY);
    }

    public C2SItemFilterPack(int action, ItemStack stack) {
        this.action = action;
        this.stack = stack;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(action);
        buf.writeNbt(encodeFilter(this.stack));
    }

    static CompoundTag encodeFilter(ItemStack stack) {
        return (CompoundTag) ItemStack.OPTIONAL_CODEC.encodeStart(STACK_OPS, stack).getOrThrow(IllegalArgumentException::new);
    }

    public void run(Supplier<PacketContext> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && ToolFilterStorage.apply(player.getMainHandItem(), stack, action)) {
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
