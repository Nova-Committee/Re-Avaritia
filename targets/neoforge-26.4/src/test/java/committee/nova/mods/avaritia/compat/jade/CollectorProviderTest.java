package committee.nova.mods.avaritia.compat.jade;

import org.junit.jupiter.api.Test;
import snownee.jade.api.IComponentProvider;
import snownee.jade.api.IServerDataProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CollectorProviderTest {
    @Test
    void collectorDataAndTooltipUseDistinctProvidersWithTheSameId() {
        var data = JadeCompat.CollectorDataProvider.INSTANCE;
        var tooltip = JadeCompat.CollectorComponentProvider.INSTANCE;
        assertFalse(IComponentProvider.class.isInstance(data));
        assertFalse(IServerDataProvider.class.isInstance(tooltip));
        assertEquals("avaritia:neutron_collector", data.getUid().toString());
        assertEquals(data.getUid(), tooltip.getUid());
    }
}
