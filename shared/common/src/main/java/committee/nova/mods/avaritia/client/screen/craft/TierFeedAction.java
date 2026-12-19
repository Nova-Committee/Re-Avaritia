package committee.nova.mods.avaritia.client.screen.craft;

import net.minecraft.client.gui.navigation.ScreenRectangle;

import java.util.function.IntConsumer;

import static committee.nova.mods.avaritia.client.screen.craft.TierFeedLayout.TOOLS;
import static committee.nova.mods.avaritia.client.screen.craft.TierFeedLayout.TOOL_WIDTH;

/** Declaration order is also keyboard traversal order. IDs match TierCraftPreviewMenu and TierCraftFeed. */
enum TierFeedAction {
    TOGGLE("toggle", 81, 8),
    REMEMBER("remember", 83, 29),
    ALL_ONE("all_one", 84, 50),
    CLEAR("clear", 85, 71),
    MINUS_EIGHT("-8", 90, 178, 132, 27),
    MINUS_ONE("-1", 88, 207, 132, 27),
    PLUS_ONE("+1", 89, 236, 132, 27),
    PLUS_EIGHT("+8", 91, 265, 132, 27),
    FREE("free", 86, 178, 154, 36),
    BLOCK("block", 87, 217, 154, 36),
    ONE("one", 92, 256, 154, 36),
    BACK("back", -1, 184);

    final String label;
    final ScreenRectangle bounds;
    private final int id;

    TierFeedAction(String label, int id, int y) {
        this(label, id, TOOLS, y, TOOL_WIDTH);
    }

    TierFeedAction(String label, int id, int x, int y, int width) {
        this.label = label;
        this.id = id;
        this.bounds = new ScreenRectangle(x, y, width, 18);
    }

    void send(int selected, boolean enabled, IntConsumer send) {
        if (this == BACK) return;
        // Selection is consumed by the very next request, including a rejected edit.
        if (id >= 86) send.accept(selected);
        send.accept(this == TOGGLE && enabled ? 82 : id);
    }
}
