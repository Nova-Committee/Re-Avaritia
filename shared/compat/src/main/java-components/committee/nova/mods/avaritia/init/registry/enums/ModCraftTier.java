package committee.nova.mods.avaritia.init.registry.enums;

import committee.nova.mods.avaritia.init.registry.ModSounds;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2024/10/6 22:53
 * @Description:
 */
public enum ModCraftTier {

    SCULK("sculk_crafting_table", BlockSoundSets.SCULK_CATALYST, 25, 500, 3, 5, 30, 17, 8, 84, 8, 142, 124, 35),
    NETHER("nether_crafting_table", BlockSoundSets.NETHERRACK, 50, 1000, 5, 7, 14, 18, 8, 124, 8, 182, 142, 53),
    END("end_crafting_table", ModSounds.END_PORTAL, 75, 1500, 7, 9, 8, 18, 20, 160, 20, 218, 172, 71),
    EXTREME("extreme_crafting_table", BlockSoundSets.GLASS, 100, 2000, 9, 11, 8, 18, 39, 196, 39, 254, 206, 89);

    public final String name;
    public final ResourceKey<BlockSoundSet> sound;
    public final int hardness, resistance, lightLevel;
    public final int size, mainX, mainY, playerInvX, playerInvY, hotBarX, hotBarY, outX, outY;

    ModCraftTier(String name, ResourceKey<BlockSoundSet> sound, int hardness, int resistance, int size, int lightLevel, int mainX, int mainY, int playerInvX, int playerInvY, int hotBarX, int hotBarY, int outX, int outY) {
        this.name = name;
        this.sound = sound;
        this.hardness = hardness;
        this.resistance = resistance;
        this.lightLevel = lightLevel;
        this.size = size;
        this.mainX = mainX;
        this.mainY = mainY;
        this.playerInvX = playerInvX;
        this.playerInvY = playerInvY;
        this.hotBarX = hotBarX;
        this.hotBarY = hotBarY;
        this.outX = outX;
        this.outY = outY;
    }
}
