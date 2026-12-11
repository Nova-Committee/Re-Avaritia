package committee.nova.mods.avaritia.init.mixins.compat.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.me.storage.NetworkStorage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import committee.nova.mods.avaritia.init.compat.ae2.AvaritiaMEStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

@Pseudo
@Mixin(targets = "appeng.me.storage.NetworkStorage", remap = false)
abstract class NetworkStorageMixin {
    @WrapOperation(method = "getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/MEStorage;getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", remap = false))
    private void avaritia$mergeStorageBusViews(MEStorage mount, KeyCounter out, Operation<Void> original,
            @Share("avaritia$contents") LocalRef<Map<Object, KeyCounter>> contents) {
        MEStorage delegate = avaritia$storageDelegate(mount);
        if (!(delegate instanceof AvaritiaMEStorage) && !(delegate instanceof NetworkStorage)) {
            original.call(mount, out);
            return;
        }
        Object identity = avaritia$storageIdentity(delegate);
        if (identity == null) return;

        // Each bus applies its own filters. Retain each visible key once per channel or exposed subnet.
        Map<Object, KeyCounter> byStorage = contents.get();
        if (byStorage == null) {
            byStorage = new IdentityHashMap<>();
            contents.set(byStorage);
        }
        KeyCounter visible = new KeyCounter();
        original.call(mount, visible);
        KeyCounter previous = byStorage.putIfAbsent(identity, visible);
        if (previous == null) return;
        for (var entry : visible) {
            AEKey key = entry.getKey();
            if (previous.get(key) == 0) previous.set(key, entry.getLongValue());
        }
    }

    @Inject(method = "getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", at = @At("RETURN"))
    private void avaritia$mergeSaturated(KeyCounter out, CallbackInfo info,
            @Share("avaritia$contents") LocalRef<Map<Object, KeyCounter>> contents) {
        Map<Object, KeyCounter> byStorage = contents.get();
        if (byStorage == null) return;

        // Ordinary mounts write directly to out. Subnets reach this same merge at every nesting level.
        for (KeyCounter visible : byStorage.values()) {
            for (var entry : visible) {
                AEKey key = entry.getKey();
                long amount = entry.getLongValue();
                if (amount > 0 && out.get(key) > Long.MAX_VALUE - amount) {
                    out.set(key, Long.MAX_VALUE);
                } else {
                    out.add(key, amount);
                }
            }
        }
    }

    @WrapOperation(method = "insert", at = @At(value = "INVOKE", remap = false,
            target = "Lappeng/api/storage/MEStorage;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long avaritia$quoteInsert(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, @Share("avaritia$filled") LocalRef<Set<Object>> filled) {
        return avaritia$quoteOnce(mount, key, amount, mode, source, original, filled, true);
    }

    @WrapOperation(method = "extract", at = @At(value = "INVOKE", remap = false,
            target = "Lappeng/api/storage/MEStorage;extract(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long avaritia$simulateExtractOnce(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, @Share("avaritia$extracted") LocalRef<Set<Object>> seen) {
        return avaritia$quoteOnce(mount, key, amount, mode, source, original, seen, false);
    }

    @Unique
    private static long avaritia$quoteOnce(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, LocalRef<Set<Object>> scope, boolean inserting) {
        if (!mode.isSimulate()) return original.call(mount, key, amount, mode, source);
        MEStorage delegate = avaritia$storageDelegate(mount);
        if (!(delegate instanceof AvaritiaMEStorage) && !(delegate instanceof NetworkStorage)) {
            return original.call(mount, key, amount, mode, source);
        }
        Object identity = avaritia$storageIdentity(delegate);
        if (identity == null) return 0L;

        // AE2 reports the full request for a void bus that allows this key, even with zero physical capacity.
        if (inserting && mount instanceof MEInventoryHandlerAccess handler && handler.avaritia$voidsOverflow()) {
            return original.call(mount, key, amount, mode, source);
        }
        Set<Object> exhausted = scope.get();
        if (exhausted != null && exhausted.contains(identity)) return 0L;
        long result = original.call(mount, key, amount, mode, source);
        // A positive partial quote exhausts this channel or subnet for the same key and action source.
        // A full quote ends the operation. A rejection can still pass another bus's filters.
        if (result > 0 && result < amount) {
            if (exhausted == null) {
                exhausted = Collections.newSetFromMap(new IdentityHashMap<>());
                scope.set(exhausted);
            }
            exhausted.add(identity);
        }
        return result;
    }

    @Unique
    private static MEStorage avaritia$storageDelegate(MEStorage mount) {
        while (mount instanceof DelegatingMEInventoryAccess wrapper) {
            mount = wrapper.avaritia$getDelegate();
        }
        return mount;
    }

    @Unique
    private static Object avaritia$storageIdentity(MEStorage delegate) {
        return delegate instanceof AvaritiaMEStorage view ? view.storageIdentity() : delegate;
    }
}
