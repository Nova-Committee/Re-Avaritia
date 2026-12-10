package committee.nova.mods.avaritia.init.compat.curios;

import committee.nova.mods.avaritia.common.item.tools.crystal.CrystalShovelItem;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;


/** 为物品附加Curios能力，以及其他与Curios强相关的功能 */
public class AvaritiaCuriosPlugin {

    // 为物品附加饰品能力
    public static void registerCapabilities(final RegisterCapabilitiesEvent evt) {
        // 水晶铲子
        evt.registerItem(
                CuriosCapability.ITEM,
                (stack, context) -> new ICurio() {
                    @Override
                    public ItemStack getStack() {
                        return stack; // 必须返回传入的stack
                    }

                    @Override
                    public void curioTick(SlotContext slotContext) {
                        LivingEntity entity = slotContext.entity();
                        if (entity instanceof Player player && !player.level().isClientSide) {
                            CrystalShovelItem.applyPassiveEffects(player);
                        }
                    }
                },
                ModItems.crystal_shovel
        );
    }
}
