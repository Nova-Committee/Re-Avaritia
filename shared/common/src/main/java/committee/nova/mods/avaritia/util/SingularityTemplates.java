package committee.nova.mods.avaritia.util;

import committee.nova.mods.avaritia.core.singularity.Singularity;
import committee.nova.mods.avaritia.core.singularity.SingularityReloadListener;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Predicate;

public final class SingularityTemplates {
    private static volatile List<ItemStack> templates;

    private SingularityTemplates() {
    }

    public static List<ItemStack> get(Predicate<Singularity> enabled) {
        var current = templates;
        if (current == null) {
            synchronized (SingularityTemplates.class) {
                current = templates;
                if (current == null) {
                    current = SingularityReloadListener.INSTANCE.getAllSingularities().values().stream()
                            .filter(enabled).map(SingularityUtils::getItemForSingularity).toList();
                    templates = current;
                }
            }
        }
        return current;
    }

    public static synchronized void invalidate() {
        templates = null;
    }

    public static boolean hasExactCount(int size, IntFunction<ItemStack> slot, int expected) {
        int count = 0;
        for (int i = 0; i < size; i++) {
            if (!slot.apply(i).isEmpty() && ++count > expected) return false;
        }
        return count == expected;
    }
}
