package committee.nova.mods.avaritia.init;

//? if forge {
import net.minecraftforge.fml.loading.FMLLoader;
//?} else {
/*import net.neoforged.fml.loading.FMLLoader;
*///?}
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.IOException;
import java.util.List;
import java.util.Set;

public final class AvaritiaMixinPlugin implements IMixinConfigPlugin {
    private static boolean loaded(String id) {
        //? if <=1.21.1 {
        return FMLLoader.getLoadingModList().getModFileById(id) != null;
        //?} else {
        /*var loader = FMLLoader.getCurrentOrNull();
        if (loader == null) return false;
        try {
            return loader.getLoadingModList().getModFileById(id) != null;
        } catch (IllegalStateException unavailable) {
            return false;
        }
        *///?}
    }

    private static void warn(String integration, Exception failure) {
        System.getLogger("avaritia").log(System.Logger.Level.WARNING,
                "Disabling Avaritia " + integration + " integration: " + failure);
    }

    //? if <=1.21.1 || 26.1.2 {
    private static final Ae2StorageLayout STORAGE = storageLayout();

    private static Ae2StorageLayout storageLayout() {
        if (!loaded("ae2")) return Ae2StorageLayout.UNSUPPORTED;
        try {
            var layout = Ae2StorageLayout.inspect(MixinService.getService().getBytecodeProvider()::getClassNode);
            if (layout != Ae2StorageLayout.UNSUPPORTED) return layout;
            throw new IOException("unrecognized NetworkStorage listing guard");
        } catch (IOException | ClassNotFoundException failure) {
            warn("AE2 storage", failure);
            return Ae2StorageLayout.UNSUPPORTED;
        }
    }

    public static boolean supportsStorage() {
        return STORAGE != Ae2StorageLayout.UNSUPPORTED;
    }
    //?}

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        //? if <=1.21.1 || 26.1.2 {
        if (mixinClassName.endsWith(".compat.ae2.NetworkIterationMixin")) return STORAGE == Ae2StorageLayout.PASS;
        if (mixinClassName.contains(".compat.ae2.")) return supportsStorage();
        //?}
        //? if >=1.21.11 {
        /*if (mixinClassName.endsWith(".compat.JeiModIdHelperMixin")) {
            var loader = FMLLoader.getCurrentOrNull();
            try {
                return JeiMixinTargets.enabled(loader != null && loader.getDist().isClient(), loaded("jei"), loaded("jade"),
                        name -> MixinService.getService().getBytecodeProvider().getClassNode(name));
            } catch (IOException | ClassNotFoundException failure) {
                warn("JEI/Jade tooltip", failure);
                return false;
            }
        }
        *///?}
        return true;
    }

    @Override
    public List<String> getMixins() {
        //? if 26.1.2 {
        /*if (!supportsStorage()) return List.of();
        return List.of("compat.ae2.DelegatingMEInventoryAccess", "compat.ae2.MEInventoryHandlerAccess",
                "compat.ae2.NetworkStorageMixin");
        *///?} else {
        return null;
        //?}
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo info) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo info) {}
}
