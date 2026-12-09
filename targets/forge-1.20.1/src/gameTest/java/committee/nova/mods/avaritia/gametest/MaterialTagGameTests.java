package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MaterialTagGameTests {
    private MaterialTagGameTests() {
    }

    @GameTest(template = "portable_ui_empty")
    public static void commonMaterialIngredientsMatch(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(ModItems.infinity_nugget.get()).is(Tags.Items.NUGGETS), "Infinity nugget must match the common nugget tag");
        helper.assertTrue(new ItemStack(Items.IRON_INGOT).is(Tags.Items.INGOTS), "Iron must match the common ingot tag");
        var bannedUncraftingIngredients = ItemTags.create(new ResourceLocation("twilightforest", "banned_uncrafting_ingredients"));
        for (var ingot : List.of(ModItems.infinity_ingot.get(), ModItems.neutron_ingot.get(), ModItems.crystal_matrix_ingot.get())) {
            var stack = new ItemStack(ingot);
            helper.assertTrue(!stack.is(Tags.Items.INGOTS), "High-tier ingot must be outside the common ingot tag: " + stack);
            helper.assertTrue(stack.is(bannedUncraftingIngredients), "High-tier ingot must be banned from uncrafting outputs: " + stack);
        }
        helper.assertTrue(new ItemStack(ModItems.infinity_ingot.get()).is(ItemTags.create(new ResourceLocation("c", "ingots/infinity"))),
                "Missing dedicated c tag for infinity ingot");
        helper.assertTrue(new ItemStack(ModItems.infinity_ingot.get()).is(ItemTags.create(new ResourceLocation("forge", "ingots/infinity"))),
                "Missing dedicated forge tag for infinity ingot");
        helper.assertTrue(new ItemStack(ModItems.neutron_ingot.get()).is(ItemTags.create(new ResourceLocation("c", "ingots/neutronium"))),
                "Missing dedicated c tag for neutron ingot");
        helper.assertTrue(new ItemStack(ModItems.neutron_ingot.get()).is(ItemTags.create(new ResourceLocation("forge", "ingots/neutronium"))),
                "Missing dedicated forge tag for neutron ingot");
        helper.assertTrue(new ItemStack(ModItems.crystal_matrix_ingot.get()).is(ItemTags.create(new ResourceLocation("c", "ingots/crystal_matrix"))),
                "Missing dedicated c tag for crystal_matrix ingot");
        helper.assertTrue(new ItemStack(ModItems.crystal_matrix_ingot.get()).is(ItemTags.create(new ResourceLocation("forge", "ingots/crystal_matrix"))),
                "Missing dedicated forge tag for crystal_matrix ingot");
        for (var block : new net.minecraft.world.level.block.Block[]{ModBlocks.neutron.get(), ModBlocks.crystal_matrix.get(), ModBlocks.infinity.get()}) {
            helper.assertTrue(new ItemStack(block).is(Tags.Items.STORAGE_BLOCKS), "Storage block item must match the common storage tag");
            helper.assertTrue(block.defaultBlockState().is(Tags.Blocks.STORAGE_BLOCKS), "Storage block must match the common block tag");
        }
        helper.assertTrue(new ItemStack(ModBlocks.crystal_matrix.get()).is(Tags.Items.GEMS), "Crystal Matrix must match the common gem tag");
        helper.assertTrue(!new ItemStack(ModItems.infinity_ingot.get()).is(Tags.Items.GEMS), "Infinity ingot must not become a gem");
        helper.succeed();
    }
}
