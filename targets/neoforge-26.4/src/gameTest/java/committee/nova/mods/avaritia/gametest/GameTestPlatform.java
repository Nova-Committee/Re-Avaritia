package committee.nova.mods.avaritia.gametest;

import net.minecraft.data.DataProvider;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.fluids.FluidInstance;

/** NeoForge API bindings for the shared game tests. */
final class GameTestPlatform {
    static final int BUCKET_VOLUME = FluidInstance.BUCKET_VOLUME;
    static final TagKey<Item> STORAGE_ITEMS = Tags.BlockItems.STORAGE_BLOCKS.item();
    static final TagKey<Block> STORAGE_BLOCKS = Tags.BlockItems.STORAGE_BLOCKS.block();

    private GameTestPlatform() {}

    static void addProvider(GatherDataEvent.Client event, DataProvider provider) {
        event.addProvider(output -> provider);
    }
}
