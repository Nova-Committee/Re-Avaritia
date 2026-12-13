package committee.nova.mods.avaritia.init.mixins;

import com.mojang.brigadier.CommandDispatcher;
import committee.nova.mods.avaritia.init.handler.CmdRegistryHandler;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.4: {@code Commands} 不再持有 dispatcher 字段，构造器改为
 * {@code Commands(Consumer<CommandDispatcher>)}，dispatcher 在构造器内部创建且仅传给
 * consumer。因此改为在 {@code registerVanillaCommands} 尾部注入，此时 dispatcher 由参数直接提供。
 */
@Mixin(Commands.class)
public abstract class GameplayCommandsMixin {
    @Inject(method = "registerVanillaCommands", at = @At("TAIL"))
    private static void avaritia$commands(CommandDispatcher<CommandSourceStack> dispatcher,
                                          Commands.CommandSelection selection,
                                          CommandBuildContext context,
                                          CallbackInfo ci) {
        CmdRegistryHandler.register(dispatcher);
    }
}
