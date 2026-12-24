package committee.nova.mods.avaritia.init;

import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.IOException;
import java.util.List;
import java.util.Set;

public final class AvaritiaMixinPlugin implements IMixinConfigPlugin {
    private static final String AE2 = "committee.nova.mods.avaritia.init.mixins.compat.ae2.";
    private static final Ae2StorageLayout STORAGE = storageLayout();

    private static Ae2StorageLayout storageLayout() {
        if (FMLLoader.getLoadingModList().getModFileById("ae2") == null) return Ae2StorageLayout.UNSUPPORTED;
        try {
            var classes = MixinService.getService().getBytecodeProvider();
            var layout = Ae2StorageLayout.detect(classes.getClassNode(Ae2StorageLayout.NETWORK));
            if (layout != Ae2StorageLayout.UNSUPPORTED) return layout;
            throw new IOException("unrecognized NetworkStorage listing guard");
        } catch (IOException | ClassNotFoundException failure) {
            System.getLogger("avaritia").log(System.Logger.Level.WARNING,
                    "Disabling Avaritia AE2 storage integration: " + failure.getMessage());
            return Ae2StorageLayout.UNSUPPORTED;
        }
    }

    public static boolean supportsStorage() {
        return STORAGE != Ae2StorageLayout.UNSUPPORTED;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!mixinClassName.startsWith(AE2)) return true;
        if (mixinClassName.equals(AE2 + "NetworkIterationMixin")) return STORAGE == Ae2StorageLayout.PASS;
        return supportsStorage();
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo info) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo info) {}
}
