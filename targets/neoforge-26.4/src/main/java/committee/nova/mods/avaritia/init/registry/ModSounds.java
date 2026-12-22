package committee.nova.mods.avaritia.init.registry;

import committee.nova.mods.avaritia.Const;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 注册模组中的所有声音事件。
 */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Const.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> GAPING_VOID = registerSound("gaping_void");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEAL = registerSound("heal");
    public static final DeferredHolder<SoundEvent, SoundEvent> MODE = registerSound("mode");
    public static final ResourceKey<BlockSoundSet> END_PORTAL = ResourceKey.create(
            Registries.BLOCK_SOUND_SET, Const.rl("end_portal"));

    public static DeferredHolder<SoundEvent, SoundEvent> registerSound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Const.MOD_ID, name)));
    }
}
