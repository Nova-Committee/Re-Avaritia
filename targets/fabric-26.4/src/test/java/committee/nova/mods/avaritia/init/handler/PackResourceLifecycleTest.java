package committee.nova.mods.avaritia.init.handler;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.KnownPack;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class PackResourceLifecycleTest {
    private static final Identifier INFINITY_DAMAGE = Identifier.parse("avaritia:damage_type/infinity.json");
    private static final RegistrationInfo EXPERIMENTAL = new RegistrationInfo(Optional.empty(), Lifecycle.experimental());

    @Test
    void packagedInfinityDamageHasStableLifecycle() {
        var registration = PackResourceHandler.builtinDamageRegistration(EXPERIMENTAL, INFINITY_DAMAGE, "mod/avaritia/0");
        assertSame(Lifecycle.stable(), registration.lifecycle());
        assertEquals(Optional.empty(), registration.knownPackInfo());
    }

    @Test
    void registrationKeepsKnownPackIdentity() {
        var knownPack = Optional.of(new KnownPack("avaritia", "data", "fixture-version"));
        var original = new RegistrationInfo(knownPack, Lifecycle.experimental());
        var registration = PackResourceHandler.builtinDamageRegistration(original, INFINITY_DAMAGE, "mod/avaritia/1");
        assertSame(Lifecycle.stable(), registration.lifecycle());
        assertEquals(knownPack, registration.knownPackInfo());
    }

    @Test
    void thirdPartyOverrideKeepsItsOriginalLifecycle() {
        assertSame(EXPERIMENTAL, PackResourceHandler.builtinDamageRegistration(EXPERIMENTAL, INFINITY_DAMAGE, "file/override"));
        assertSame(EXPERIMENTAL, PackResourceHandler.builtinDamageRegistration(EXPERIMENTAL, INFINITY_DAMAGE, "mod/avaritia_addon/0"));
    }

    @Test
    void otherEntriesFromTheSamePackKeepTheirOriginalLifecycle() {
        var thirdPartyDamage = Identifier.parse("example:damage_type/infinity.json");
        var otherAvaritiaDamage = Identifier.parse("avaritia:damage_type/test.json");
        assertSame(EXPERIMENTAL, PackResourceHandler.builtinDamageRegistration(EXPERIMENTAL, thirdPartyDamage, "mod/avaritia/0"));
        assertSame(EXPERIMENTAL, PackResourceHandler.builtinDamageRegistration(EXPERIMENTAL, otherAvaritiaDamage, "mod/avaritia/0"));
    }
}
