package committee.nova.mods.avaritia.init;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;

/** Inspect optional dependencies before linking a class from their API. */
@FunctionalInterface
interface MixinTargets {
    ClassNode read(String name) throws ClassNotFoundException, IOException;

    default ClassNode api(String name, boolean isInterface) throws IOException, ClassNotFoundException {
        var type = read(name);
        if ((type.access & Opcodes.ACC_PUBLIC) == 0 || ((type.access & Opcodes.ACC_INTERFACE) != 0) != isInterface) {
            throw new IOException("unexpected type or visibility: " + name);
        }
        return type;
    }

    static MethodNode publicMethod(ClassNode type, String name, String descriptor, boolean isStatic) throws IOException {
        var result = method(type, name, descriptor, isStatic);
        if ((result.access & Opcodes.ACC_PUBLIC) == 0) throw new IOException(type.name + '.' + name + " is not public");
        return result;
    }

    static MethodNode method(ClassNode type, String name, String descriptor, boolean isStatic) throws IOException {
        for (var method : type.methods) {
            if (name.equals(method.name) && descriptor.equals(method.desc)
                    && ((method.access & Opcodes.ACC_STATIC) != 0) == isStatic) return method;
        }
        throw new IOException(type.name + '.' + name + descriptor);
    }

    static void field(ClassNode type, String name, String descriptor, boolean isStatic) throws IOException {
        for (var field : type.fields) {
            if (name.equals(field.name) && descriptor.equals(field.desc)
                    && ((field.access & Opcodes.ACC_STATIC) != 0) == isStatic
                    && (!isStatic || (field.access & Opcodes.ACC_PUBLIC) != 0)) return;
        }
        throw new IOException(type.name + '.' + name + ':' + descriptor);
    }

    static void requireCall(ClassNode owner, String name, String descriptor, ClassNode target, int expected) throws IOException {
        publicMethod(target, name, descriptor, false);
        var method = publicMethod(owner, name, descriptor, false);
        int calls = 0;
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEINTERFACE
                    && target.name.equals(call.owner) && name.equals(call.name) && descriptor.equals(call.desc)) calls++;
        }
        if (calls != expected) throw new IOException(owner.name + '.' + name + " expected " + expected
                + " calls to " + target.name + '.' + name + descriptor + ", found " + calls);
    }
}
