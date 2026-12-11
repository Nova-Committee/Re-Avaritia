package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.core.chest.ServerChestHandler;

import java.util.HashMap;
import java.util.Map;

final class Ae2Keys {
    private final Map<String, AEItemKey> chestKeys = new HashMap<>();

    static ServerChestHandler storage(InfinityChestTile chest) {
        return chest.getChannel();
    }

    static boolean acceptsChestItem(AEItemKey key) {
        var stack = key.getReadOnlyStack();
        // The legacy chest persists ordinary tags. AE2's explicit item-and-tag factory excludes ForgeCaps.
        return key.equals(AEItemKey.of(stack.getItem(), stack.getTag()));
    }

    static boolean isPlainItem(AEItemKey key) {
        return key.equals(AEItemKey.of(key.getReadOnlyStack().getItem()));
    }

    static boolean isPlainFluid(AEFluidKey key) {
        return !key.hasTag();
    }

    void clear() {
        chestKeys.clear();
    }

    void addChestStacks(ServerChestHandler storage, KeyCounter out) {
        chestKeys.keySet().retainAll(storage.storageItems.keySet());
        storage.storageItems.forEach((id, amount) -> {
            var key = chestKeys.computeIfAbsent(id, storedId -> {
                var stack = storage.getItemStack(storedId);
                return stack.isEmpty() ? null : AEItemKey.of(stack.getItem(), stack.getTag());
            });
            if (key != null && amount > 0) out.add(key, amount);
        });
    }
}
