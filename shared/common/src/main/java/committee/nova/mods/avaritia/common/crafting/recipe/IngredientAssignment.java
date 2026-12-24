package committee.nova.mods.avaritia.common.crafting.recipe;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;

/** Matches one occupied slot per requirement, including overlapping tags and repeated ingredients. */
public final class IngredientAssignment {
    private IngredientAssignment() {}

    public static <I, S> boolean matches(List<I> required, List<S> inputs, BiPredicate<I, S> accepts) {
        if (required.size() != inputs.size()) return false;
        int[] owner = new int[inputs.size()];
        int[] visited = new int[inputs.size()];
        Arrays.fill(owner, -1);
        for (int i = 0; i < required.size(); i++) {
            if (!assign(i, required, inputs, accepts, owner, visited, i + 1)) return false;
        }
        return true;
    }

    // Move an earlier, broader match to another slot if a narrower predicate needs this one.
    private static <I, S> boolean assign(int i, List<I> required, List<S> inputs, BiPredicate<I, S> accepts,
                                         int[] owner, int[] visited, int pass) {
        for (int slot = 0; slot < inputs.size(); slot++) {
            if (visited[slot] == pass || !accepts.test(required.get(i), inputs.get(slot))) continue;
            visited[slot] = pass;
            if (owner[slot] == -1 || assign(owner[slot], required, inputs, accepts, owner, visited, pass)) {
                owner[slot] = i;
                return true;
            }
        }
        return false;
    }
}
