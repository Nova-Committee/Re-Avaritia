package committee.nova.mods.avaritia.init;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class Ae2StorageLayoutTest {
    private static ClassNode network() throws IOException {
        return read("appeng.me.storage.NetworkStorage");
    }

    private static ClassNode read(String name) throws IOException {
        var node = new ClassNode();
        try (var in = Ae2StorageLayoutTest.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
            assertNotNull(in);
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    @Test
    void allStorageHooksAreRequiredTogether() throws Exception {
        assertEquals(Ae2StorageLayout.PASS, Ae2StorageLayout.inspect(Ae2StorageLayoutTest::read));
        for (String member : new String[]{"getDelegate", "voidOverflow", "STORAGE", "insert", "extract", "getAvailableStacks"}) {
            assertThrows(IOException.class, () -> Ae2StorageLayout.inspect(name -> {
                var type = read(name);
                type.fields.removeIf(field -> field.name.equals(member));
                type.methods.removeIf(method -> method.name.equals(member));
                return type;
            }), member);
        }
        assertThrows(IOException.class, () -> Ae2StorageLayout.inspect(name -> {
            var type = read(name);
            type.methods.stream().filter(method -> method.name.equals("extract")).forEach(method -> method.instructions.clear());
            return type;
        }));
    }

    @Test
    void oldItemKeysRemainUsableWithoutReadOnlyStack() throws Exception {
        assertEquals(Ae2StorageLayout.PASS, Ae2StorageLayout.inspect(name -> {
            var type = read(name);
            type.methods.removeIf(method -> method.name.equals("getReadOnlyStack"));
            return type;
        }));
        for (String owner : new String[]{"Ae2Keys", "AvaritiaMEStorage"}) {
            var type = read("committee.nova.mods.avaritia.init.compat.ae2." + owner);
            for (var method : type.methods) {
                for (var instruction : method.instructions) {
                    if (instruction instanceof MethodInsnNode call && call.owner.equals("appeng/api/stacks/AEItemKey")) {
                        assertNotEquals("getReadOnlyStack", call.name, owner);
                    }
                }
            }
        }
    }

    @Test
    void missingTransferMethodsBlockRegistration() {
        for (String member : new String[]{"toStack", "getTag", "of", "iterator", "add", "get", "set", "hasTag"}) {
            var failure = assertThrows(IOException.class, () -> Ae2StorageLayout.inspect(name -> {
                var type = read(name);
                type.methods.removeIf(method -> method.name.equals(member));
                return type;
            }));
            assertTrue(failure.getMessage().contains("." + member + "("), member);
        }
    }

    @Test
    void passBasedListingNeedsTheExactShadow() throws IOException {
        var type = network();
        assertEquals(Ae2StorageLayout.PASS, Ae2StorageLayout.detect(type));
        type.methods.stream().filter(m -> m.name.equals("diveList")).findFirst().orElseThrow().desc = "()Z";
        assertThrows(IOException.class, () -> Ae2StorageLayout.detect(type));
    }

    @Test
    void ambiguousIterationCallsAreNotReplayed() throws IOException {
        var type = network();
        var code = type.methods.stream().filter(m -> m.name.equals("getAvailableStacks")).findFirst().orElseThrow().instructions;
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, type.name, "diveIteration", "(Lappeng/api/config/Actionable;)Z"));
        assertEquals(Ae2StorageLayout.UNSUPPORTED, Ae2StorageLayout.detect(type));
    }

    @Test
    void activeGuardDoesNotNeedEitherLegacyMethod() throws IOException {
        var type = network();
        type.methods.removeIf(m -> m.name.startsWith("dive") || m.name.equals("surface"));
        var code = type.methods.stream().filter(m -> m.name.equals("getAvailableStacks")).findFirst().orElseThrow().instructions;
        code.clear();
        assertEquals(Ae2StorageLayout.UNSUPPORTED, Ae2StorageLayout.detect(type));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, "mountsInUse", "Z"));
        code.add(new FieldInsnNode(Opcodes.PUTFIELD, type.name, "mountsInUse", "Z"));
        assertEquals(Ae2StorageLayout.ACTIVE, Ae2StorageLayout.detect(type));
    }
}
