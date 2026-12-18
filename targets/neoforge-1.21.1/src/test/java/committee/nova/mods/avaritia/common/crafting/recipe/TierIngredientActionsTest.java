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
