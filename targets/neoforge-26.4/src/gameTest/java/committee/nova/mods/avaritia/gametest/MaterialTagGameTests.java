package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;
import java.util.function.Consumer;

@EventBusSubscriber(modid = "avaritia_gametest")
public final class MaterialTagGameTests {
    private static final Identifier ID = Const.rl("common_material_ingredients");
    private static final ResourceKey<Consumer<GameTestHelper>> FUNCTION = ResourceKey.create(Registries.TEST_FUNCTION, ID);

    private MaterialTagGameTests() {
    }

    @SubscribeEvent
    public static void registerFunction(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, ID, () -> MaterialTagGameTests::commonMaterialIngredientsMatch);
    }

    @SubscribeEvent
    public static void registerTest(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(Const.rl("material_tags"), new TestEnvironmentDefinition.AllOf());
        event.registerTest(ID, new FunctionGameTestInstance(FUNCTION, new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 40, 0, true)));
    }

    private static void commonMaterialIngredientsMatch(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(ModItems.infinity_nugget.get()).is(Tags.Items.NUGGETS), "Infinity nugget must match the common nugget tag");
        helper.assertTrue(new ItemStack(Items.IRON_INGOT).is(Tags.Items.INGOTS), "Iron must match the common ingot tag");
        var bannedUncraftingIngredients = ItemTags.create(Identifier.fromNamespaceAndPath("twilightforest", "banned_uncrafting_ingredients"));
        for (var ingot : List.of(ModItems.infinity_ingot.get(), ModItems.neutron_ingot.get(), ModItems.crystal_matrix_ingot.get())) {
            var stack = new ItemStack(ingot);
            helper.assertTrue(!stack.is(Tags.Items.INGOTS), "High-tier ingot must be outside the common ingot tag: " + stack);
            helper.assertTrue(stack.is(bannedUncraftingIngredients), "High-tier ingot must be banned from uncrafting outputs: " + stack);
        }
        helper.assertTrue(new ItemStack(ModItems.infinity_ingot.get()).is(ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/infinity"))),
                "Missing dedicated c tag for infinity ingot");
        helper.assertTrue(new ItemStack(ModItems.neutron_ingot.get()).is(ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/neutronium"))),
                "Missing dedicated c tag for neutron ingot");
        helper.assertTrue(new ItemStack(ModItems.crystal_matrix_ingot.get()).is(ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/crystal_matrix"))),
                "Missing dedicated c tag for crystal_matrix ingot");
        for (var block : new net.minecraft.world.level.block.Block[]{ModBlocks.neutron.get(), ModBlocks.crystal_matrix.get(), ModBlocks.infinity.get()}) {
            helper.assertTrue(new ItemStack(block).is(Tags.BlockItems.STORAGE_BLOCKS.item()), "Storage block item must match the common storage tag");
            helper.assertTrue(block.defaultBlockState().is(Tags.BlockItems.STORAGE_BLOCKS.block()), "Storage block must match the common block tag");
        }
        helper.assertTrue(new ItemStack(ModBlocks.crystal_matrix.get()).is(Tags.Items.GEMS), "Crystal Matrix must match the common gem tag");
        helper.assertTrue(!new ItemStack(ModItems.infinity_ingot.get()).is(Tags.Items.GEMS), "Infinity ingot must not become a gem");
        checkAdvancementTag(helper, "main/singularity", "main", new ItemStack(ModItems.singularity.get()));
        checkAdvancementTag(helper, "recipes/misc/record_fragment", "has_music_disc", new ItemStack(Items.MUSIC_DISC_CAT));
        helper.succeed();
    }

    private static void checkAdvancementTag(GameTestHelper helper, String path, String criterion, ItemStack expected) {
        var advancement = helper.getLevel().getServer().getAdvancements().get(Const.rl(path));
        helper.assertTrue(advancement != null, "Missing advancement " + path);
        var trigger = advancement.value().criteria().get(criterion).triggerInstance();
        var inventory = (InventoryChangeTrigger.TriggerInstance) trigger;
        helper.assertTrue(inventory.items().size() == 1, path + " must require one item predicate");
        var predicate = inventory.items().getFirst();
        helper.assertTrue(!predicate.test(new ItemStack(Items.COBBLESTONE)), path + " matched unrelated cobblestone");
        helper.assertTrue(predicate.test(expected), path + " rejected " + expected);
    }
}
