package committee.nova.mods.avaritia.core.channel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.core.storage.StoredInventory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ExtraCodecs;

import java.util.Map;
import java.util.Set;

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

    static void checkTag(CompoundTag entry) {
        StoredInventory.fields(entry, Set.of("reference", "data", "generation", "extra_energies"));
        var ref = entry.getCompound("reference").orElseThrow();
        StoredInventory.fields(ref, Set.of("owner", "id"));
        StoredInventory.uuid(ref, "owner");
        StoredInventory.integer(ref.get("id"), "channel id", 0, ChannelInfo.MAX_ID);
        var data = entry.getCompound("data").orElseThrow();
        StoredInventory.fields(data, Set.of("name", "items", "fluids", "energy"));
        StoredInventory.resources(data, "items");
        StoredInventory.resources(data, "fluids");
        if (data.contains("energy")) StoredInventory.integer(data.get("energy"), "energy", 0, Long.MAX_VALUE);
        if (entry.contains("extra_energies")) {
            for (var balance : entry.getCompound("extra_energies").orElseThrow().entrySet()) {
                StoredInventory.integer(balance.getValue(), balance.getKey(), 1, Long.MAX_VALUE);
            }
        }
    }

    void checkCapacity() {
        if (extraEnergies.containsKey("avaritia:forge_energy") || data.items().stream().anyMatch(e -> e.resource().isEmpty())
                || data.fluids().stream().anyMatch(e -> e.resource().isEmpty())) {
            throw new IllegalArgumentException("Invalid resource in " + reference);
        }
        long variants = (long) extraEnergies.size() + (data.energy() > 0 ? 1 : 0)
                + StoredInventory.variants(data.items(), Channel.ItemEntry::resource, Channel.ItemEntry::amount)
                + StoredInventory.variants(data.fluids(), Channel.FluidEntry::resource, Channel.FluidEntry::amount);
        if (variants > Channel.MAX_VARIANTS) throw new IllegalArgumentException("Too many variants in " + reference);
    }

    StoredChannel(ChannelInfo reference, ServerChannel channel) {
        this(reference, channel.data(), channel.generation(), channel.extraEnergies);
    }
}
