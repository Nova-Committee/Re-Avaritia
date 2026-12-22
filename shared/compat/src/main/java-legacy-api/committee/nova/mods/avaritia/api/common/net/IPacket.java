package committee.nova.mods.avaritia.api.common.net;

import net.minecraft.network.FriendlyByteBuf;
//? if forge {
/*import net.minecraftforge.network.NetworkEvent;
*///?} else {
import committee.nova.mods.avaritia.api.common.net.PacketContext;
//?}

import java.util.function.Supplier;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 12:57
 * Version: 1.0
 */
public abstract class IPacket<T extends IPacket<T>> {

    public IPacket() {
    }

    public abstract T read(FriendlyByteBuf buf);

    public abstract void write(T msg, FriendlyByteBuf buf);

    //? if forge {
    /*public abstract void run(T msg, Supplier<NetworkEvent.Context> ctx);
    *///?} else {
    public abstract void run(T msg, Supplier<PacketContext> ctx);
    //?}
}
