package committee.nova.mods.avaritia.init.data.provider;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.registry.ModDamageTypes;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

public final class AvaritiaRegistriesProvider {
    private AvaritiaRegistriesProvider() {
    }

    public static void register(GatherDataRegistryEntriesEvent event) {
        event.add(Registries.DAMAGE_TYPE, ModDamageTypes::bootstrap);
        // 音乐唱片等配方和进度同时使用 minecraft 命名空间。
        event.gatherFor(Const.MOD_ID, "minecraft")
                .add(Registries.LOOT_TABLE, AvaritiaLootTableProvider.create())
                .add(Registries.ADVANCEMENT, AvaritiaAdvancementProvider.create())
                .add(committee.nova.mods.avaritia.init.data.provider.recipe.AvaritiaRecipeProvider.asBootstrap());
    }
}
