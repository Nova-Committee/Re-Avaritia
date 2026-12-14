package committee.nova.mods.avaritia.core.channel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

import java.util.Map;

/** The extra balances belong to the save only. Channel.Data is also used on the wire. */
record StoredChannel(ChannelInfo reference, Channel.Data data, String generation, Map<String, Long> extraEnergies) {
    static final Codec<StoredChannel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ChannelInfo.CODEC.fieldOf("reference").forGetter(StoredChannel::reference),
            Channel.DATA_CODEC.fieldOf("data").forGetter(StoredChannel::data),
            Codec.STRING.optionalFieldOf("generation", "").forGetter(StoredChannel::generation),
            Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_LONG).optionalFieldOf("extra_energies", Map.of())
                    .forGetter(StoredChannel::extraEnergies)
    ).apply(instance, StoredChannel::new));

    StoredChannel {
        extraEnergies = Map.copyOf(extraEnergies);
    }

    StoredChannel(ChannelInfo reference, ServerChannel channel) {
        this(reference, channel.data(), channel.generation(), channel.extraEnergies);
    }
}
