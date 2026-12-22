package committee.nova.mods.avaritia.core.storage;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import org.apache.logging.log4j.LogManager;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.function.Consumer;

/** One file holds every owner's inventory. Never let a failed load become an empty replacement. */
public abstract class GuardedSavedData extends SavedData {
    private final boolean unavailable;

    protected GuardedSavedData() {
        unavailable = false;
    }

    /** Only the SavedDataType factory uses this constructor, after vanilla returned no value. */
    protected GuardedSavedData(Path file) {
        unavailable = !Files.notExists(file, LinkOption.NOFOLLOW_LINKS);
        if (unavailable) {
            LogManager.getLogger().error("Cannot safely load {}. Storage disabled, original file preserved. "
                    + "Check the load error and restore dependencies or a verified backup before restarting.", file);
        }
    }

    protected static Path dataDirectory(ServerLevel level) {
        if (level == null) throw new IllegalStateException("Cannot verify inventory file without a level");
        var root = level.getServer().getWorldPath(LevelResource.ROOT);
        return DimensionType.getStorageFolder(level.dimension(), root).resolve("data");
    }

    public final boolean isUnavailable() {
        return unavailable;
    }

    // computeIfAbsent unconditionally calls setDirty on the object returned by the factory.
    @Override
    public final void setDirty(boolean dirty) {
        super.setDirty(dirty && !unavailable);
    }

    protected static <D extends GuardedSavedData> Codec<D> guarded(Codec<D> codec, Consumer<CompoundTag> check) {
        return complete(codec.validate(value -> value.isUnavailable()
                ? DataResult.error(() -> "Unavailable storage cannot be saved") : DataResult.success(value)), check);
    }

    // Vanilla calls resultOrPartial even for errors several levels inside a component patch.
    static <A> Codec<A> complete(Codec<A> codec, Consumer<CompoundTag> check) {
        return Codec.of(codec, new Decoder<>() {
            @Override
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                try {
                    if (input instanceof CompoundTag root) check.accept(root);
                    var result = codec.decode(ops, input);
                    if (result.isSuccess()) return result;
                    return DataResult.error(result.error().orElseThrow()::message);
                } catch (RuntimeException failure) {
                    return DataResult.error(() -> "Invalid stored inventory: " + failure);
                }
            }
        });
    }
}
