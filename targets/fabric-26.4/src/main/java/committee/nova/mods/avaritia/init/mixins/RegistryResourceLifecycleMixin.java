package committee.nova.mods.avaritia.init.mixins;

import com.google.gson.JsonElement;
import committee.nova.mods.avaritia.init.handler.PackResourceHandler;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceManagerRegistryLoadTask;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ResourceManagerRegistryLoadTask.class)
abstract class RegistryResourceLifecycleMixin {
    @ModifyVariable(method = "lambda$load$2", at = @At("STORE"), ordinal = 0)
    private RegistrationInfo avaritia$stabilizeBuiltinDamage(RegistrationInfo original, FileToIdConverter files,
                                                              RegistryOps<JsonElement> ops, Identifier file, Resource resource) {
        return PackResourceHandler.builtinDamageRegistration(original, file, resource.sourcePackId());
    }
}
