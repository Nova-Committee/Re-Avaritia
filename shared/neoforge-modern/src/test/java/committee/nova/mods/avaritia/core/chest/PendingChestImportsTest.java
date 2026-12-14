package committee.nova.mods.avaritia.core.chest;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PendingChestImportsTest {
    @Test
    void failedImportOnlyReservesTheAffectedOwnerAndChannel() {
        var pending = new PendingChestImports();
        var owner = UUID.randomUUID();
        var channel = UUID.randomUUID();
        assertTrue(pending.isEmpty());
        pending.reserve(owner, channel);
        assertFalse(pending.isEmpty());
        assertTrue(pending.blocksCreation(owner, channel));
        assertFalse(pending.blocksCreation(UUID.randomUUID(), channel));
        assertFalse(pending.blocksCreation(owner, UUID.randomUUID()));
        assertFalse(new PendingChestImports().blocksCreation(owner, channel));
    }

    @Test
    void incompleteEnumerationReservesOnlyTheUnknownScope() {
        var pending = new PendingChestImports();
        var owner = UUID.randomUUID();
        var other = UUID.randomUUID();
        var channel = UUID.randomUUID();
        pending.reserveOwner(owner);
        assertFalse(pending.isEmpty());
        assertTrue(pending.blocksCreation(owner, channel));
        assertFalse(pending.blocksCreation(other, channel));
        pending.reserveAll();
        assertTrue(pending.blocksCreation(other, channel));
        assertFalse(pending.isEmpty());
    }
}
