package committee.nova.mods.avaritia.common.crafting.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import committee.nova.mods.avaritia.common.crafting.recipe.TierIngredientActions.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** KubeJS 6 serializes filters and actions on the same JSON object. */
final class TierActionCodecs {
    private TierActionCodecs() {}

    private static int integer(JsonObject json, String key, int fallback, int min, int max) {
        if (!json.has(key)) return fallback;
        var value = json.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            try {
                int result = value.getAsBigDecimal().intValueExact();
                if (result >= min && result <= max) return result;
            } catch (ArithmeticException | NumberFormatException ignored) {
                // The same diagnostic covers both a fractional and an out-of-range value.
            }
        }
        throw new JsonSyntaxException("Expected integer in [" + min + ", " + max + "] for " + key);
    }

    static int tier(JsonObject json) {
        return integer(json, "tier", 0, 0, Integer.MAX_VALUE);
    }

    static TierIngredientActions parse(JsonObject json) {
        var data = GsonHelper.getAsJsonArray(json, "ingredient_actions", null);
        boolean script = data == null || data.size() == 0;
        if (script) data = GsonHelper.getAsJsonArray(json, "kubejs:actions", null);
        if (data == null || data.size() == 0) return TierIngredientActions.NONE;
        if (data.size() > TierIngredientActions.MAX_SLOTS) throw new JsonSyntaxException("Too many ingredient actions");
        var rules = new ArrayList<Rule>();
        for (var element : data) {
            var object = GsonHelper.convertToJsonObject(element, "ingredient action");
            var filter = script ? object : GsonHelper.getAsJsonObject(object, "filter", new JsonObject());
            var action = script ? object : GsonHelper.getAsJsonObject(object, "action");
            int index = integer(filter, script ? "filter_index" : "index", -1, 0, TierIngredientActions.MAX_SLOTS - 1);
            String key = script ? "filter_ingredient" : "item";
            var ingredient = filter.has(key) ? Optional.of(Ingredient.fromJson(filter.get(key))) : Optional.<Ingredient>empty();
            String type = GsonHelper.getAsString(action, "type");
            Kind kind = switch (type) {
                case "keep", "kubejs:keep" -> Kind.KEEP;
                case "damage", "kubejs:damage" -> Kind.DAMAGE;
                case "replace", "kubejs:replace" -> Kind.REPLACE;
                case "consume", "kubejs:consume" -> Kind.CONSUME;
                default -> throw new JsonSyntaxException("Unknown ingredient action: " + type);
            };
            if (action.has("item") != (kind == Kind.REPLACE)) throw new JsonSyntaxException("Only replace actions require an item");
            int damage = integer(action, "damage", 1, 1, Integer.MAX_VALUE);
            var item = kind == Kind.REPLACE ? Optional.of(replacement(GsonHelper.getAsJsonObject(action, "item")))
                    : Optional.<ItemStack>empty();
            rules.add(new Rule(new Filter(ingredient, index), new Action(kind, damage, item.map(TierActionReplacement::new))));
        }
        return new TierIngredientActions(rules);
    }

    private static ItemStack replacement(JsonObject json) {
        int count = integer(json, "count", 1, 1, Integer.MAX_VALUE);
        var stack = ShapedRecipe.itemStackFromJson(json);
        if (json.has("nbt")) {
            try {
                stack.setTag(TagParser.parseTag(GsonHelper.getAsString(json, "nbt")));
            } catch (CommandSyntaxException error) {
                throw new JsonSyntaxException("Invalid replacement NBT", error);
            }
        }
        if (stack.isEmpty() || count > stack.getMaxStackSize()) throw new JsonSyntaxException("Invalid replacement stack");
        return stack;
    }

    static void validate(TierIngredientActions actions, List<Ingredient> inputs) {
        for (var rule : actions.rules()) {
            int index = rule.filter().index();
            if (index != -1 && (index < 0 || index >= inputs.size() || inputs.get(index).isEmpty())) {
                throw new JsonSyntaxException("Ingredient action index " + index + " does not select a recipe ingredient");
            }
        }
    }

    static void write(FriendlyByteBuf buffer, TierIngredientActions actions) {
        if (!actions.present()) return;
        buffer.writeVarInt(actions.rules().size());
        for (var rule : actions.rules()) {
            buffer.writeVarInt(rule.filter().index());
            buffer.writeBoolean(rule.filter().item().isPresent());
            rule.filter().item().ifPresent(ingredient -> ingredient.toNetwork(buffer));
            buffer.writeEnum(rule.action().type());
            buffer.writeVarInt(rule.action().damage());
            rule.action().item().ifPresent(stack -> buffer.writeNbt(stack.value().save(new CompoundTag())));
        }
    }

    static TierIngredientActions read(FriendlyByteBuf buffer, int tier) {
        if (tier >= 0) return TierIngredientActions.NONE;
        int size = buffer.readVarInt();
        if (size < 1 || size > TierIngredientActions.MAX_SLOTS) throw new JsonSyntaxException("Invalid action count");
        var rules = new ArrayList<Rule>(size);
        for (int i = 0; i < size; i++) {
            int index = buffer.readVarInt();
            var ingredient = buffer.readBoolean() ? Optional.of(Ingredient.fromNetwork(buffer)) : Optional.<Ingredient>empty();
            Kind type = buffer.readEnum(Kind.class);
            int damage = buffer.readVarInt();
            if (damage < 1) throw new JsonSyntaxException("Invalid ingredient damage");
            Optional<ItemStack> item = Optional.empty();
            if (type == Kind.REPLACE) {
                var tag = buffer.readNbt();
                var stack = tag == null ? ItemStack.EMPTY : ItemStack.of(tag);
                if (stack.isEmpty() || stack.getCount() > stack.getMaxStackSize()) throw new JsonSyntaxException("Invalid replacement stack");
                item = Optional.of(stack);
            }
            rules.add(new Rule(new Filter(ingredient, index), new Action(type, damage, item.map(TierActionReplacement::new))));
        }
        return new TierIngredientActions(rules);
    }
}
