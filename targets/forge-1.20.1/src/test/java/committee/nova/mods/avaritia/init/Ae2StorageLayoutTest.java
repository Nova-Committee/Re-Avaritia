package committee.nova.mods.avaritia.init;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class Ae2StorageLayoutTest {
    private static ClassNode network() throws IOException {
        var node = new ClassNode();
        try (var in = Ae2StorageLayoutTest.class.getResourceAsStream("/appeng/me/storage/NetworkStorage.class")) {
            assertNotNull(in);
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    @Test
    void passBasedListingNeedsTheExactShadow() throws IOException {
        var type = network();
        assertEquals(Ae2StorageLayout.PASS, Ae2StorageLayout.detect(type));
        type.methods.stream().filter(m -> m.name.equals("diveList")).findFirst().orElseThrow().desc = "()Z";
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
