package committee.nova.mods.avaritia.client.screen;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InfinityBucketScreenTest {
    @Test
    void matchingCreatureAddsOneRowWithItsOriginalBucketIndex() throws IOException {
        // The menu can select a stored fish even if the screen never adds its row.
        String screen = Files.readString(Path.of(
                "src/main/java/committee/nova/mods/avaritia/client/screen/InfinityBucketScreen.java"))
                .replaceAll("//[^\\r\\n]*|(?s:/\\*.*?\\*/)|\\s+", "");
        int start = screen.indexOf("sourceCount=creatures.size();");
        int end = screen.indexOf("sourceCount=fluids.size();", start);
        assertTrue(start >= 0 && end > start, "Missing creature cache branch");
        String branch = screen.substring(start, end);
        assertTrue(branch.contains("creature=creatures.creatures().get(i);"));
        assertTrue(branch.contains("if(matches(filter,name,id)){"));
        assertEquals(1, branch.split("rows\\.add\\(", -1).length - 1, "Append each matching creature once");
        assertTrue(branch.contains("rows.add(newRow(i,null,creature,name,Component.literal(id),id,icon));"),
                "A filtered row must carry the source index, creature, name, registry id and icon");
    }
}
