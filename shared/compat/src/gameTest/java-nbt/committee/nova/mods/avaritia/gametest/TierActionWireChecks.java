package committee.nova.mods.avaritia.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import committee.nova.mods.avaritia.common.crafting.recipe.ShapedTableCraftingRecipe;
import committee.nova.mods.avaritia.common.crafting.recipe.ShapelessTableCraftingRecipe;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Exercise the 1.20.1 serializer with both flat KubeJS 6 and nested data pack rules. */
final class TierActionWireChecks {
    private static JsonObject definition(boolean shaped, boolean actions) {
        var json = JsonParser.parseString(shaped ? """
                {"pattern":["A A"],"key":{"A":{"item":"minecraft:stick"}},"result":{"item":"minecraft:emerald"}}
                """ : """
                {"ingredients":[{"item":"minecraft:stick"},{"item":"minecraft:stick"}],"result":{"item":"minecraft:emerald"}}
                """).getAsJsonObject();
        if (actions) json.add("kubejs:actions", JsonParser.parseString("""
                [{"filter_index":0,"type":"replace","item":{"item":"minecraft:clay_ball","nbt":"{test:1}"}}]
                """));
        return json;
    }

    private static void rejects(GameTestHelper helper, Runnable parse) {
        try {
            parse.run();
        } catch (JsonSyntaxException expected) {
            return;
        }
        helper.fail("illegal tier or action accepted");
    }

    static void check(GameTestHelper helper) {
        var id = new ResourceLocation("avaritia_gametest", "actions");
        var shaped = new ShapedTableCraftingRecipe.Serializer();
        var shapeless = new ShapelessTableCraftingRecipe.Serializer();
        for (boolean enabled : List.of(false, true)) {
            for (Number tier : List.of(-1, Integer.MIN_VALUE, -0.5, 1.5, 4294967296L)) {
                var shape = definition(true, enabled);
                var list = definition(false, enabled);
                shape.addProperty("tier", tier);
                list.addProperty("tier", tier);
                rejects(helper, () -> shaped.fromJson(id, shape));
                rejects(helper, () -> shapeless.fromJson(id, list));
            }
        }
        for (Number index : List.of(1, 80, 0.5, 4294967296L)) {
            var shape = definition(true, true);
            var list = definition(false, true);
            for (var json : List.of(shape, list)) {
                json.getAsJsonArray("kubejs:actions").get(0).getAsJsonObject().addProperty("filter_index", index);
            }
            rejects(helper, () -> shaped.fromJson(id, shape));
            if (index.equals(1)) shapeless.fromJson(id, list);
            else rejects(helper, () -> shapeless.fromJson(id, list));
        }
        for (int flags = 0; flags < 4; flags++) {
            var shape = shaped.fromJson(id, definition(true, (flags & 1) != 0));
            var list = shapeless.fromJson(id, definition(false, (flags & 2) != 0));
            var bytes = new FriendlyByteBuf(Unpooled.buffer());
            var replay = new FriendlyByteBuf(Unpooled.buffer());
            try {
                shaped.toNetwork(bytes, shape);
                int end = bytes.writerIndex();
                shapeless.toNetwork(bytes, list);
                var first = shaped.fromNetwork(id, bytes);
                helper.assertTrue(bytes.readerIndex() == end, "shaped recipe boundary");
                var second = shapeless.fromNetwork(id, bytes);
                helper.assertTrue(!bytes.isReadable(), "shapeless recipe boundary");
                if ((flags & 1) == 0) {
                    replay.writeVarInt(3);
                    replay.writeVarInt(1);
                    shape.getIngredients().forEach(i -> i.toNetwork(replay));
                    replay.writeItem(shape.getResultItem(helper.getLevel().registryAccess()));
                    replay.writeVarInt(0);
                    replay.writeBoolean(false);
                } else shaped.toNetwork(replay, first);
                if ((flags & 2) == 0) {
                    replay.writeVarInt(2);
                    list.getIngredients().forEach(i -> i.toNetwork(replay));
                    replay.writeItem(list.getResultItem(helper.getLevel().registryAccess()));
                    replay.writeVarInt(0);
                } else shapeless.toNetwork(replay, second);
                helper.assertTrue(bytes.slice(0, bytes.writerIndex()).equals(replay), "legacy bytes or synced rules changed");
            } finally {
                bytes.release();
                replay.release();
            }
        }
    }
}
