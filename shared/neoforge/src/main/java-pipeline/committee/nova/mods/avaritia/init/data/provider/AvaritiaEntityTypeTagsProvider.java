package committee.nova.mods.avaritia.init.data.provider;

import net.minecraft.world.entity.EntityTypeIds;
//? if 26.3 {
/*import committee.nova.mods.avaritia.Const;
*///?}
import committee.nova.mods.avaritia.init.registry.ModEntityTypes;
import committee.nova.mods.avaritia.init.registry.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.MobCategory;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public class AvaritiaEntityTypeTagsProvider extends EntityTypeTagsProvider {
    public AvaritiaEntityTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        //? if 26.4 {
        super(output, registries);
        //?} else {
        /*super(output, registries, Const.MOD_ID);
        *///?}
    }

    @Override
    protected void addTags(HolderLookup.@NotNull Provider provider) {
        // 26.3 起 TagAppender 只接受 ResourceKey，实体类型改用 EntityTypeIds 常量
        tag(ModTags.INFINITY_BUCKET_AQUATIC).add(EntityTypeIds.SQUID, EntityTypeIds.GLOW_SQUID, EntityTypeIds.DOLPHIN);
        tag(ModTags.INFINITY_BUCKET_BOSSES).add(EntityTypeIds.ENDER_DRAGON, EntityTypeIds.WITHER, EntityTypeIds.WARDEN, EntityTypeIds.ELDER_GUARDIAN);
        tag(ModTags.INFINITY_BUCKET_CAPTURING_NOT_SUPPORTED);
        tag(EntityTypeTags.IMPACT_PROJECTILES).add(ModEntityTypes.ENDER_PEARL.key());
        BuiltInRegistries.ENTITY_TYPE.forEach(entityType -> {
            if (entityType.getCategory() == MobCategory.CREATURE) {
                tag(ModTags.NEUTRAL_CREATURES).add(entityType.builtInRegistryHolder().key());
            }
        });
    }
}
