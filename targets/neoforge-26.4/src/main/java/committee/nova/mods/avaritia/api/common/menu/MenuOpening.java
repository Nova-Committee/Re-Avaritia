package committee.nova.mods.avaritia.api.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.function.Consumer;

/** Keep each opening's extra data local to that request, including for shared block entities. */
public final class MenuOpening {
    private MenuOpening() {}

    public static MenuProvider at(MenuProvider provider, BlockPos pos) {
        return withData(provider, buffer -> buffer.writeBlockPos(pos));
    }

    public static MenuProvider withData(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> writer) {
        return new SimpleMenuProvider(provider, provider.getDisplayName()) {
            @Override
            public boolean shouldTriggerClientSideContainerClosingOnOpen() {
                return provider.shouldTriggerClientSideContainerClosingOnOpen();
            }

            @Override
            public void writeClientSideData(ServerPlayer player, AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
                provider.writeClientSideData(player, menu, buffer);
                writer.accept(buffer);
            }
        };
    }
}
