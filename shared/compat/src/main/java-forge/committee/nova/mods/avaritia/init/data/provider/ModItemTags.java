package committee.nova.mods.avaritia.init.data.provider;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
//? if forge {
/*import net.minecraftforge.common.Tags;
import net.minecraftforge.common.data.ExistingFileHelper;
*///?} else {
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
//?}
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;

/**
 * Author cnlimiter
 * CreateTime 2023/6/17 23:35
 * Name ModBlockTags
 * Description
 */

public class ModItemTags extends IntrinsicHolderTagsProvider<Item> {

    public ModItemTags(PackOutput output, CompletableFuture<HolderLookup.Provider> future, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, Registries.ITEM, future, block -> block.builtInRegistryHolder().key(), Const.MOD_ID, existingFileHelper);
    }

    @Override
    public @NotNull String getName() {
        return "Avaritia Item Tags";
    }


    @Override
    protected void addTags(HolderLookup.@NotNull Provider p_256380_) {
        tag(ItemTags.HOES).add(ModItems.infinity_hoe.get(), ModItems.crystal_hoe.get(), ModItems.blaze_hoe.get());
        tag(ItemTags.SHOVELS).add(ModItems.infinity_shovel.get(), ModItems.crystal_shovel.get(), ModItems.blaze_shovel.get());
        tag(ItemTags.SWORDS).add(ModItems.infinity_sword.get(), ModItems.crystal_sword.get(), ModItems.blaze_sword.get());
        tag(ItemTags.AXES).add(ModItems.infinity_axe.get(), ModItems.crystal_axe.get(), ModItems.blaze_axe.get());
        tag(ItemTags.PICKAXES).add(ModItems.infinity_pickaxe.get(), ModItems.crystal_pickaxe.get(), ModItems.blaze_pickaxe.get());
        //? if forge {
        /*tag(ModTags.INFINITY_ELYTRA).add(ModItems.infinity_elytra.get());
        *///?} else {
        tag(ModTags.ELYTRA_SLOT).add(ModItems.infinity_elytra.get());
        //?}
        tag(ModTags.SINGULARITY).add(ModItems.singularity.get());
        tag(ModTags.NEUTRON_DUST).add(ModItems.neutron_pile.get());
        tag(ModTags.NEUTRON_NUGGET).add(ModItems.neutron_nugget.get());
        tag(ModTags.NEUTRON_INGOT).add(ModItems.neutron_ingot.get());
        //? if 1.21.1 {
        tag(ModTags.NEUTRON_GEAR).add(ModItems.neutron_gear.get());
        tag(ModTags.NEUTRON_BLOCK_ITEM).add(Item.byBlock(ModBlocks.neutron.get()));
        //?}
        tag(Tags.Items.NUGGETS).add(ModItems.neutron_nugget.get(), ModItems.infinity_nugget.get());
        //? if forge {
        /*tag(ItemTags.create(new ResourceLocation("c", "ingots/infinity"))).add(ModItems.infinity_ingot.get());
        tag(ItemTags.create(new ResourceLocation("c", "ingots/neutronium"))).add(ModItems.neutron_ingot.get());
        tag(ItemTags.create(new ResourceLocation("c", "ingots/crystal_matrix"))).add(ModItems.crystal_matrix_ingot.get());
        tag(ItemTags.create(new ResourceLocation("forge", "ingots/infinity"))).add(ModItems.infinity_ingot.get());
        tag(ItemTags.create(new ResourceLocation("forge", "ingots/crystal_matrix"))).add(ModItems.crystal_matrix_ingot.get());
        tag(ItemTags.create(new ResourceLocation("twilightforest", "banned_uncrafting_ingredients"))).add(
        *///?} else {
        tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "ingots/infinity"))).add(ModItems.infinity_ingot.get());
        tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "ingots/crystal_matrix"))).add(ModItems.crystal_matrix_ingot.get());
        tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("twilightforest", "banned_uncrafting_ingredients"))).add(
        //?}
            ModItems.infinity_ingot.get(),
            ModItems.neutron_ingot.get(),
            ModItems.crystal_matrix_ingot.get()
        );
        tag(Tags.Items.STORAGE_BLOCKS).add(ModBlocks.neutron.get().asItem(), ModBlocks.crystal_matrix.get().asItem(), ModBlocks.infinity.get().asItem());
        tag(Tags.Items.GEMS).add(ModBlocks.crystal_matrix.get().asItem());
        tag(ItemTags.FREEZE_IMMUNE_WEARABLES).add(ModItems.infinity_helmet.get());
        tag(ItemTags.FREEZE_IMMUNE_WEARABLES).add(ModItems.infinity_chestplate.get());
        tag(ItemTags.FREEZE_IMMUNE_WEARABLES).add(ModItems.infinity_pants.get());
        tag(ItemTags.FREEZE_IMMUNE_WEARABLES).add(ModItems.infinity_boots.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_bow.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_crossbow.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_sword.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_pickaxe.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_axe.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_hoe.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_shovel.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.eternal_singularity.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.singularity.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.matter_cluster.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.full_matter_cluster.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_helmet.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_chestplate.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_pants.get());
        tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_boots.get());
        //? if forge {
        /*tag(ModTags.IMMORTAL_ITEM).add(ModItems.infinity_totem.get());
        *///?}
    }
}
