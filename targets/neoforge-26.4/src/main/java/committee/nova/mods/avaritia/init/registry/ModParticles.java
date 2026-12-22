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

import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Avaritia 粒子类型注册表。
 */
public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Const.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CHARGE = PARTICLE_TYPES.register("charge", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, ParticleType<ShockwaveParticleOptions>> SHOCKWAVE_PARTICLE = PARTICLE_TYPES.register("shockwave", () -> new ParticleType<>(false) {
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
