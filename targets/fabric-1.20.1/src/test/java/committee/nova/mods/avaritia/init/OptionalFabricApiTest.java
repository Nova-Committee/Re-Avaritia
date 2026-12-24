package committee.nova.mods.avaritia.init;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class OptionalFabricApiTest {
    private static final String ROOT = "committee/nova/mods/avaritia/";

    @Test
    void wheelIsAddedOnceByVanillaOptionsWithoutTheKeyBindingModule() throws IOException {
        var client = read("client/AvaritiaModClient");
        assertFalse(referencesFabricApi(client));
        var options = read("init/mixins/ClientOptionsMixin");
        assertFalse(referencesFabricApi(options));
        int bindings = 0;
        for (var method : options.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETSTATIC
                        && field.owner.equals(ROOT + "client/ModeWheelClient") && field.name.equals("KEY")) bindings++;
            }
        }
        assertEquals(1, bindings);
    }

    @Test
    void playerOwnedBlackHolesDoNotDirectlyLinkTheOptionalEventModule() throws IOException {
        assertFalse(referencesFabricApi(read("common/entity/GapingVoidEntity")));
    }

    private static boolean referencesFabricApi(ClassNode type) {
        for (var method : type.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof FieldInsnNode field && field.owner.startsWith("net/fabricmc/fabric/api/")) return true;
                if (instruction instanceof MethodInsnNode call && call.owner.startsWith("net/fabricmc/fabric/api/")) return true;
            }
        }
        return false;
    }

    private static ClassNode read(String name) throws IOException {
        var type = new ClassNode();
        try (var stream = OptionalFabricApiTest.class.getResourceAsStream("/" + ROOT + name + ".class")) {
            assertNotNull(stream);
            new ClassReader(stream).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return type;
    }
}
