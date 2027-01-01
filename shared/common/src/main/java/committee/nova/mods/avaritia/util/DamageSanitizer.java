package committee.nova.mods.avaritia.util;

/**
 * Guards lethal weapon damage and living-entity vitals against IEEE-754 float overflow and NaN propagation.
 */
public final class DamageSanitizer {
    /**
     * Finite lethal damage for thrown Infinity Tridents.
     *
     * <p>High enough to kill any target through armor and reductions while keeping ample headroom
     * below {@link Float#MAX_VALUE} so vanilla Resistance ({@code * 5..20}), Apothic Attributes
     * ({@code * 25} and critical strike multipliers), and mod damage handlers cannot overflow to
     * {@link Float#POSITIVE_INFINITY} and produce {@code Infinity - Infinity = NaN}.</p>
     */
    public static final float TRIDENT_DAMAGE = 1.0E18F;

    private DamageSanitizer() {
    }

    /** Clamps non-finite damage values back into the finite range. */
    public static float sanitizeDamage(float amount) {
        if (Float.isNaN(amount) || amount == Float.NEGATIVE_INFINITY) {
            return 0.0F;
        }
        if (amount == Float.POSITIVE_INFINITY) {
            return Float.MAX_VALUE;
        }
        return amount;
    }

    /** Prevents NaN, negative, or infinite absorption values from poisoning subsequent hits. */
    public static float sanitizeAbsorption(float amount) {
        if (Float.isNaN(amount) || amount <= 0.0F) {
            return 0.0F;
        }
        if (amount == Float.POSITIVE_INFINITY) {
            return Float.MAX_VALUE;
        }
        return amount;
    }

    /** Fallback health when repairing an entity whose stored health is already non-finite. */
    public static float recoveryHealth(float maxHealth) {
        return Float.isFinite(maxHealth) && maxHealth > 0.0F ? maxHealth : 1.0F;
    }
}
