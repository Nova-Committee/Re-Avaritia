package committee.nova.mods.avaritia.common.item.resources;

import committee.nova.mods.avaritia.init.registry.ModRarities;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2024/12/19 23:57
 * @Description:
 */
public class EnhancementCoreItem extends ResourceItem{
    public EnhancementCoreItem() {
        //? if neoforge {
        super(ModRarities.LEGEND.getValue(),  true);
        //?} else {
        /*super(ModRarities.LEGEND, true);
        *///?}
    }
}
