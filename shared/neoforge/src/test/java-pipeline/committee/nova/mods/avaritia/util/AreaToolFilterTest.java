package committee.nova.mods.avaritia.util;

import committee.nova.mods.avaritia.common.net.ItemFilterTags;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaToolFilterTest {
    private static final String DIAMOND = "minecraft:diamond";
    private static final String STICK = "minecraft:stick";

    @Test
    void legacyListSkipsListedBlocksAndLeavesBlocksWithOnlyDeniedDrops() {
        CompoundTag entries = ItemFilterTags.mutate(null, DIAMOND, null, ItemFilterTags.ADD);
        AreaToolFilter filter = new AreaToolFilter(entries);

        assertFalse(filter.allowsBlock(true, List.of(STICK)));
        assertFalse(filter.allowsBlock(false, List.of(DIAMOND)));
        assertTrue(filter.allowsBlock(false, List.of(DIAMOND, STICK)));
        assertFalse(filter.collectsDrop(false, DIAMOND));
        assertTrue(filter.collectsDrop(false, STICK));
        assertTrue(filter.allowsBlock(false, List.of()));
    }

    @Test
    void whitelistAcceptsListedBlocksAndOnlyCollectsMatchedDropsFromOtherBlocks() {
        CompoundTag entries = ItemFilterTags.mutate(null, DIAMOND, null, ItemFilterTags.ADD);
        entries = ItemFilterTags.mutate(entries, null, null, ItemFilterTags.WHITELIST);
        AreaToolFilter filter = new AreaToolFilter(entries);

        assertTrue(filter.allowsBlock(true, List.of(STICK)));
        assertTrue(filter.collectsDrop(true, STICK));
        assertTrue(filter.allowsBlock(false, List.of(DIAMOND, STICK)));
        assertTrue(filter.collectsDrop(false, DIAMOND));
        assertFalse(filter.collectsDrop(false, STICK));
        assertFalse(filter.allowsBlock(false, List.of(STICK)));
        assertFalse(filter.allowsBlock(false, List.of()));
    }

    @Test
    void removingAndClearingEntriesPreservesModeAndKeepsAnEmptyWhitelistClosed() {
        CompoundTag initial = ItemFilterTags.mutate(null, DIAMOND, null, ItemFilterTags.ADD);
        CompoundTag whitelist = ItemFilterTags.mutate(initial, null, null, ItemFilterTags.WHITELIST);
        CompoundTag cleared = ItemFilterTags.mutate(whitelist, null, null, ItemFilterTags.CLEAR);
        CompoundTag removed = ItemFilterTags.mutate(whitelist, DIAMOND, null, ItemFilterTags.REMOVE);

        assertFalse(ItemFilterTags.isWhitelist(initial));
        assertTrue(ItemFilterTags.isWhitelist(cleared));
        assertTrue(ItemFilterTags.isWhitelist(removed));
        assertFalse(new AreaToolFilter(removed).allowsBlock(false, List.of(DIAMOND)));
        assertFalse(new AreaToolFilter(cleared).allowsBlock(false, List.of(DIAMOND)));
        assertTrue(new AreaToolFilter(ItemFilterTags.mutate(cleared, null, null, ItemFilterTags.BLACKLIST))
                .allowsBlock(false, List.of(STICK)));
        assertTrue(whitelist.contains(DIAMOND));
    }

    @Test
    void modeActionsAcceptNoItemButItemEditsRequireOne() {
        assertTrue(ItemFilterTags.accepts(ItemFilterTags.WHITELIST, false));
        assertTrue(ItemFilterTags.accepts(ItemFilterTags.BLACKLIST, false));
        assertFalse(ItemFilterTags.accepts(ItemFilterTags.ADD, false));
        assertFalse(ItemFilterTags.accepts(ItemFilterTags.REMOVE, false));
        assertFalse(ItemFilterTags.accepts(5, true));
    }
}
