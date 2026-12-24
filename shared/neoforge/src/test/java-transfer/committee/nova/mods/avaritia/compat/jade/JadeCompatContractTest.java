package committee.nova.mods.avaritia.compat.jade;

import committee.nova.mods.avaritia.common.block.collector.NeutronCollectorBlock;
import org.junit.jupiter.api.Test;
import snownee.jade.api.IComponentProvider;
import snownee.jade.api.IJadeProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static committee.nova.mods.avaritia.ContractSources.MAIN_SOURCES;
import static org.junit.jupiter.api.Assertions.*;

class JadeCompatContractTest {
    private static final Path SOURCE = MAIN_SOURCES.resolve("compat/jade/JadeCompat.java");

    @Test
    void collectorDataAndTooltipUseSeparateProvidersWithTheSameId() {
        var plugin = new JadeCompat();
        var providers = new ArrayList<IJadeProvider>();
        plugin.register(recordCollector(IWailaCommonRegistration.class, providers));
        assertEquals(1, providers.size());
        assertInstanceOf(IServerDataProvider.class, providers.get(0));
        assertFalse(providers.get(0) instanceof IComponentProvider<?>);

        plugin.registerClient(recordCollector(IWailaClientRegistration.class, providers));
        assertEquals(2, providers.size());
        assertInstanceOf(IComponentProvider.class, providers.get(1));
        assertEquals("avaritia:neutron_collector", providers.get(0).getUid().toString());
        assertEquals(providers.get(0).getUid(), providers.get(1).getUid());
    }

    private static <T> T recordCollector(Class<T> type, List<IJadeProvider> providers) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (args[1] == NeutronCollectorBlock.class) providers.add((IJadeProvider) args[0]);
            return null;
        }));
    }

    @Test
    void livingEntityTooltipReadsTheSyncedMarkAndShowsRemainingSeconds() throws IOException {
        String source = Files.readString(SOURCE).replaceAll("\\s+", "");

        assertAll(
                () -> assertTrue(source.contains(
                        "registerEntityComponent(SpearMarkComponentProvider.INSTANCE,LivingEntity.class)")),
                () -> assertTrue(source.contains("SpearMarkmark=SpearMarkUtils.getActiveMark(target)")),
                () -> assertTrue(source.contains("mark.remainingTicks(target.level().getGameTime())")),
                () -> assertTrue(source.contains("tooltip.avaritia.jade.spear_mark")),
                () -> assertTrue(source.contains("returnConst.rl(\"spear_mark\")"))
        );
    }
}
