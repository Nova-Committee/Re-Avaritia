package committee.nova.mods.avaritia.client.screen.craft;

import java.util.function.IntConsumer;

/** IDs belong to TierCraftPreviewMenu and TierCraftFeed. Local navigation never sends an ID. */
enum TierFeedAction {
    BACK("back"), TOGGLE("toggle", 81),
    APPLY("apply", 94), MORE("more"),
    MINUS_ONE("minus", 88), PLUS_ONE("plus", 89), ONE("one", 92), FREE("free", 86), BLOCK("block", 87),
    REMEMBER("remember", 83), ALL_ONE("all_one", 84), CLEAR("clear", 85),
    CLOSE("close"), CANCEL("cancel"), CONFIRM("confirm");

    final String label;
    private final int id;

    TierFeedAction(String label) {
        this(label, -1);
    }

    TierFeedAction(String label, int id) {
        this.label = label;
        this.id = id;
    }

    void send(int selected, boolean enabled, boolean shift, IntConsumer send) {
        if (id < 0) return;
        // Only 86..92 consume a selection. Applying a pattern is one atomic request, even after editing a cell.
        if (id >= 86 && id <= 92) {
            if (selected < 0 || selected > 80) return;
            send.accept(selected);
        }
        send.accept(switch (this) {
            case TOGGLE -> enabled ? 82 : 81;
            case MINUS_ONE -> shift ? 90 : 88;
            case PLUS_ONE -> shift ? 91 : 89;
            default -> id;
        });
    }
}
