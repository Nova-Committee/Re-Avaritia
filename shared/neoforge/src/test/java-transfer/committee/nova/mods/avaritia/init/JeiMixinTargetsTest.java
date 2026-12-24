package committee.nova.mods.avaritia.init;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class JeiMixinTargetsTest {
    private static ClassNode read(String name) throws IOException {
        var node = new ClassNode();
        try (var in = JeiMixinTargetsTest.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
            assertNotNull(in, name);
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    @Test
    void onlyReadOptionalClassesOnClientsWithBothMods() throws Exception {
        for (int flags = 0; flags < 7; flags++) {
            assertFalse(JeiMixinTargets.enabled((flags & 4) != 0, (flags & 2) != 0, (flags & 1) != 0,
                    name -> fail("unexpected optional class read: " + name)));
        }
        assertTrue(JeiMixinTargets.enabled(true, true, true, JeiMixinTargetsTest::read));
    }

    @Test
    void installedPairMustHaveMatchingTooltipSignatures() {
        for (String name : new String[]{"getModNameForTooltip", "getType", "showItemModNameTooltip"}) {
            var failure = assertThrows(IOException.class, () -> JeiMixinTargets.check(type -> {
                var copy = read(type);
                copy.methods.stream().filter(m -> m.name.equals(name)).forEach(m -> m.desc = "()V");
                return copy;
            }));
            assertTrue(failure.getMessage().contains(name));
        }
    }
}
