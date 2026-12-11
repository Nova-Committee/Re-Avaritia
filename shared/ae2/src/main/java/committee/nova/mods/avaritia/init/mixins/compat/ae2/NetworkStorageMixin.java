package committee.nova.mods.avaritia.init.mixins.compat.ae2;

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

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

@Pseudo
@Mixin(targets = "appeng.me.storage.NetworkStorage", remap = false)
abstract class NetworkStorageMixin {
    @WrapOperation(method = "getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/MEStorage;getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", remap = false))
    private void avaritia$mergeStorageBusViews(MEStorage mount, KeyCounter out, Operation<Void> original,
            @Share("avaritia$channels") LocalRef<Map<Object, Set<AEKey>>> channels) {
        AvaritiaMEStorage view = avaritia$nativeView(mount);
        if (view == null) {
            original.call(mount, out);
            return;
        }
        Object identity = view.storageIdentity();
        if (identity == null) return;

        // Each mount applies its own filters. Count the union of visible keys for this backing storage.
        Map<Object, Set<AEKey>> seenStorage = channels.get();
        if (seenStorage == null) {
            seenStorage = new IdentityHashMap<>();
            channels.set(seenStorage);
        }
        Set<AEKey> seenKeys = seenStorage.computeIfAbsent(identity, ignored -> new HashSet<>());
        KeyCounter visible = new KeyCounter();
        original.call(mount, visible);
        for (var entry : visible) {
            if (seenKeys.add(entry.getKey())) out.add(entry.getKey(), entry.getLongValue());
        }
    }

    @WrapOperation(method = "insert", at = @At(value = "INVOKE", remap = false,
            target = "Lappeng/api/storage/MEStorage;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long avaritia$simulateInsertOnce(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, @Share("avaritia$inserted") LocalRef<Set<Object>> seen) {
        return avaritia$simulateOnce(mount, key, amount, mode, source, original, seen);
    }

    @WrapOperation(method = "extract", at = @At(value = "INVOKE", remap = false,
            target = "Lappeng/api/storage/MEStorage;extract(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long avaritia$simulateExtractOnce(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, @Share("avaritia$extracted") LocalRef<Set<Object>> seen) {
        return avaritia$simulateOnce(mount, key, amount, mode, source, original, seen);
    }

    @Unique
    private static long avaritia$simulateOnce(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, LocalRef<Set<Object>> scope) {
        if (!mode.isSimulate()) return original.call(mount, key, amount, mode, source);
        AvaritiaMEStorage view = avaritia$nativeView(mount);
        if (view == null) return original.call(mount, key, amount, mode, source);
        Object identity = view.storageIdentity();
        if (identity == null) return 0L;
        Set<Object> seen = scope.get();
        if (seen != null && seen.contains(identity)) return 0L;
        long result = original.call(mount, key, amount, mode, source);
        // A rejected key can still pass another bus's filter. A positive partial quote has already covered the available quantity.
        if (result > 0) {
            if (seen == null) {
                seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
                scope.set(seen);
            }
            seen.add(identity);
        }
        return result;
    }

    @Unique
    private static AvaritiaMEStorage avaritia$nativeView(MEStorage mount) {
        MEStorage delegate = mount instanceof DelegatingMEInventoryAccess wrapper ? wrapper.avaritia$getDelegate() : mount;
        return delegate instanceof AvaritiaMEStorage view ? view : null;
    }
}
