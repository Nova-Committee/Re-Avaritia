package committee.nova.mods.avaritia.common.crafting.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.common.crafting.recipe.TierIngredientActions.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Locale;

/** KubeJS 7/8 emit a nested action and slot filter. No script classes are needed to read them. */
final class TierActionCodecs {
    private static final Codec<Kind> TYPE = Codec.STRING.comapFlatMap(id -> {
        String name = id.startsWith("kubejs:") ? id.substring(7) : id;
        for (var kind : Kind.values()) {
            if (kind.name().toLowerCase(Locale.ROOT).equals(name)) return DataResult.success(kind);
        }
        return DataResult.error(() -> "Unknown tier ingredient action: " + id);
    }, kind -> kind.name().toLowerCase(Locale.ROOT));
    private static final Codec<Filter> FILTER = RecordCodecBuilder.create(b -> b.group(
            Ingredient.CODEC.optionalFieldOf("item").forGetter(Filter::item),
            Codec.intRange(0, 80).optionalFieldOf("index", -1).forGetter(Filter::index)
    ).apply(b, Filter::new));
    private static final Codec<Action> ACTION = RecordCodecBuilder.<Action>create(b -> b.group(
            TYPE.fieldOf("type").forGetter(Action::type),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("damage", 1).forGetter(Action::damage),
            ItemStack.CODEC.optionalFieldOf("item").forGetter(Action::item)
    ).apply(b, Action::new)).validate(action -> {
        if ((action.type() == Kind.REPLACE) != action.item().isPresent()) {
            return DataResult.error(() -> "Only replace actions require an item");
        }
        if (action.item().isPresent()) {
            var item = action.item().get();
            if (item.isEmpty() || item.getCount() > item.getMaxStackSize()) {
                return DataResult.error(() -> "Invalid replacement stack");
            }
        }
        return DataResult.success(action);
    });
    private static final Codec<Rule> RULE = RecordCodecBuilder.create(b -> b.group(
            FILTER.optionalFieldOf("filter", Filter.ALL).forGetter(Rule::filter),
            ACTION.fieldOf("action").forGetter(Rule::action)
    ).apply(b, Rule::new));
    private static final Codec<List<Rule>> RULES = RULE.listOf(0, TierIngredientActions.MAX_SLOTS);
    static final MapCodec<TierIngredientActions> FIELDS = RecordCodecBuilder.mapCodec(b -> b.group(
            RULES.optionalFieldOf("ingredient_actions", List.of()).forGetter(TierIngredientActions::rules),
            RULES.optionalFieldOf("kubejs:ingredient_actions", List.of()).forGetter(a -> List.of())
    ).apply(b, (data, script) -> new TierIngredientActions(data.isEmpty() ? script : data)));
    static final StreamCodec<RegistryFriendlyByteBuf, TierIngredientActions> STREAM = ByteBufCodecs
            .fromCodecWithRegistries(RULES.xmap(TierIngredientActions::new, TierIngredientActions::rules));

    private TierActionCodecs() {}
}
