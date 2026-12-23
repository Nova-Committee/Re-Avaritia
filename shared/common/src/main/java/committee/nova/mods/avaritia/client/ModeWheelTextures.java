package committee.nova.mods.avaritia.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;

//? if >=1.21.11 {
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
//?} else {
/*import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
*///?}

import static committee.nova.mods.avaritia.client.ModeWheelSurface.*;

/** One atlas per layout, owned by the client's texture manager. No work is scheduled by the HUD. */
public final class ModeWheelTextures {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int[] COUNTS = {2, 3, 4, 6};

    //? if >=1.21.11 {
    private static Identifier id(int count, String suffix) {
        return Identifier.fromNamespaceAndPath("avaritia", "textures/gui/mode_wheel_" + count + suffix + ".png");
    }

    public static void register(TextureManager manager) {
        for (int count : COUNTS) {
            var key = id(count, "");
            // Register unloaded so vanilla schedules prepare on its reload pool, including the first load.
            //? if >=26.4 {
            /*manager.registerProvider(key, new net.minecraft.client.renderer.texture.TextureProvider2d() {
                @Override
                public TextureContents prepareState(ResourceManager resources, Identifier location) {
                    return prepare(resources, count);
                }

                @Override
                public net.minecraft.client.renderer.texture.TextureResources createTexture(TextureContents contents, Identifier location) {
                    long start = System.nanoTime();
                    var texture = super.createTexture(contents, location);
                    uploaded(count, start);
                    return texture;
                }
            });
            *///?} else {
            manager.register(key, new net.minecraft.client.renderer.texture.SimpleTexture(key) {
                // These managers pass the worker result straight to apply, with no discard hook
                // for an abandoned reload. Only keep the most recent unclaimed native image.
                private final ModeWheelPending<TextureContents> pending = new ModeWheelPending<>(TextureContents::close);
                private boolean uploading;

                @Override
                public TextureContents loadContents(ResourceManager resources) {
                    return pending.prepare(() -> prepare(resources, count));
                }

                @Override
                public synchronized void apply(TextureContents contents) {
                    if (!pending.claim(contents)) return;
                    long start = System.nanoTime();
                    uploading = true;
                    try {
                        super.apply(contents);
                    } finally {
                        uploading = false;
                    }
                    uploaded(count, start);
                }

                @Override
                public synchronized void close() {
                    // Vanilla doLoad calls close() to replace only the previous GPU texture.
                    if (!uploading) pending.discard();
                    super.close();
                }
            });
            //?}
        }
    }
    //?} else {
    /*private static ResourceLocation id(int count, String suffix) {
        return ResourceLocation.tryParse("avaritia:textures/gui/mode_wheel_" + count + suffix + ".png");
    }

    private record TextureContents(NativeImage image, TextureMetadataSection metadata) {}

    // Classic texture reload calls load() synchronously for every registered texture. Leave the
    // previous GPU image intact until both vanilla and the corresponding worker have finished.
    private static final class Atlas extends AbstractTexture {
        @Override public void load(ResourceManager manager) {}

        void upload(TextureContents contents) {
            var image = contents.image();
            var filter = contents.metadata();
            TextureUtil.prepareImage(getId(), 0, image.getWidth(), image.getHeight());
            image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), filter.isBlur(), filter.isClamp(), false, false);
        }
    }

    private int generation;

    public void invalidate() { generation++; }

    public CompletableFuture<Void> reload(TextureManager manager, ResourceManager resources, Executor worker,
                                          Executor game, CompletableFuture<Void> vanilla) {
        int current = ++generation;
        CompletableFuture<?>[] jobs = new CompletableFuture<?>[COUNTS.length];
        for (int i = 0; i < COUNTS.length; i++) {
            int count = COUNTS[i];
            var pixels = CompletableFuture.supplyAsync(() -> prepare(resources, count), worker);
            jobs[i] = pixels.thenAcceptBothAsync(vanilla, (contents, ignored) -> {
                if (current != generation) return;
                long start = System.nanoTime();
                Atlas atlas = new Atlas();
                try {
                    atlas.upload(contents);
                    manager.register(id(count, ""), atlas);
                    uploaded(count, start);
                } catch (RuntimeException failure) {
                    atlas.releaseId();
                    LOGGER.warn("Could not upload {}-way mode wheel", count, failure);
                }
            }, game).whenComplete((ignored, error) -> pixels.thenAccept(contents -> contents.image().close()));
        }
        return CompletableFuture.allOf(jobs);
    }
    *///?}

    private static void uploaded(int count, long start) {
        LOGGER.debug("Mode wheel {} uploaded in {} us", count, (System.nanoTime() - start) / 1000);
    }

    private static TextureContents prepare(ResourceManager resources, int count) {
        long start = System.nanoTime();
        try {
            var key = id(count, "");
            var resource = resources.getResourceOrThrow(key);
            //? if >=1.21.11 {
            var filter = resource.metadata().getSection(TextureMetadataSection.TYPE).orElse(null);
            //?} else {
            /*var filter = resource.metadata().getSection(TextureMetadataSection.SERIALIZER)
                    .orElseGet(() -> new TextureMetadataSection(false, false));
            *///?}
            var disk = read(resource.open());
            // Old packs supply the entire 2:1 sheet at the original path, sometimes at a different scale.
            if (disk.getWidth() == disk.getHeight() * 2) return new TextureContents(disk, filter);
            try (disk; var arc = read(resources.open(id(count, "_arc")))) {
                return new TextureContents(assemble(count, disk, arc, true), filter);
            }
        } catch (IOException | RuntimeException failure) {
            LOGGER.warn("Could not prepare {}-way mode wheel, using bundled static layers", count, failure);
            try (var disk = bundled(count, ""); var arc = bundled(count, "_arc")) {
                //? if >=1.21.11 {
                var filter = new TextureMetadataSection(true, true, net.minecraft.client.renderer.texture.MipmapStrategy.AUTO, 0);
                //?} else {
                /*var filter = new TextureMetadataSection(true, true);
                *///?}
                return new TextureContents(assemble(count, disk, arc, false), filter);
            } catch (IOException | RuntimeException missing) {
                LOGGER.error("No usable static layers for {}-way mode wheel", count, missing);
                //? if >=1.21.11 {
                return TextureContents.createMissing();
                //?} else {
                /*return new TextureContents(new NativeImage(1, 1, true), new TextureMetadataSection(true, true));
                *///?}
            }
        } finally {
            LOGGER.debug("Mode wheel {} prepared in {} us", count, (System.nanoTime() - start) / 1000);
        }
    }

    private static NativeImage bundled(int count, String suffix) throws IOException {
        return read(ModeWheelTextures.class.getResourceAsStream("/assets/avaritia/" + id(count, suffix).getPath()));
    }

    private static NativeImage read(InputStream stream) throws IOException {
        if (stream == null) throw new IOException("Missing mode wheel layer");
        try (stream) { return NativeImage.read(stream); }
    }

    static NativeImage assemble(int count, NativeImage disk, NativeImage arc, boolean animate) throws IOException {
        if (disk.getWidth() != 2 * HALF || disk.getHeight() != 2 * HALF || arc.getWidth() != HALF / 2 || arc.getHeight() != HALF)
            throw new IOException("Invalid mode wheel layer size");
        NativeImage atlas = new NativeImage(WIDTH, HEIGHT, true);
        try {
            disk.copyRect(atlas, 0, 0, 0, 0, 2 * HALF, 2 * HALF, false, false);
            arc.copyRect(atlas, 0, 0, ARC % 8 * HALF, ARC / 8 * 2 * HALF + HALF / 2, HALF / 2, HALF, false, false);
            if (animate) {
                //? if >=1.21.11 {
                new ModeWheelFrames(count).draw(atlas::setPixel);
                //?} else {
                /*new ModeWheelFrames(count).draw((x, y, argb) -> atlas.setPixelRGBA(x, y,
                        (argb & 0xff00ff00) | ((argb & 0xff) << 16) | ((argb >> 16) & 0xff)));
                *///?}
            }
            return atlas;
        } catch (Throwable failure) {
            atlas.close();
            throw failure;
        }
    }
}
