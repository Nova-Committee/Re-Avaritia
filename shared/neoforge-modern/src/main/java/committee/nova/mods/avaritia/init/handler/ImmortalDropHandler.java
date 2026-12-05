package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.entity.ImmortalItemEntity;
import committee.nova.mods.avaritia.init.registry.ModEntityTypes;
import committee.nova.mods.avaritia.init.registry.ModTags;
import committee.nova.mods.avaritia.util.ImmortalDropTransfer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = Const.MOD_ID)
public final class ImmortalDropHandler {
    private ImmortalDropHandler() {
    }

    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Pre event) {
        // The producer must receive a successful spawn before it releases the inventory stack.
        if (!(event.getEntity() instanceof ItemEntity item) || item instanceof ImmortalItemEntity
                || !(item.level() instanceof ServerLevel level) || !ImmortalDropTransfer.appliesTo(item, ModTags.IMMORTAL_ITEM)) {
            return;
        }

        ImmortalItemEntity replacement = ImmortalItemEntity.create(ModEntityTypes.IMMORTAL.get(), level, item, item.getItem().copy());
        if (ImmortalDropTransfer.replace(item, replacement)) {
            event.setCanceled(true);
        }
    }
}
