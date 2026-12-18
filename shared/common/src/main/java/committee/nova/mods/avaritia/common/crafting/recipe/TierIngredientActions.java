package committee.nova.mods.avaritia.common.crafting.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;

/** Recipe-local rules. Index refers to the unmirrored recipe, never to a player's menu. */
record TierIngredientActions(List<Rule> rules) {
    static final TierIngredientActions NONE = new TierIngredientActions(List.of());
    static final int MAX_SLOTS = 81;

    TierIngredientActions {
        rules = List.copyOf(rules);
        if (rules.size() > MAX_SLOTS) throw new IllegalArgumentException("Too many ingredient actions");
    }

    record Filter(Optional<Ingredient> item, int index) {
        static final Filter ALL = new Filter(Optional.empty(), -1);

        boolean matches(int position, ItemStack stack) {
            return (index == -1 || index == position) && (item.isEmpty() || item.get().test(stack));
        }
    }

    enum Kind { KEEP, DAMAGE, REPLACE, CONSUME }

    record Action(Kind type, int damage, Optional<TierActionReplacement> item) {
        ItemStack remainder(ItemStack input) {
            // The caller removes exactly one unit. Never mutate the inventory or return a whole stack.
            return switch (type) {
                case KEEP -> input.copyWithCount(1);
                case CONSUME -> ItemStack.EMPTY;
                case REPLACE -> item.orElseThrow().create();
                case DAMAGE -> {
                    var tool = input.copyWithCount(1);
                    if (!tool.isDamageableItem()) yield tool;
                    if (damage >= tool.getMaxDamage() - tool.getDamageValue()) yield ItemStack.EMPTY;
                    tool.setDamageValue(tool.getDamageValue() + damage);
                    yield tool;
                }
            };
        }
    }

    record Rule(Filter filter, Action action) {}

    boolean present() {
        return !rules.isEmpty();
    }

    // Template validation in 26.x requires bound components. An invalid replacement must never eat a tool.
    boolean validReplacements() {
        for (var rule : rules) {
            var item = rule.action.item;
            if (item.isPresent() && !item.get().valid()) return false;
        }
        return true;
    }

    static int checkedTier(int tier) {
        if (tier < 0) throw new IllegalArgumentException("Negative crafting tier: " + tier);
        return tier;
    }

    int wireTier(int tier) {
        // Only the wire representation may be negative. Check before any bytes are emitted.
        checkedTier(tier);
        return present() ? ~tier : tier;
    }

    void apply(List<ItemStack> remaining, int slot, int position, ItemStack stack) {
        if (stack.isEmpty()) return;
        for (var rule : rules) {
            if (rule.filter.matches(position, stack)) {
                remaining.set(slot, rule.action.remainder(stack));
                return;
            }
        }
    }

    void shaped(List<ItemStack> remaining, IntFunction<ItemStack> input, int stride, int left, int top,
                int width, int height, boolean mirrored) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int slot = (top + y) * stride + left + (mirrored ? width - x - 1 : x);
                apply(remaining, slot, y * width + x, input.apply(slot));
            }
        }
    }

    /** Complete bipartite assignment from recipe entry to real slot, including holes in the grid. */
    static int[] assignment(List<Ingredient> ingredients, int size, IntFunction<ItemStack> input) {
        int[] slots = new int[ingredients.size()];
        Arrays.fill(slots, -1);
        boolean[] seen = new boolean[slots.length];
        int count = 0;
        for (int slot = 0; slot < size; slot++) {
            if (input.apply(slot).isEmpty()) continue;
            Arrays.fill(seen, false);
            if (++count > slots.length || !assign(slot, ingredients, input, slots, seen)) return null;
        }
        return count == slots.length ? slots : null;
    }

    private static boolean assign(int slot, List<Ingredient> ingredients, IntFunction<ItemStack> input,
                                  int[] slots, boolean[] seen) {
        // Prefer a free entry first so identical ingredients keep their declaration order.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < slots.length; i++) {
                if (seen[i] || (slots[i] < 0) != (pass == 0) || !ingredients.get(i).test(input.apply(slot))) continue;
                seen[i] = true;
                if (slots[i] < 0 || assign(slots[i], ingredients, input, slots, seen)) {
                    slots[i] = slot;
                    return true;
                }
            }
        }
        return false;
    }
}
