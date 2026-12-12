package committee.nova.mods.avaritia.util;

import committee.nova.mods.avaritia.api.iface.item.ImmortalDropItem;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class ImmortalDropTransfer {
    private ImmortalDropTransfer() {
    }

    /** Fabric uses its own durability marker in addition to the common tag. */
    public interface DropRule {
        boolean avaritia$isImmortalDrop();
    }

    public interface Display {
        boolean avaritia$isDisplayCopy();
    }

    public static boolean isDisplayCopy(ItemEntity entity) {
        return entity instanceof Display display && display.avaritia$isDisplayCopy();
    }

    public static boolean appliesTo(ItemEntity entity, TagKey<Item> tag) {
        // Recheck when draining the queue: /give can mark its display after the join event.
        if (isDisplayCopy(entity)) return false;
        ItemStack stack = entity.getItem();
        return stack.is(tag) || (entity.getClass() == ItemEntity.class && stack.getItem() instanceof ImmortalDropItem);
    }

    public static boolean replace(ItemEntity original, @Nullable ItemEntity replacement) {
        if (replacement == null) {
            return false;
        }

        // restoreFrom can copy the UUID of the entity that still owns the drop.
        if (replacement.getUUID().equals(original.getUUID())) {
            replacement.setUUID(UUID.randomUUID());
        }
        if (!original.level().addFreshEntity(replacement)) {
            return false;
        }
        original.discard();
        return true;
    }
}
