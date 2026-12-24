package committee.nova.mods.avaritia.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import snownee.jade.api.config.IWailaConfig;

/** Called only by the client hook after both tooltip APIs have been checked. */
public final class JeiTooltipDeduplication {
    private JeiTooltipDeduplication() {}

    public static boolean shouldSuppressItemModNameTooltip(ITypedIngredient<?> ingredient) {
        return ingredient != null && ingredient.getType() == VanillaTypes.ITEM_STACK
                && IWailaConfig.get().general().showItemModNameTooltip();
    }
}
