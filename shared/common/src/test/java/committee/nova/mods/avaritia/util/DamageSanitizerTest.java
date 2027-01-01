package committee.nova.mods.avaritia.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageSanitizerTest {
    @Test
    void tridentDamageSurvivesResistanceApothicCritAndProjectEWithoutOverflow() {
        float base = DamageSanitizer.TRIDENT_DAMAGE;
        assertTrue(Float.isFinite(base) && base > 0.0F);

        // Vanilla Resistance I-IV (j = 20, 15, 10, 5) and Apothic Attributes redirect (j = 25).
        for (int j : new int[]{5, 10, 15, 20, 25}) {
            float afterResistance = vanillaResistanceAbsorb(base, j);
            assertTrue(Float.isFinite(afterResistance), "damage must remain finite for j=" + j);
            assertTrue(afterResistance > 1.0E12F, "damage must remain lethal for j=" + j);
        }

        // Apothic critical strike followed by ProjectE (damage - damage * reduction) and Apothic armor.
        float afterCrit = base * 100.0F;
        assertTrue(Float.isFinite(afterCrit));
        float afterProjectE = afterCrit - afterCrit * 0.0F;
        assertTrue(Float.isFinite(afterProjectE) && afterProjectE > 1.0E12F);
        float armorScale = 10.0F + afterProjectE / 2.0F;
        float afterApothicArmor = afterProjectE * (armorScale / (armorScale + 20.0F));
        assertTrue(Float.isFinite(afterApothicArmor) && afterApothicArmor > 1.0E12F);

        // Neutron Wolf Armor full reduction: finite * 0.0 must stay 0.0, never NaN.
        double wolfRemaining = base * Math.max(0.0D, 1.0D - 1.0D);
        assertEquals(0.0D, wolfRemaining);
    }

    @Test
    void refusedLethalTridentHitAndLightningFollowUpKeepVitalsFinite() {
        // Pre-fix baseline: Float.MAX_VALUE * 25 overflows to Infinity and poisons absorption + health with NaN.
        Vitals preFix = simulateTridentAndLightning(Float.MAX_VALUE, 25, true, false);
        assertTrue(Float.isNaN(preFix.absorption), "unfixed Float.MAX_VALUE reproduces NaN absorption");
        assertTrue(Float.isNaN(preFix.health), "unfixed Float.MAX_VALUE reproduces NaN health after lightning");

        // Post-fix: finite trident damage never overflows even without mixin clamping, and kills when not refused.
        for (int j : new int[]{5, 10, 15, 20, 25}) {
            Vitals refused = simulateTridentAndLightning(DamageSanitizer.TRIDENT_DAMAGE, j, true, true);
            assertTrue(Float.isFinite(refused.absorption) && refused.absorption >= 0.0F);
            assertTrue(Float.isFinite(refused.health) && refused.health > 0.0F);

            Vitals lethal = simulateTridentAndLightning(DamageSanitizer.TRIDENT_DAMAGE, j, false, true);
            assertTrue(Float.isFinite(lethal.absorption) && lethal.absorption >= 0.0F);
            assertEquals(0.0F, lethal.health);
        }

        // Even if another mod injects Float.MAX_VALUE and overflows in magic absorb, sanitizer keeps vitals finite.
        Vitals sanitizedExternal = simulateTridentAndLightning(Float.MAX_VALUE, 25, true, true);
        assertTrue(Float.isFinite(sanitizedExternal.absorption) && sanitizedExternal.absorption >= 0.0F);
        assertTrue(Float.isFinite(sanitizedExternal.health) && sanitizedExternal.health > 0.0F);
    }

    @Test
    void sanitizersClampNonFiniteValuesAndPreserveFiniteInputs() {
        assertEquals(0.0F, DamageSanitizer.sanitizeDamage(Float.NaN));
        assertEquals(0.0F, DamageSanitizer.sanitizeDamage(Float.NEGATIVE_INFINITY));
        assertEquals(Float.MAX_VALUE, DamageSanitizer.sanitizeDamage(Float.POSITIVE_INFINITY));
        assertEquals(Float.MAX_VALUE, DamageSanitizer.sanitizeDamage(Float.MAX_VALUE));
        assertEquals(42.5F, DamageSanitizer.sanitizeDamage(42.5F));
        assertEquals(-1.0F, DamageSanitizer.sanitizeDamage(-1.0F));

        assertEquals(0.0F, DamageSanitizer.sanitizeAbsorption(Float.NaN));
        assertEquals(0.0F, DamageSanitizer.sanitizeAbsorption(Float.NEGATIVE_INFINITY));
        assertEquals(0.0F, DamageSanitizer.sanitizeAbsorption(-3.0F));
        assertEquals(Float.MAX_VALUE, DamageSanitizer.sanitizeAbsorption(Float.POSITIVE_INFINITY));
        assertEquals(8.0F, DamageSanitizer.sanitizeAbsorption(8.0F));

        assertEquals(20.0F, DamageSanitizer.recoveryHealth(20.0F));
        assertEquals(1.0F, DamageSanitizer.recoveryHealth(Float.NaN));
        assertEquals(1.0F, DamageSanitizer.recoveryHealth(Float.POSITIVE_INFINITY));
        assertEquals(1.0F, DamageSanitizer.recoveryHealth(0.0F));
        assertEquals(1.0F, DamageSanitizer.recoveryHealth(-5.0F));
        assertFalse(Float.isNaN(DamageSanitizer.recoveryHealth(Float.NaN)));
    }

    private static float vanillaResistanceAbsorb(float damageAmount, int j) {
        float scaled = damageAmount * (float) j;
        return Math.max(scaled / 25.0F, 0.0F);
    }

    private static Vitals simulateTridentAndLightning(float incomingDamage, int resistanceFactor,
                                                      boolean refuseLethalHit, boolean applySanitizer) {
        Vitals vitals = new Vitals(20.0F, 20.0F, 0.0F);

        float damage = applySanitizer ? DamageSanitizer.sanitizeDamage(incomingDamage) : incomingDamage;
        damage = vanillaResistanceAbsorb(damage, resistanceFactor);
        if (applySanitizer) {
            damage = DamageSanitizer.sanitizeDamage(damage);
        }

        // Mirrors vanilla Player.actuallyHurt absorption subtraction.
        float remaining = Math.max(damage - vitals.absorption, 0.0F);
        vitals.setAbsorption(vitals.absorption - (damage - remaining), applySanitizer);

        if (!refuseLethalHit && remaining != 0.0F) {
            vitals.setHealth(vitals.health - remaining, applySanitizer);
            return vitals;
        }

        // Refused lethal hit (e.g., canceled LivingDamageEvent or totem leaving player alive),
        // followed by the trident's 5.0F lightning strike.
        float lightning = 5.0F;
        float lightningRemaining = Math.max(lightning - vitals.absorption, 0.0F);
        vitals.setAbsorption(vitals.absorption - (lightning - lightningRemaining), applySanitizer);
        if (lightningRemaining != 0.0F) {
            vitals.setHealth(vitals.health - lightningRemaining, applySanitizer);
        }
        return vitals;
    }

    private static final class Vitals {
        private final float maxHealth;
        private float health;
        private float absorption;

        private Vitals(float health, float maxHealth, float absorption) {
            this.health = health;
            this.maxHealth = maxHealth;
            this.absorption = absorption;
        }

        private void setAbsorption(float value, boolean sanitize) {
            float next = sanitize ? DamageSanitizer.sanitizeAbsorption(value) : (value < 0.0F ? 0.0F : value);
            this.absorption = next;
        }

        private void setHealth(float value, boolean sanitize) {
            if (sanitize && Float.isNaN(value)) {
                if (!Float.isFinite(this.health)) {
                    this.health = DamageSanitizer.recoveryHealth(this.maxHealth);
                }
                return;
            }
            // Mirrors vanilla Mth.clamp(value, 0.0F, maxHealth): NaN < 0.0F is false, Math.min(NaN, max) is NaN.
            this.health = value < 0.0F ? 0.0F : Math.min(value, this.maxHealth);
        }
    }
}
