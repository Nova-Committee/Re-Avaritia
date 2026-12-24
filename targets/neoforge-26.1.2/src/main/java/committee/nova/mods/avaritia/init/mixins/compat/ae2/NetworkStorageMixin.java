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
import committee.nova.mods.avaritia.init.compat.ae2.StorageListing;
import committee.nova.mods.avaritia.init.compat.ae2.StorageQuote;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "appeng.me.storage.NetworkStorage", remap = false)
abstract class NetworkStorageMixin {
    @Unique
    private static final String TRANSFER = "(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;"
            + "Lappeng/api/networking/security/IActionSource;)J";

    @WrapOperation(method = "getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/MEStorage;getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", remap = false))
    private void avaritia$mergeStorageBusViews(MEStorage mount, KeyCounter out, Operation<Void> original,
            @Share("avaritia$contents") LocalRef<StorageListing> contents) {
        MEStorage delegate = avaritia$storageDelegate(mount);
        if (!(delegate instanceof AvaritiaMEStorage) && !(delegate instanceof NetworkStorage)) {
            original.call(mount, out);
            return;
        }
        Object identity = avaritia$storageIdentity(delegate);
        if (identity == null) return;

        if (contents.get() == null) contents.set(StorageListing.forNetwork(this));
        contents.get().collect(identity, out, visible -> original.call(mount, visible));
    }

    @Inject(method = "getAvailableStacks(Lappeng/api/stacks/KeyCounter;)V", at = @At("RETURN"))
    private void avaritia$mergeSaturated(KeyCounter out, CallbackInfo info,
            @Share("avaritia$contents") LocalRef<StorageListing> contents) {
        if (contents.get() != null) contents.get().finish(out);
    }

    @WrapOperation(method = "insert" + TRANSFER, at = @At(value = "INVOKE", remap = false,
            target = "Lappeng/api/storage/MEStorage;insert" + TRANSFER))
    private long avaritia$quoteInsert(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, @Share("avaritia$filled") LocalRef<StorageQuote> filled) {
        return avaritia$quoteOnce(mount, key, amount, mode, source, original, filled, true);
    }

    @WrapOperation(method = "extract" + TRANSFER, at = @At(value = "INVOKE", remap = false,
            target = "Lappeng/api/storage/MEStorage;extract" + TRANSFER))
    private long avaritia$simulateExtractOnce(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, @Share("avaritia$extracted") LocalRef<StorageQuote> seen) {
        return avaritia$quoteOnce(mount, key, amount, mode, source, original, seen, false);
    }

    @Unique
    private long avaritia$quoteOnce(MEStorage mount, AEKey key, long amount, Actionable mode, IActionSource source,
            Operation<Long> original, LocalRef<StorageQuote> scope, boolean inserting) {
        boolean voidOverflow = inserting && mount instanceof MEInventoryHandlerAccess handler && handler.avaritia$voidsOverflow();
        if (!mode.isSimulate() && !voidOverflow) return original.call(mount, key, amount, mode, source);
        MEStorage delegate = avaritia$storageDelegate(mount);
        if (!(delegate instanceof AvaritiaMEStorage) && !(delegate instanceof NetworkStorage)) {
            return original.call(mount, key, amount, mode, source);
        }
        Object identity = avaritia$storageIdentity(delegate);
        // Even during modulation a void bus must not consume overflow on an invalid view.
        if (identity == null) return 0L;
        if (!mode.isSimulate()) return original.call(mount, key, amount, mode, source);

        if (scope.get() == null) scope.set(StorageQuote.forNetwork(this, key, source, inserting));
        return scope.get().simulate(identity, amount, voidOverflow, () -> original.call(mount, key, amount, mode, source));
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
