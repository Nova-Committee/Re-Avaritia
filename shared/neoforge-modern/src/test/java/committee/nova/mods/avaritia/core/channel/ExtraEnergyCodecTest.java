package committee.nova.mods.avaritia.core.channel;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ExtraCodecs;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExtraEnergyCodecTest {
    @Test
    void preservesOriginalEncodingAndLargeBalances() {
        var format = Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_LONG);
        var balances = Map.of("test:eu", 9007199254740993L, "legacy.RF", Long.MAX_VALUE);
        var tag = format.encodeStart(NbtOps.INSTANCE, balances).getOrThrow();
        assertEquals(tag, ExtraEnergyCodec.CODEC.encodeStart(NbtOps.INSTANCE, balances).getOrThrow());
        assertEquals(format.decode(NbtOps.INSTANCE, tag).getOrThrow(),
                ExtraEnergyCodec.CODEC.decode(NbtOps.INSTANCE, tag).getOrThrow());
        assertEquals(Map.of(), ExtraEnergyCodec.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow());
    }

    @Test
    void rejectsPartialBalancesAndLossyNumericConversions() {
        var tag = new CompoundTag();
        tag.putLong("keep", 3);
        tag.putInt("key", 1);
        assertEquals(Map.of("keep", 3L, "key", 1L), ExtraEnergyCodec.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
        tag.putDouble("key", 1.25);
        assertTrue(ExtraEnergyCodec.CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial().isEmpty());
        tag.putLong("key", 0);
        assertTrue(ExtraEnergyCodec.CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial().isEmpty());
        tag.putString("key", "3");
        assertTrue(ExtraEnergyCodec.CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial().isEmpty());
    }

    @Test
    void readsEveryKeyAtTheChannelLimit() {
        var tag = new CompoundTag();
        for (int i = 0; i < Channel.MAX_VARIANTS; i++) tag.putLong("legacy." + i, i + 1);
        var balances = ExtraEnergyCodec.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(Channel.MAX_VARIANTS, balances.size());
        for (int i = 0; i < Channel.MAX_VARIANTS; i++) assertEquals(i + 1L, balances.get("legacy." + i));
    }
}
