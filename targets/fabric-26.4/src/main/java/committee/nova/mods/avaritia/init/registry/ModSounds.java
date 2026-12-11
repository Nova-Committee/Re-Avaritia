package committee.nova.mods.avaritia.init.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.init.registry.RegistryEntries;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/20 17:34
 * Version: 1.0
 */
public class ModSounds {
    public static final RegistryEntries<SoundEvent> SOUNDS = RegistryEntries.create(BuiltInRegistries.SOUND_EVENT, Const.MOD_ID);

    public static final SoundEvent GAPING_VOID = SoundEvent.createVariableRangeEvent(Identifier.parse("avaritia:gaping_void"));
    public static final ResourceKey<BlockSoundSet> END_PORTAL = ResourceKey.create(
            Registries.BLOCK_SOUND_SET, Identifier.parse("avaritia:end_portal"));
    static { SOUNDS.register("gaping_void", () -> GAPING_VOID); }

}
