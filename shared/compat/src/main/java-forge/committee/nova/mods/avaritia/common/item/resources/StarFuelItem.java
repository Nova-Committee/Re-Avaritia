package committee.nova.mods.avaritia.common.item.resources;

import committee.nova.mods.avaritia.init.registry.ModRarities;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
//? if 1.21.1 {
import org.jetbrains.annotations.NotNull;
//?}
import org.jetbrains.annotations.Nullable;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/5/18 17:30
 * Version: 1.0
 */
public class StarFuelItem extends ResourceItem {


    public static final int BURN_TIME = Integer.MAX_VALUE;

    public StarFuelItem() {
        super(ModRarities.RARE, true, new Properties().stacksTo(16));
    }

    @Override
    //? if forge {
    /*public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
    *///?} else {
    public int getBurnTime(@NotNull ItemStack stack, @Nullable RecipeType<?> recipeType) {
    //?}
        return BURN_TIME;
    }

}
