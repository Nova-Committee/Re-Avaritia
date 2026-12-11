package committee.nova.mods.avaritia.mixin.compat.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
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
        AvaritiaMEStorage view = avaritia$nativeView(mount);
        if (view == null) {
            original.call(mount, out);
            return;
        }
        Object identity = view.storageIdentity();
        if (identity == null) return;

        // Ask every bus for its filtered view and retain each visible key once per backing storage.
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

        // Ordinary mounts write straight into out. Merge last so none can overflow a near-full total afterward.
        for (KeyCounter visible : byStorage.values()) {
            for (var entry : visible) {
                AEKey key = entry.getKey();
                long amount = entry.getLongValue();
                long total = out.get(key);
                out.set(key, total > Long.MAX_VALUE - amount ? Long.MAX_VALUE : total + amount);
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
        boolean voidOverflow = inserting && mount instanceof MEInventoryHandlerAccess handler && handler.avaritia$voidsOverflow();
        if (!mode.isSimulate() && !voidOverflow) return original.call(mount, key, amount, mode, source);
        AvaritiaMEStorage view = avaritia$nativeView(mount);
        if (view == null) return original.call(mount, key, amount, mode, source);
        Object identity = view.storageIdentity();
        // A void bus can absorb overflow only while the target still resolves to a live backing store.
        if (identity == null) return 0L;
        if (voidOverflow) return original.call(mount, key, amount, mode, source);
        Set<Object> exhausted = scope.get();
        if (exhausted != null && exhausted.contains(identity)) return 0L;
        long result = original.call(mount, key, amount, mode, source);
        // Avaritia accepts min(request, available). A positive partial quote reserves all available space or stock.
        // A full quote ends the network operation. A rejection can still pass another bus's filters.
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
    private static AvaritiaMEStorage avaritia$nativeView(MEStorage mount) {
        MEStorage delegate = mount instanceof DelegatingMEInventoryAccess wrapper ? wrapper.avaritia$getDelegate() : mount;
        return delegate instanceof AvaritiaMEStorage view ? view : null;
    }
}
