package committee.nova.mods.avaritia.init;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;

import static committee.nova.mods.avaritia.init.MixinTargets.*;

/** The storage capability, accessors and accounting hooks must be enabled together. */
enum Ae2StorageLayout {
    PASS, ACTIVE, UNSUPPORTED;

    private static final String MODE = "(Lappeng/api/config/Actionable;)";
    private static final String LIST = "(Lappeng/api/stacks/KeyCounter;)V";
    private static final String TRANSFER = "(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;"
            + "Lappeng/api/networking/security/IActionSource;)J";
    private static final String STORAGE = "appeng/api/storage/MEStorage";

    static Ae2StorageLayout inspect(MixinTargets classes) throws IOException, ClassNotFoundException {
        var storage = classes.api("appeng.api.storage.MEStorage", true);
        publicMethod(classes.api("appeng.api.config.Actionable", false), "isSimulate", "()Z", false);
        checkStorageKeys(classes);
        var network = classes.api("appeng.me.storage.NetworkStorage", false);
        var wrapper = classes.read("appeng.me.storage.DelegatingMEInventory");
        var handler = classes.read("appeng.me.storage.MEInventoryHandler");
        if (!wrapper.name.equals(handler.superName) || !network.interfaces.contains(STORAGE)
                || !wrapper.interfaces.contains(STORAGE)) throw new IOException("unexpected AE2 storage hierarchy");
        method(wrapper, "getDelegate", "()Lappeng/api/storage/MEStorage;", false);
        field(handler, "voidOverflow", "Z", false);
        requireCall(network, "getAvailableStacks", LIST, storage, 1);
        requireCall(network, "insert", TRANSFER, storage, 2);
        requireCall(network, "extract", TRANSFER, storage, 1);
        //? if forge {
        field(classes.read("appeng.capabilities.Capabilities"), "STORAGE", "Lnet/minecraftforge/common/capabilities/Capability;", true);
        //?} else {
        /*field(classes.read("appeng.api.AECapabilities"), "ME_STORAGE", "Lnet/neoforged/neoforge/capabilities/BlockCapability;", true);
        *///?}
        return detect(network);
    }

    // Key conversion and counters are linked lazily, after the bus has already exposed its storage.
    private static void checkStorageKeys(MixinTargets classes) throws IOException, ClassNotFoundException {
        classes.api("appeng.api.networking.security.IActionSource", true);
        classes.api("appeng.api.stacks.AEKey", false);
        var counter = classes.api("appeng.api.stacks.KeyCounter", false);
        publicMethod(counter, "<init>", "()V", false);
        publicMethod(counter, "isEmpty", "()Z", false);
        publicMethod(counter, "iterator", "()Ljava/util/Iterator;", false);
        publicMethod(counter, "addAll", LIST, false);
        publicMethod(counter, "get", "(Lappeng/api/stacks/AEKey;)J", false);
        publicMethod(counter, "add", "(Lappeng/api/stacks/AEKey;J)V", false);
        publicMethod(counter, "set", "(Lappeng/api/stacks/AEKey;J)V", false);

        var item = classes.api("appeng.api.stacks.AEItemKey", false);
        var fluid = classes.api("appeng.api.stacks.AEFluidKey", false);
        //? if 26.1.2 {
        /*checkResourceKey(item, "Lnet/neoforged/neoforge/transfer/item/ItemResource;");
        checkResourceKey(fluid, "Lnet/neoforged/neoforge/transfer/fluid/FluidResource;");
        *///?} else {
        publicMethod(item, "getId", "()Lnet/minecraft/resources/ResourceLocation;", false);
        publicMethod(fluid, "getId", "()Lnet/minecraft/resources/ResourceLocation;", false);
        publicMethod(item, "of", "(Lnet/minecraft/world/level/ItemLike;)Lappeng/api/stacks/AEItemKey;", true);
        publicMethod(fluid, "of", "(Lnet/minecraft/world/level/material/Fluid;)Lappeng/api/stacks/AEFluidKey;", true);
        //? if forge {
        publicMethod(item, "getItem", "()Lnet/minecraft/world/item/Item;", false);
        publicMethod(item, "getTag", "()Lnet/minecraft/nbt/CompoundTag;", false);
        publicMethod(item, "toStack", "()Lnet/minecraft/world/item/ItemStack;", false);
        publicMethod(item, "of", "(Lnet/minecraft/world/level/ItemLike;Lnet/minecraft/nbt/CompoundTag;)Lappeng/api/stacks/AEItemKey;", true);
        publicMethod(fluid, "hasTag", "()Z", false);
        //?} else {
        /*publicMethod(item, "getReadOnlyStack", "()Lnet/minecraft/world/item/ItemStack;", false);
        publicMethod(item, "of", "(Lnet/minecraft/world/item/ItemStack;)Lappeng/api/stacks/AEItemKey;", true);
        publicMethod(fluid, "toStack", "(I)Lnet/neoforged/neoforge/fluids/FluidStack;", false);
        *///?}
        //?}
    }

    //? if 26.1.2 {
    /*private static void checkResourceKey(ClassNode key, String resource) throws IOException {
        publicMethod(key, "toResource", "()" + resource, false);
        publicMethod(key, "of", "(" + resource + ")L" + key.name + ";", true);
    }
    *///?}

    static Ae2StorageLayout detect(ClassNode network) throws IOException {
        var listing = method(network, "getAvailableStacks", LIST, false);
        boolean iteration = false, surface = false, readsGuard = false, writesGuard = false;
        for (var instruction : listing.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals(network.name)) {
                if (call.name.equals("diveIteration")) {
                    if (iteration || !call.desc.equals(MODE + "Z") || call.getOpcode() != Opcodes.INVOKEVIRTUAL) return UNSUPPORTED;
                    iteration = true;
                }
                if (call.name.equals("surface") && call.desc.equals(MODE + "V")) {
                    if (!iteration || surface || call.getOpcode() != Opcodes.INVOKEVIRTUAL) return UNSUPPORTED;
                    surface = true;
                }
            }
            if (instruction instanceof FieldInsnNode field && field.owner.equals(network.name)
                    && field.name.equals("mountsInUse") && field.desc.equals("Z")) {
                readsGuard |= field.getOpcode() == Opcodes.GETFIELD;
                writesGuard |= field.getOpcode() == Opcodes.PUTFIELD;
            }
        }
        if (iteration) {
            //? if forge {
            var guard = method(network, "diveList", MODE + "Z", false);
            method(network, "diveIteration", MODE + "Z", false);
            method(network, "surface", MODE + "V", false);
            return surface && (guard.access & Opcodes.ACC_PRIVATE) != 0 ? PASS : UNSUPPORTED;
            //?} else {
            /*return UNSUPPORTED;
            *///?}
        }
        // Newer AE2 already revisits completed siblings and only rejects active recursion.
        if (!readsGuard || !writesGuard) return UNSUPPORTED;
        field(network, "mountsInUse", "Z", false);
        return ACTIVE;
    }
}
