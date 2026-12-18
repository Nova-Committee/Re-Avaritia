package committee.nova.mods.avaritia.common.crafting.recipe;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TierIngredientActionsTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final String SHAPED = """
            {"tier":1,"pattern":["AB"],"key":{"A":{"item":"minecraft:iron_pickaxe"},"B":{"item":"minecraft:melon"}},
             "result":{"id":"minecraft:melon_slice","count":9},
             "ingredient_actions":[{"filter":{"index":0},"action":{"type":"damage"}}]}
            """;

    private static final String SHAPELESS = """
            {"tier":1,"ingredients":[{"item":"minecraft:iron_pickaxe"},{"item":"minecraft:melon"}],
             "result":{"id":"minecraft:melon_slice","count":9},
             "ingredient_actions":[{"filter":{"index":0},"action":{"type":"damage"}}]}
            """;

    private static com.google.gson.JsonObject definition(String source, boolean actions) {
        var json = JsonParser.parseString(source).getAsJsonObject();
        if (!actions) json.remove("ingredient_actions");
        return json;
    }

    @Test
    void rejectInvalidTiersBeforeCreatingOrWritingEitherRecipe() {
        var ops = RegistryOps.create(JsonOps.INSTANCE, REGISTRIES);
        var shaped = ShapedTableCraftingRecipe.Serializer.CODEC.codec();
        var shapeless = ShapelessTableCraftingRecipe.Serializer.CODEC.codec();
        for (boolean actions : List.of(false, true)) {
            for (Number tier : List.of(-1, Integer.MIN_VALUE, -0.5, 1.5, 4294967296L)) {
                var a = definition(SHAPED, actions);
                var b = definition(SHAPELESS, actions);
                a.addProperty("tier", tier);
                b.addProperty("tier", tier);
                assertTrue(shaped.parse(ops, a).error().isPresent(), a::toString);
                assertTrue(shapeless.parse(ops, b).error().isPresent(), b::toString);
            }
        }
        var a = shaped.parse(ops, definition(SHAPED, false)).getOrThrow();
        var b = shapeless.parse(ops, definition(SHAPELESS, false)).getOrThrow();
        assertThrows(IllegalArgumentException.class, () -> new ShapedTableCraftingRecipe(a.pattern, a.result, -1, true));
        assertThrows(IllegalArgumentException.class, () -> new ShapelessTableCraftingRecipe(b.inputs, b.result, -1));
        assertThrows(IllegalArgumentException.class, () -> TierIngredientActions.NONE.wireTier(-1));
    }

    @Test
    void indicesMustSelectAnIngredientAfterTrimming() {
        var ops = RegistryOps.create(JsonOps.INSTANCE, REGISTRIES);
        var shaped = ShapedTableCraftingRecipe.Serializer.CODEC.codec();
        var shapeless = ShapelessTableCraftingRecipe.Serializer.CODEC.codec();
        for (String key : List.of("ingredient_actions", "kubejs:ingredient_actions")) {
            var a = SHAPED.replace("ingredient_actions", key).replace("AB", " A B ");
            var b = SHAPELESS.replace("ingredient_actions", key);
            for (String index : List.of("-1", "1.5", "3", "80", "81")) {
                assertTrue(shaped.parse(ops, JsonParser.parseString(a.replace(":0", ":" + index))).error().isPresent());
                assertTrue(shapeless.parse(ops, JsonParser.parseString(b.replace(":0", ":" + index))).error().isPresent());
            }
            assertTrue(shaped.parse(ops, JsonParser.parseString(a.replace(":0", ":1"))).error().isPresent());
            assertTrue(shapeless.parse(ops, JsonParser.parseString(b.replace(":0", ":2"))).error().isPresent());
            assertTrue(shaped.parse(ops, JsonParser.parseString(a.replace(":0", ":2"))).isSuccess());
            assertTrue(shapeless.parse(ops, JsonParser.parseString(b.replace(":0", ":1"))).isSuccess());
        }
    }

    @Test
    void consecutiveRecipesPreserveLegacyBytesAndBoundaries() {
        var ops = RegistryOps.create(JsonOps.INSTANCE, REGISTRIES);
        var shaped = ShapedTableCraftingRecipe.Serializer.STREAM_CODEC;
        var shapeless = ShapelessTableCraftingRecipe.Serializer.STREAM_CODEC;
        var input = TierInput.of(2, 1, List.of(new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.MELON)), 1);
        for (int tier : new int[]{0, 1, 4, Integer.MAX_VALUE}) {
            for (int flags = 0; flags < 4; flags++) {
                boolean first = (flags & 1) != 0, second = (flags & 2) != 0;
                var shape = definition(SHAPED, first);
                var list = definition(SHAPELESS, second);
                shape.addProperty("tier", tier);
                shape.addProperty("compatible", true);
                list.addProperty("tier", tier);
                var a = ShapedTableCraftingRecipe.Serializer.CODEC.codec().parse(ops, shape).getOrThrow();
                var b = ShapelessTableCraftingRecipe.Serializer.CODEC.codec().parse(ops, list).getOrThrow();
                var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
                var legacy = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
                try {
                    shaped.encode(buf, a);
                    int end = buf.writerIndex();
                    shapeless.encode(buf, b);
                    if (!first) {
                        ShapedRecipePattern.STREAM_CODEC.encode(legacy, a.pattern);
                        ItemStack.STREAM_CODEC.encode(legacy, a.result);
                        legacy.writeVarInt(tier);
                        legacy.writeBoolean(true);
                        assertEquals(legacy, buf.slice(0, end));
                    }
                    if (!second) {
                        legacy.clear();
                        legacy.writeVarInt(b.inputs.size());
                        for (var ingredient : b.inputs) Ingredient.CONTENTS_STREAM_CODEC.encode(legacy, ingredient);
                        ItemStack.STREAM_CODEC.encode(legacy, b.result);
                        legacy.writeVarInt(tier);
                        assertEquals(legacy, buf.slice(end, buf.writerIndex() - end));
                    }
                    var r1 = shaped.decode(buf);
                    assertEquals(end, buf.readerIndex());
                    var r2 = shapeless.decode(buf);
                    assertFalse(buf.isReadable());
                    assertEquals(tier, r1.tier);
                    assertTrue(r1.isCompatible());
                    assertEquals(tier, r2.tier);
                    assertEquals(first, !r1.getRemainingItems(input).get(0).isEmpty());
                    assertEquals(second, !r2.getRemainingItems(input).get(0).isEmpty());
                } finally {
                    legacy.release();
                    buf.release();
                }
            }
        }
    }

    @Test
    void offsetMirrorDamageAndBreakAfterNetworkRoundTrip() {
        var recipe = ShapedTableCraftingRecipe.Serializer.CODEC.codec()
                .parse(RegistryOps.create(JsonOps.INSTANCE, REGISTRIES), JsonParser.parseString(SHAPED)).getOrThrow();
        var stream = ShapedTableCraftingRecipe.Serializer.STREAM_CODEC;
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
        try {
            stream.encode(buf, recipe);
            recipe = stream.decode(buf);
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
        var tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamageValue(tool.getMaxDamage() - 2);
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("Knife"));
        var grid = List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.MELON), tool, ItemStack.EMPTY);
        var input = TierInput.of(3, 2, grid, 1);
        assertEquals(1, input.top());
        assertTrue(recipe.matches(input, null));
        assertEquals(9, recipe.assemble(input, REGISTRIES).getCount());
        var first = recipe.getRemainingItems(input);
        assertTrue(first.get(0).isEmpty());
        var next = first.get(1);
        assertEquals(tool.getMaxDamage() - 1, next.getDamageValue());
        assertEquals("Knife", next.getHoverName().getString());
        assertEquals(tool.getMaxDamage() - 2, tool.getDamageValue());
        var second = TierInput.of(2, 1, List.of(next, new ItemStack(Items.MELON)), 1);
        assertEquals(9, recipe.assemble(second, REGISTRIES).getCount());
        assertTrue(recipe.getRemainingItems(second).get(0).isEmpty());
    }

    @Test
    void shapelessUsesCompleteAssignmentAndOverridesOnlyTheSelectedRemainder() {
        String data = """
                {"ingredients":[[{"item":"minecraft:oak_planks"},{"item":"minecraft:birch_planks"}],
                    {"item":"minecraft:oak_planks"},{"item":"minecraft:water_bucket"},{"item":"minecraft:lava_bucket"}],
                 "result":{"id":"minecraft:diamond"},"ingredient_actions":[
                    {"filter":{"index":1},"action":{"type":"keep"}},
                    {"filter":{"item":{"item":"minecraft:water_bucket"}},"action":{"type":"replace","item":{"id":"minecraft:emerald"}}}]}
                """;
        var recipe = ShapelessTableCraftingRecipe.Serializer.CODEC.codec()
                .parse(RegistryOps.create(JsonOps.INSTANCE, REGISTRIES), JsonParser.parseString(data)).getOrThrow();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
        try {
            var stream = ShapelessTableCraftingRecipe.Serializer.STREAM_CODEC;
            stream.encode(buf, recipe);
            recipe = stream.decode(buf);
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
        var oak = new ItemStack(Items.OAK_PLANKS, 41);
        var input = TierInput.of(3, 2, List.of(oak, ItemStack.EMPTY, new ItemStack(Items.BIRCH_PLANKS),
                new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.WATER_BUCKET), ItemStack.EMPTY), 1);
        assertTrue(recipe.matches(input, null));
        var returned = recipe.getRemainingItems(input);
        assertEquals(41, oak.getCount());
        assertEquals(1, returned.get(0).getCount());
        assertTrue(returned.get(0).is(Items.OAK_PLANKS));
        assertTrue(returned.get(2).isEmpty());
        assertTrue(returned.get(3).is(Items.BUCKET));
        assertTrue(returned.get(4).is(Items.EMERALD));
    }

    @Test
    void repeatedIngredientsHaveStablePositionsAndCannotReuseTheSameSlot() {
        var inputs = List.of(Ingredient.of(Items.STONE), Ingredient.of(Items.STONE));
        var stacks = List.of(new ItemStack(Items.STONE), ItemStack.EMPTY, new ItemStack(Items.STONE));
        assertArrayEquals(new int[]{0, 2}, TierIngredientActions.assignment(inputs, 3, stacks::get));
        assertNull(TierIngredientActions.assignment(inputs, 2, stacks::get));
    }

    @Test
    void invalidActionsFailAtDecodeInsteadOfConsumingTheTool() {
        for (String body : List.of("\"damage\",\"damage\":0", "\"damage\",\"damage\":-1", "\"replace\"", "\"unknown\"")) {
            var result = ShapedTableCraftingRecipe.Serializer.CODEC.codec().parse(RegistryOps.create(JsonOps.INSTANCE, REGISTRIES),
                    JsonParser.parseString(SHAPED.replace("\"damage\"", body)));
            assertTrue(result.error().isPresent(), body);
        }
    }
}
