package committee.nova.mods.avaritia.init.data;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.init.data.provider.*;
import net.minecraft.DetectedVersion;
import net.minecraft.data.metadata.PackMetadataGenerator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

/** 先收集注册表条目，再把完整的注册表交给文件生成器。 */
@EventBusSubscriber(modid = Const.MOD_ID)
public class AvaritiaData {
    @SubscribeEvent
    public static void gatherEntries(GatherDataRegistryEntriesEvent event) {
        AvaritiaRegistriesProvider.register(event);
    }

    @SubscribeEvent
    public static void gatherServerData(GatherDataEvent.Server event) {
        addDataProviders(event);
    }

    private static void addDataProviders(GatherDataEvent event) {
        event.addProvider(AvaritiaCompatRecipeProvider::new);
        event.addProvider(AvaritiaTagProvider::new);
        event.addProvider(AvaritiaEntityTypeTagsProvider::new);
        event.addProvider(AvaritiaDamageTypeTagsProvider::new);
        event.addProvider(AvaritiaSingularityProvider::new);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        addDataProviders(event);
        event.addProvider(AvaritiaLanguageProvider::new);
        event.addProvider(AvaritiaModelProvider::new);
        event.addProvider(AvaritiaBlockStateProvider::new);
        event.addProvider(AvaritiaSpriteSourceProvider::new);
        event.addProvider(AvaritiaSoundDefinitionsProvider::new);
        event.addProvider(AvaritiaEquipmentAssetProvider::new);
        var packFormat = DetectedVersion.BUILT_IN.packVersion(PackType.CLIENT_RESOURCES);
        event.addProvider(output -> new PackMetadataGenerator(output).add(PackMetadataSection.CLIENT_TYPE,
                new PackMetadataSection(Component.literal("Re:Avaritia Vanilla Resources by kyln默寒寒冰"), packFormat.minorRange())));
    }
}
