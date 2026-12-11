package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.AECapabilities;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class Ae2Compatibility {
    private Ae2Compatibility() {}

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.ME_STORAGE, ModTileEntities.INFINITY_CHEST_TILE.get(),
                (tile, side) -> tile.getLevel() instanceof ServerLevel ? new AvaritiaMEStorage(tile) : null);
        event.registerBlockEntity(AECapabilities.ME_STORAGE, ModTileEntities.tesseract_tile.get(),
                (tile, side) -> tile.getLevel() instanceof ServerLevel ? new AvaritiaMEStorage(tile) : null);
    }
}
