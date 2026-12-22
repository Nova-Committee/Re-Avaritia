package committee.nova.mods.avaritia.core.channel;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ExtraCodecs;

import java.util.HashMap;
import java.util.Map;

/** BaseMapCodec checks duplicates by scanning a growing array. Compound keys are already unique. */
final class ExtraEnergyCodec implements Decoder<Map<String, Long>> {
    private static final Codec<Map<String, Long>> FORMAT = Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_LONG);
    static final Codec<Map<String, Long>> CODEC = Codec.of(FORMAT, new ExtraEnergyCodec());

    @Override
    public <T> DataResult<Pair<Map<String, Long>, T>> decode(DynamicOps<T> ops, T input) {
        if (!(input instanceof CompoundTag tag)) return FORMAT.decode(ops, input);
        var balances = new HashMap<String, Long>();
        for (var entry : tag.entrySet()) {
            if (!(entry.getValue() instanceof NumericTag amount) || amount.getId() > Tag.TAG_LONG || amount.longValue() <= 0) {
                return DataResult.error(() -> "Invalid integer for " + entry.getKey() + ": " + entry.getValue());
            }
            balances.put(entry.getKey(), amount.longValue());
        }
        return DataResult.success(Pair.of(Map.copyOf(balances), input));
    }
}
