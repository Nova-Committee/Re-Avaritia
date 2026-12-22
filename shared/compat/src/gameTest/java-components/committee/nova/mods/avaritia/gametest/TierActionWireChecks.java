package committee.nova.mods.avaritia.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import committee.nova.mods.avaritia.common.crafting.recipe.ShapedTableCraftingRecipe;
import committee.nova.mods.avaritia.common.crafting.recipe.ShapelessTableCraftingRecipe;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** Verify actual recipe codecs with bound tags and default item components. */
final class TierActionWireChecks {
    private static JsonObject definition(boolean shaped, boolean actions, String item) {
        String inputs = shaped ? "\"pattern\":[\"A A\"],\"key\":{\"A\":" + item + "}"
                : "\"ingredients\":[" + item + "," + item + "]";
        var json = JsonParser.parseString("{" + inputs + ",\"result\":{\"id\":\"minecraft:emerald\"}}").getAsJsonObject();
        if (actions) json.add("ingredient_actions", JsonParser.parseString("""
                [{"filter":{"index":0},"action":{"type":"replace","item":{"id":"minecraft:clay_ball"}}}]
                """));
        return json;
    }

    static void check(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        var item = Ingredient.CODEC.encodeStart(ops, Ingredient.of(Items.STICK)).getOrThrow().toString();
        var a = ShapedTableCraftingRecipe.Serializer.CODEC.codec();
        var b = ShapelessTableCraftingRecipe.Serializer.CODEC.codec();
        for (boolean enabled : List.of(false, true)) {
            for (Number tier : List.of(-1, Integer.MIN_VALUE, -0.5, 1.5, 4294967296L)) {
                var shape = definition(true, enabled, item);
                var list = definition(false, enabled, item);
                shape.addProperty("tier", tier);
                list.addProperty("tier", tier);
                helper.assertTrue(a.parse(ops, shape).error().isPresent() && b.parse(ops, list).error().isPresent(),
                        "invalid tier accepted: " + tier);
            }
        }
        for (Number index : List.of(1, 80, 0.5, 4294967296L)) {
            var shape = definition(true, true, item);
            var list = definition(false, true, item);
            for (var json : List.of(shape, list)) {
                json.getAsJsonArray("ingredient_actions").get(0).getAsJsonObject().getAsJsonObject("filter").addProperty("index", index);
            }
            helper.assertTrue(a.parse(ops, shape).error().isPresent(), "invalid shaped index: " + index);
            helper.assertTrue(b.parse(ops, list).error().isPresent() == !index.equals(1), "shapeless index: " + index);
        }
        var shaped = ShapedTableCraftingRecipe.Serializer.STREAM_CODEC;
        var shapeless = ShapelessTableCraftingRecipe.Serializer.STREAM_CODEC;
        for (int flags = 0; flags < 4; flags++) {
            var shape = a.parse(ops, definition(true, (flags & 1) != 0, item)).getOrThrow();
            var list = b.parse(ops, definition(false, (flags & 2) != 0, item)).getOrThrow();
            var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
            var replay = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
            try {
                shaped.encode(bytes, shape);
                int end = bytes.writerIndex();
                shapeless.encode(bytes, list);
                var first = shaped.decode(bytes);
                helper.assertTrue(bytes.readerIndex() == end, "shaped recipe boundary");
                var second = shapeless.decode(bytes);
                helper.assertTrue(!bytes.isReadable(), "shapeless recipe boundary");
                shaped.encode(replay, first);
                shapeless.encode(replay, second);
                helper.assertTrue(bytes.slice(0, bytes.writerIndex()).equals(replay), "lost ingredient action on sync");
            } finally {
                bytes.release();
                replay.release();
            }
        }
    }
}
