package committee.nova.mods.avaritia.init;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Identify the recursion guard used by the listing itself, without loading AE2 classes. */
enum Ae2StorageLayout {
    PASS, ACTIVE, UNSUPPORTED;

    static final String NETWORK = "appeng.me.storage.NetworkStorage";
    private static final String MODE = "(Lappeng/api/config/Actionable;)";

    static Ae2StorageLayout detect(ClassNode network) {
        var listing = method(network, "getAvailableStacks", "(Lappeng/api/stacks/KeyCounter;)V");
        if (listing == null) return UNSUPPORTED;
        boolean iteration = false, surface = false, readsGuard = false, writesGuard = false;
        for (var instruction : listing.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals(network.name)) {
                if (call.name.equals("diveIteration")) {
                    if (!call.desc.equals(MODE + "Z") || call.getOpcode() != Opcodes.INVOKEVIRTUAL) return UNSUPPORTED;
                    iteration = true;
                }
                if (call.name.equals("surface") && call.desc.equals(MODE + "V")) surface = true;
            }
            if (instruction instanceof FieldInsnNode field && field.owner.equals(network.name)
                    && field.name.equals("mountsInUse") && field.desc.equals("Z")) {
                readsGuard |= field.getOpcode() == Opcodes.GETFIELD;
                writesGuard |= field.getOpcode() == Opcodes.PUTFIELD;
            }
        }
        if (iteration) {
            var guard = method(network, "diveList", MODE + "Z");
            return surface && guard != null && (guard.access & Opcodes.ACC_PRIVATE) != 0
                    && method(network, "diveIteration", MODE + "Z") != null && method(network, "surface", MODE + "V") != null
                    ? PASS : UNSUPPORTED;
        }
        // Newer AE2 already revisits completed siblings and only rejects active recursion.
        return readsGuard && writesGuard ? ACTIVE : UNSUPPORTED;
    }

    private static MethodNode method(ClassNode type, String name, String descriptor) {
        for (var method : type.methods) {
            if (method.name.equals(name) && method.desc.equals(descriptor) && (method.access & Opcodes.ACC_STATIC) == 0) {
                return method;
            }
        }
        return null;
    }
}
