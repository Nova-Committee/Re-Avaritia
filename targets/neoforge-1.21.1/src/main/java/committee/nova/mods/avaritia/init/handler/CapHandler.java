package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.iface.item.IItemCapability;
import committee.nova.mods.avaritia.common.tile.TierCraftFeedHandler;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

/**
 * CapHandler
 *
 * @author cnlimiter
 * @version 1.0
 * @description
 * @date 2024/4/7 1:48
 */
@EventBusSubscriber(modid = Const.MOD_ID)
public class CapHandler {
    @SubscribeEvent
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (Holder<Item> entry : ModItems.ITEMS.getEntries()) {
            Item item = entry.value();
            if (item instanceof IItemCapability iItemCapability) {
                iItemCapability.attachCapabilities(event);
            }
        }

        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModTileEntities.compressed_chest_tile.get(),
                (be, side) -> new InvWrapper(be)
        );

        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModTileEntities.INFINITY_CHEST_TILE.get(),
                (be, side) -> be
        );

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModTileEntities.mod_craft_tile.get(),
                (tile, side) -> tile.feed.enabled() ? new TierCraftFeedHandler(tile) : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModTileEntities.neutron_collector_tile.get(),
                (tile, side) -> side == null ? new InvWrapper(tile) : new SidedInvWrapper(tile, side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModTileEntities.neutron_compressor_tile.get(),
                (tile, side) -> tile.inputView(side));
    }
}
