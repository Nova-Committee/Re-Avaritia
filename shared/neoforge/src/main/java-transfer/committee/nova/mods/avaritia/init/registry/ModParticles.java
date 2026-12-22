package committee.nova.mods.avaritia.init.registry;

import committee.nova.mods.avaritia.Const;

import committee.nova.mods.avaritia.Avaritia;
import committee.nova.mods.avaritia.client.particle.ShockwaveParticleOptions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

//? if 26.4 {
import net.neoforged.neoforge.registries.DeferredHolder;
//?} else {
/*import java.util.function.Supplier;
*///?}

/**
 * Avaritia 粒子类型注册表。
 */
public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Const.MOD_ID);

    //? if 26.4 {
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CHARGE = PARTICLE_TYPES.register("charge", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, ParticleType<ShockwaveParticleOptions>> SHOCKWAVE_PARTICLE = PARTICLE_TYPES.register("shockwave", () -> new ParticleType<>(false) {
    //?} else {
    /*public static final Supplier<SimpleParticleType> CHARGE = PARTICLE_TYPES.register("charge", () -> new SimpleParticleType(false));

    public static final Supplier<ParticleType<ShockwaveParticleOptions>> SHOCKWAVE_PARTICLE = PARTICLE_TYPES.register("shockwave", () -> new ParticleType<>(false) {
    *///?}
        @Override
        public @NotNull MapCodec<ShockwaveParticleOptions> codec() {
            return ShockwaveParticleOptions.CODEC;
        }

        @Override
        public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, ShockwaveParticleOptions> streamCodec() {
            return ShockwaveParticleOptions.STREAM_CODEC;
        }
    });
}
