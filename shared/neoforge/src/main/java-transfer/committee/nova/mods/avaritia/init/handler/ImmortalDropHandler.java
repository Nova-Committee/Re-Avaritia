package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.entity.ImmortalItemEntity;
import committee.nova.mods.avaritia.init.registry.ModEntityTypes;
import committee.nova.mods.avaritia.init.registry.ModTags;
import committee.nova.mods.avaritia.util.ImmortalDropTransfer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = Const.MOD_ID)
public final class ImmortalDropHandler {
    private ImmortalDropHandler() {
    }

    private static final Map<MinecraftServer, List<ItemEntity>> PENDING_DROPS = new IdentityHashMap<>();

    @SubscribeEvent
    public static void queueDrop(EntityJoinLevelEvent event) {
        // The producer releases its stack only after the engine accepts this spawn.
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item
                && !(item instanceof ImmortalItemEntity) && ImmortalDropTransfer.appliesTo(item, ModTags.IMMORTAL_ITEM)) {
            PENDING_DROPS.computeIfAbsent(level.getServer(), server -> new ArrayList<>()).add(item);
        }
    }

    @SubscribeEvent
    public static void convertDrops(ServerTickEvent.Pre event) {
        var queued = PENDING_DROPS.remove(event.getServer());
        if (queued == null) return;
        for (var item : queued) {
            if (item.level() instanceof ServerLevel level && item.isAlive() && !item.isRemoved()
                    && level.isLoaded(item.blockPosition()) && level.getEntity(item.getUUID()) == item
                    && ImmortalDropTransfer.appliesTo(item, ModTags.IMMORTAL_ITEM)) {
                var replacement = ImmortalItemEntity.create(ModEntityTypes.IMMORTAL.get(), level, item, item.getItem().copy());
                ImmortalDropTransfer.replace(item, replacement);
            }
        }
    }

    @SubscribeEvent
    public static void clearDrops(ServerStoppingEvent event) {
        PENDING_DROPS.remove(event.getServer());
    }
}
