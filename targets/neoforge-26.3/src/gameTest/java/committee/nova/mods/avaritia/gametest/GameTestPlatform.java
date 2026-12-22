package committee.nova.mods.avaritia.gametest;

import net.minecraft.data.DataProvider;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.fluids.FluidType;

/** NeoForge API bindings for the shared game tests. */
final class GameTestPlatform {
    static final int BUCKET_VOLUME = FluidType.BUCKET_VOLUME;
    static final TagKey<Item> STORAGE_ITEMS = Tags.Items.STORAGE_BLOCKS;
    static final TagKey<Block> STORAGE_BLOCKS = Tags.Blocks.STORAGE_BLOCKS;

    private GameTestPlatform() {}

    static void addProvider(GatherDataEvent.Client event, DataProvider provider) {
        event.getGenerator().addProvider(true, provider);
    }
}
