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

    public static boolean appliesTo(ItemEntity entity, TagKey<Item> tag) {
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
