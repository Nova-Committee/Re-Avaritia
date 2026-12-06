package committee.nova.mods.avaritia.client.tint;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;

public record RainbowTintSource() implements ItemTintSource {
    private static final long CYCLE_MILLIS = 18_000L;
    // Match the 64-tick loop of the legacy chest texture.
    private static final long INFINITY_CHEST_CYCLE_MILLIS = 3_200L;
    public static final MapCodec<RainbowTintSource> CODEC = MapCodec.unit(RainbowTintSource::new);

    public static int currentColor() {
        return colorAt(System.currentTimeMillis());
    }

    public static int infinityChestColor() {
        return infinityChestColorAt(System.currentTimeMillis());
    }

    static int infinityChestColorAt(long timeMillis) {
        return colorAt(timeMillis, INFINITY_CHEST_CYCLE_MILLIS);
    }

    static int colorAt(long timeMillis) {
        return colorAt(timeMillis, CYCLE_MILLIS);
    }

    private static int colorAt(long timeMillis, long cycleMillis) {
        float hue = Math.floorMod(timeMillis, cycleMillis) / (float) cycleMillis;
        return Color.HSBtoRGB(hue, 1.0F, 1.0F);
    }

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
        return currentColor();
    }

    @Override
    public MapCodec<? extends ItemTintSource> type() {
        return CODEC;
    }
}
