package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.core.chest.ItemSuper;
import committee.nova.mods.avaritia.core.chest.ServerChestHandler;

import java.util.HashMap;
import java.util.Map;

final class Ae2Keys {
    private final Map<ItemSuper, AEItemKey> chestKeys = new HashMap<>();

    static ServerChestHandler storage(InfinityChestTile chest) {
        return chest.getChest();
    }

    static boolean acceptsChestItem(AEItemKey key) {
        return true;
    }

    static boolean isPlainItem(AEItemKey key) {
        return key.getReadOnlyStack().isComponentsPatchEmpty();
    }

    static boolean isPlainFluid(AEFluidKey key) {
        return key.toStack(1).isComponentsPatchEmpty();
    }

    void clear() {
        chestKeys.clear();
    }

    void addChestStacks(ServerChestHandler storage, KeyCounter out) {
        chestKeys.keySet().retainAll(storage.storageItems.keySet());
        storage.storageItems.forEach((item, amount) -> {
            var key = chestKeys.computeIfAbsent(item, stored -> AEItemKey.of(stored.getStack()));
            if (key != null && amount > 0) out.add(key, amount);
        });
    }
}
