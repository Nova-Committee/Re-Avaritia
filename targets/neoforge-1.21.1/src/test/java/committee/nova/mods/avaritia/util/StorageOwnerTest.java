package committee.nova.mods.avaritia.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageOwnerTest {
    @Test
    void acceptsCanonicalOwnerPathsIncludingNonRfcIds() {
        assertTrue("00000000-0000-0000-0009-01ab23456789".matches(StorageUtils.OWNER_DIRECTORY_REGEX));
        assertFalse("0-0-0-9-01ab23456789".matches(StorageUtils.OWNER_DIRECTORY_REGEX));
    }
}
