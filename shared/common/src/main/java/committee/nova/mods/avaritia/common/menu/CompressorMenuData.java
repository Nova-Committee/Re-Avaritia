package committee.nova.mods.avaritia.common.menu;

import net.minecraft.world.inventory.ContainerData;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

public final class CompressorMenuData implements ContainerData {
    public static final int PROGRESS = 0;
    public static final int MATERIAL_COUNT = 2;
    public static final int MATERIALS_REQUIRED = 4;
    public static final int TIME_REQUIRED = 6;
    public static final int LOCKED = 8;
    public static final int INPUT_COUNT = 9;
    public static final int SIZE = 11;

    private final IntSupplier inputCount;
    private final IntSupplier progress;
    private final IntSupplier materialCount;
    private final IntSupplier materialsRequired;
    private final IntSupplier timeRequired;
    private final BooleanSupplier locked;

    public CompressorMenuData(IntSupplier progress, IntSupplier materialCount, IntSupplier materialsRequired,
                              IntSupplier timeRequired, BooleanSupplier locked, IntSupplier inputCount) {
        this.inputCount = inputCount;
        this.progress = progress;
        this.materialCount = materialCount;
        this.materialsRequired = materialsRequired;
        this.timeRequired = timeRequired;
        this.locked = locked;
    }

    @Override
    public int get(int index) {
        if (index == LOCKED) return locked.getAsBoolean() ? 1 : 0;
        if (index == INPUT_COUNT || index == INPUT_COUNT + 1) {
            return (short) (inputCount.getAsInt() >>> ((index - INPUT_COUNT) * Short.SIZE));
        }
        int value = switch (index & ~1) {
            case PROGRESS -> progress.getAsInt();
            case MATERIAL_COUNT -> materialCount.getAsInt();
            case MATERIALS_REQUIRED -> materialsRequired.getAsInt();
            case TIME_REQUIRED -> timeRequired.getAsInt();
            default -> throw new IndexOutOfBoundsException(index);
        };
        // Vanilla carries signed shorts. Keeping their signed form also preserves the data-slot change cache.
        return (short) (value >>> ((index & 1) * Short.SIZE));
    }

    @Override
    public void set(int index, int value) {
        // The server owns these values. The client receives them in its own SimpleContainerData.
    }

    @Override
    public int getCount() {
        return SIZE;
    }

    public static int readInt(ContainerData data, int low) {
        return (data.get(low) & 0xFFFF) | ((data.get(low + 1) & 0xFFFF) << Short.SIZE);
    }
}
