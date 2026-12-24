package committee.nova.mods.avaritia.init;

import java.io.IOException;

import static committee.nova.mods.avaritia.init.MixinTargets.field;
import static committee.nova.mods.avaritia.init.MixinTargets.publicMethod;

final class JeiMixinTargets {
    private JeiMixinTargets() {}

    static boolean enabled(boolean client, boolean jei, boolean jade, MixinTargets classes)
            throws IOException, ClassNotFoundException {
        if (!client || !jei || !jade) return false;
        check(classes);
        return true;
    }

    static void check(MixinTargets classes) throws IOException, ClassNotFoundException {
        var hook = publicMethod(classes.api("mezz.jei.library.helpers.ModIdHelper", false), "getModNameForTooltip",
                "(Lmezz/jei/api/ingredients/ITypedIngredient;)Ljava/util/Optional;", false);
        if (hook.instructions.size() == 0) throw new IOException("JEI tooltip has no method body");
        publicMethod(classes.api("mezz.jei.api.ingredients.ITypedIngredient", true), "getType",
                "()Lmezz/jei/api/ingredients/IIngredientType;", false);
        field(classes.api("mezz.jei.api.constants.VanillaTypes", false), "ITEM_STACK",
                "Lmezz/jei/api/ingredients/IIngredientTypeWithSubtypes;", true);
        var config = classes.api("snownee.jade.api.config.IWailaConfig", true);
        publicMethod(config, "get", "()Lsnownee/jade/api/config/IWailaConfig;", true);
        publicMethod(config, "general", "()Lsnownee/jade/api/config/IWailaConfig$General;", false);
        publicMethod(classes.api("snownee.jade.api.config.IWailaConfig$General", true), "showItemModNameTooltip", "()Z", false);
    }
}
