package committee.nova.mods.avaritia.common.dimension;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.net.S2CUpdateDimensionsPack;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Runtime registration and deletion of per-player Infinity Ring levels. */
public final class DynamicDimensions {
    private DynamicDimensions() {
    }

    public static LevelStem voidStem(MinecraftServer server, boolean generateStructures) {
        return stem(server, List.of(), generateStructures);
    }

    public static LevelStem flatStem(MinecraftServer server, boolean generateStructures) {
        return stem(server, List.of(
                new FlatLayerInfo(1, Blocks.BEDROCK),
                new FlatLayerInfo(2, Blocks.DIRT),
                new FlatLayerInfo(1, Blocks.GRASS_BLOCK)), generateStructures);
    }

    public static LevelStem stemFor(MinecraftServer server, InfinityRingSettings.Terrain terrain,
                                    boolean generateStructures) {
        return terrain == InfinityRingSettings.Terrain.FLAT ? flatStem(server, generateStructures) : voidStem(server, generateStructures);
    }

    private static LevelStem stem(MinecraftServer server, List<FlatLayerInfo> layers, boolean generateStructures) {
        Holder<net.minecraft.world.level.dimension.DimensionType> type = server.registryAccess()
                .lookupOrThrow(Registries.DIMENSION_TYPE)
                .getOrThrow(InfinityRingKeys.DIMENSION_TYPE);
        Holder<net.minecraft.world.level.biome.Biome> biome = server.registryAccess()
                .lookupOrThrow(Registries.BIOME)
                .getOrThrow(Biomes.PLAINS);
        Optional<HolderSet<StructureSet>> structures = generateStructures
                ? Optional.empty() : Optional.of(HolderSet.direct(List.of()));
        FlatLevelGeneratorSettings settings = new FlatLevelGeneratorSettings(structures, biome, List.of())
                .withBiomeAndLayers(layers, structures, biome);
        return new LevelStem(type, new FlatLevelSource(settings));
    }

    @SuppressWarnings("deprecation")
    public static ServerLevel getOrCreate(MinecraftServer server, ResourceKey<Level> key, boolean mobSpawning,
                                          Supplier<LevelStem> stem) {
        Map<ResourceKey<Level>, ServerLevel> levels = server.forgeGetWorldMap();
        ServerLevel existing = levels.get(key);
        if (existing != null) {
            rebind(existing);
            return existing;
        }
        return create(server, levels, key, mobSpawning, stem);
    }

    @SuppressWarnings("deprecation")
    private static ServerLevel create(MinecraftServer server, Map<ResourceKey<Level>, ServerLevel> levels,
                                      ResourceKey<Level> key, boolean mobSpawning, Supplier<LevelStem> stemFactory) {
        ResourceKey<LevelStem> stemKey = ResourceKey.create(Registries.LEVEL_STEM, key.identifier());
        LevelStem stem = stemFactory.get();
        Registry<LevelStem> registry = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM);
        if (registry instanceof MappedRegistry<LevelStem> mapped && !registry.containsKey(stemKey)) {
            mapped.unfreeze(false);
            mapped.register(stemKey, stem, RegistrationInfo.BUILT_IN);
        } else {
            LevelStem registered = registry.getValue(stemKey);
            if (registered != null) {
                stem = registered;
            }
        }
        WorldData worldData = server.getWorldData();
        //? if >=26.1.2 {
        long biomeZoomSeed = BiomeManager.obfuscateSeed(server.getWorldGenSettings().options().seed());
        //?} else {
        /*long biomeZoomSeed = BiomeManager.obfuscateSeed(worldData.worldGenOptions().seed());
        *///?}
        PersonalLevelData personal = new PersonalLevelData(worldData, worldData.overworldData());
        personal.setMobSpawning(mobSpawning);
        ServerLevel level = new ServerLevel(
                server,
                server.executor,
                server.storageSource,
                personal,
                key,
                stem,
                worldData.isDebugWorld(),
                biomeZoomSeed,
                List.of(),
                //? if >=26.1.2 {
                true);
                //?} else {
                /*true,
                  null);
                *///?}
        levels.put(key, level);
        server.markWorldsDirty();
        NeoForge.EVENT_BUS.post(new LevelEvent.Load(level));
        S2CUpdateDimensionsPack.addToAll(server, key);
        Const.LOGGER.info("Created Infinity Ring dimension {}", key.identifier());
        return level;
    }

    public static void rebind(ServerLevel level) {
        if (level.getLevelData() instanceof PersonalLevelData) {
            level.tickTime = true;
            return;
        }
        WorldData worldData = level.getServer().getWorldData();
        PersonalLevelData data = new PersonalLevelData(worldData, worldData.overworldData());
        if (level.getLevelData() instanceof ServerLevelData current) {
            data.setGameTime(current.getGameTime());
        }
        level.levelData = data;
        level.serverLevelData = data;
        level.tickTime = true;
    }

    @SuppressWarnings("deprecation")
    public static boolean remove(MinecraftServer server, ResourceKey<Level> key) {
        Map<ResourceKey<Level>, ServerLevel> levels = server.forgeGetWorldMap();
        ServerLevel level = levels.get(key);
        if (level != null) {
            if (!level.players().isEmpty()) {
                Const.LOGGER.warn("Refusing to delete occupied personal dimension {}", key.identifier());
                return false;
            }
            NeoForge.EVENT_BUS.post(new LevelEvent.Unload(level));
            level.save(null, true, false);
            try {
                level.getChunkSource().close();
            } catch (IOException e) {
                Const.LOGGER.error("Failed to close personal dimension {}", key.identifier(), e);
                return false;
            }
            levels.remove(key);
        }
        unregisterStem(server, key);
        S2CUpdateDimensionsPack.removeFromAll(server, key);
        server.markWorldsDirty();
        Path path = server.storageSource.getDimensionPath(key);
        try {
            if (Files.exists(path)) {
                Files.walk(path)
                        .sorted(Comparator.reverseOrder())
                        .forEach(file -> {
                            try {
                                Files.delete(file);
                            } catch (IOException e) {
                                throw new java.io.UncheckedIOException(e);
                            }
                        });
            }
        } catch (IOException | java.io.UncheckedIOException e) {
            Const.LOGGER.error("Failed to delete personal dimension files {}", path, e);
            return false;
        }
        Const.LOGGER.info("Deleted Infinity Ring dimension {}", key.identifier());
        return true;
    }

    private static void unregisterStem(MinecraftServer server, ResourceKey<Level> key) {
        ResourceKey<LevelStem> stemKey = ResourceKey.create(Registries.LEVEL_STEM, key.identifier());
        Registry<LevelStem> registry = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM);
        if (!(registry instanceof MappedRegistry<LevelStem> mapped) || !mapped.containsKey(stemKey)) {
            return;
        }
        LevelStem stem = mapped.getValue(stemKey);
        if (stem == null) {
            return;
        }
        mapped.unfreeze(false);
        int id = mapped.getId(stem);
        int last = mapped.byId.size() - 1;
        if (id >= 0 && last >= 0) {
            if (id != last) {
                Holder.Reference<LevelStem> lastHolder = mapped.byId.get(last);
                mapped.byId.set(id, lastHolder);
                if (lastHolder != null) {
                    mapped.toId.put(lastHolder.value(), id);
                }
            }
            mapped.byId.remove(last);
        }
        mapped.toId.removeInt(stem);
        mapped.byLocation.remove(stemKey.identifier());
        mapped.byKey.remove(stemKey);
        mapped.byValue.remove(stem);
        mapped.registrationInfos.remove(stemKey);
    }
}
