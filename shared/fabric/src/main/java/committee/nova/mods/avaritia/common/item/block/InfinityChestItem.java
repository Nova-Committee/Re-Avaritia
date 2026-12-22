package committee.nova.mods.avaritia.common.item.block;

//? if >=26.3 {
import committee.nova.mods.avaritia.init.registry.ModItems;
//?}
import committee.nova.mods.avaritia.init.registry.ModRarities;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/**
 * @author cnlimiter
 */
public class InfinityChestItem extends BlockItem {
    public InfinityChestItem(Block block) {
        //? if <26.3 {
        /*super(block, new Properties().rarity(ModRarities.LEGEND));
        *///?} else {
        super(block, ModItems.properties().rarity(ModRarities.LEGEND).useBlockDescriptionPrefix());
        //?}
    }

}
