package committee.nova.mods.avaritia.init.compat.projecte;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.init.registry.ModItems;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * ProjectE-Rebirth discovers this class through the {@code projecte:emc_mappers}
 * array in {@code fabric.mod.json}; the annotation supplies the mod requirement.
 */
@EMCMapper(requiredMods = "projecte")
public final class ModEMCHandler implements IEMCMapper<NormalizedSimpleStack, Long> {

    @Override
    public String getName() {
        return Const.MOD_ID + "_emc_mapper";
    }

    @Override
    public String getTranslationKey() {
        return "";
    }

    @Override
    public String getDescription() {
        return "Registers Avaritia's configured base EMC values.";
    }

    @Override
    public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> collector, RecipeManager recipeManager,
                            RegistryAccess registries, ResourceManager resourceManager) {
        collector.setValueBefore(NSSItem.createItem(ModItems.neutron_pile.get()), (long) ModConfig.neutronPileEmc.get());
        collector.setValueBefore(NSSItem.createItem(ModItems.blaze_cube.get()), (long) ModConfig.blazeCubeEmc.get());
        collector.setValueBefore(NSSItem.createItem(Items.TOTEM_OF_UNDYING), (long) ModConfig.vanillaTotemEmc.get());
        collector.setValueBefore(NSSItem.createItem(ModItems.full_matter_cluster.get()), 0L);
    }
}
