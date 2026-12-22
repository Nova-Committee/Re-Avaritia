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

@EventBusSubscriber(modid = Const.MOD_ID)
public class AvaritiaData {
    @SubscribeEvent
    public static void gatherServerData(GatherDataEvent.Server event) {
        addDataProviders(event);
    }

    private static void addDataProviders(GatherDataEvent event) {
        // 26.3 的动态注册表属于本次事件，必须在查询可重载注册表前填充。
        AvaritiaRegistriesProvider.register(event);
        var output = event.getGenerator().getPackOutput();
        var lookup = event.getReloadableLookupProvider();
        event.addProvider(new AvaritiaCompatRecipeProvider(output));
        event.addProvider(new AvaritiaTagProvider(output, lookup));
        event.addProvider(new AvaritiaEntityTypeTagsProvider(output, lookup));
        event.addProvider(new AvaritiaDamageTypeTagsProvider(output, lookup));
        event.addProvider(new AvaritiaSingularityProvider(output, lookup));
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        addDataProviders(event);
        var output = event.getGenerator().getPackOutput();
        event.addProvider(new AvaritiaLanguageProvider(output));
        event.addProvider(new AvaritiaModelProvider(output));
        event.addProvider(new AvaritiaBlockStateProvider(output));
        event.addProvider(new AvaritiaSpriteSourceProvider(output, event.getReloadableLookupProvider()));
        event.addProvider(new AvaritiaSoundDefinitionsProvider(output));
        event.addProvider(new AvaritiaEquipmentAssetProvider(output));
        var packFormat = DetectedVersion.BUILT_IN.packVersion(PackType.CLIENT_RESOURCES);
        event.addProvider(new PackMetadataGenerator(output).add(PackMetadataSection.CLIENT_TYPE,
                new PackMetadataSection(Component.literal("Re:Avaritia Vanilla Resources by kyln默寒寒冰"), packFormat.minorRange())));
    }
}
