package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.AECapabilities;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.core.chest.ServerChestManager;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

public final class Ae2Compatibility {
    private Ae2Compatibility() {
    }

    public static void install(IEventBus modBus) {
        modBus.addListener(Ae2Compatibility::register);
        NeoForge.EVENT_BUS.addListener(Ae2Compatibility::loadStorage);
    }

    private static void loadStorage(ServerStartingEvent event) {
        // Finish legacy imports before the first AE2 read can be used as a quote.
        ServerChestManager.get(event.getServer());
        ServerChannelManager.getInstance();
    }

    private static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.ME_STORAGE, ModTileEntities.INFINITY_CHEST_TILE.get(),
                (tile, side) -> new AvaritiaMEStorage(tile));
        event.registerBlockEntity(AECapabilities.ME_STORAGE, ModTileEntities.TESSERACT_TILE.get(),
                (tile, side) -> new AvaritiaMEStorage(tile));
    }
}
