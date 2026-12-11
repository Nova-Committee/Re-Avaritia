package committee.nova.mods.avaritia.init.config;

import committee.nova.mods.avaritia.common.entity.BlackHoleLifecycle;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.ModLoadingContext;

import java.util.List;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/5/17 15:04
 * Version: 1.0
 */
public class ModConfig {

    public static final ForgeConfigSpec COMMON;

    public static final ForgeConfigSpec.BooleanValue isMergeMatterCluster;
    public static final ForgeConfigSpec.IntValue swordRangeDamage;
    public static final ForgeConfigSpec.IntValue swordAttackRange;
    public static final ForgeConfigSpec.BooleanValue isSwordAttackItemEntity;
    public static final ForgeConfigSpec.BooleanValue isSwordAttackProjectile;
    public static final ForgeConfigSpec.BooleanValue isSwordAttackLightning;
    public static final ForgeConfigSpec.BooleanValue isSwordAttackEndless;
    public static final ForgeConfigSpec.IntValue subArrowDamage;
    public static final ForgeConfigSpec.IntValue axeChainCount;
    public static final ForgeConfigSpec.IntValue pickAxeBreakRange;
    public static final ForgeConfigSpec.IntValue shovelBreakRange;
    public static final ForgeConfigSpec.IntValue singularityTimeRequired;
    public static final ForgeConfigSpec.DoubleValue growthSoulFarmland;
    public static final ForgeConfigSpec.IntValue bladeSlashDamage;
    public static final ForgeConfigSpec.IntValue bladeSlashRadius;
    public static final ForgeConfigSpec.IntValue endestPearlAbsorptionLimit;
    public static final ForgeConfigSpec.IntValue endestPearlEntityRadius;
    public static final ForgeConfigSpec.IntValue endestPearlBlockRadius;
    public static final ForgeConfigSpec.IntValue endestPearlSuctionSpeed;
    public static final ForgeConfigSpec.BooleanValue enableProjectESingularityCountBoost;
    public static final ForgeConfigSpec.IntValue neutronPileEmc;
    public static final ForgeConfigSpec.IntValue blazeCubeEmc;
    public static final ForgeConfigSpec.IntValue vanillaTotemEmc;
    public static ForgeConfigSpec.IntValue MAX_CHANNELS_PRE_PLAYER;
    public static ForgeConfigSpec.IntValue MAX_PUBLIC_CHANNELS;
    public static ForgeConfigSpec.IntValue CHANNEL_FAST_UPDATE_RATE;
    public static ForgeConfigSpec.IntValue CHANNEL_FULL_UPDATE_RATE;
    public static final ForgeConfigSpec.BooleanValue useAdvanceTooltips;
    public static final ForgeConfigSpec.DoubleValue infinityElytraFlyingSpeed;
    public static final ForgeConfigSpec.DoubleValue infinityElytraFlyingRangeDamage;
    public static final ForgeConfigSpec.BooleanValue InfinityArmorNightVision;
    public static final ForgeConfigSpec.BooleanValue infinityChestplateClearsOmens;
    public static final ForgeConfigSpec.DoubleValue bootSpeedBase;
    public static final ForgeConfigSpec.DoubleValue bootSpeedFlyingMultiplier;
    public static final ForgeConfigSpec.DoubleValue bootSpeedSwimmingMultiplier;
    public static final ForgeConfigSpec.DoubleValue bootSpeedSneakingMultiplier;
    public static final ForgeConfigSpec.DoubleValue bootSpeedBackwardMultiplier;
    public static final ForgeConfigSpec.DoubleValue bootSpeedStrafingMultiplier;
    public static final ForgeConfigSpec.DoubleValue bootSpeedSprintingMultiplier;
    public static final ForgeConfigSpec.BooleanValue isSwordAttackExplode;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> swordAttackEntityBlacklist;

    static {
        final var common = new ForgeConfigSpec.Builder();
        common.comment("Avaritia Common Config");
        common.translation("config.avaritia.category.general").push("general");
        isMergeMatterCluster = buildBoolean(common, "is_merge_matter_cluster", true, "Whether to merge matter cluster");
        useAdvanceTooltips = buildBoolean(common, "use_advance_tooltips", false, "For development purposes");
        common.pop();

        common.translation("config.avaritia.category.tools").push("tools");
        swordRangeDamage = buildInt(common, "sword_range_damage", 10000, 100, 100000, "Range damage value of the right key of Infinity sword");
        swordAttackRange = buildInt(common, "sword_attack_range", 32, 8, 64, "Infinity sword right click attack range");
        swordAttackEntityBlacklist = common
                .comment("Entity type IDs excluded from sword right-click AoE, e.g. minecraft:zombie. Does not affect direct attacks or the Infinity Totem. Lootr loot minecarts registered as the verified entity IDs are excluded.")
                .translation("config.avaritia.sword_attack_entity_blacklist")
                .defineListAllowEmpty("sword_attack_entity_blacklist", List.<String>of(),
                        value -> value instanceof String id && id.contains(":") && ResourceLocation.tryParse(id) != null);
        isSwordAttackItemEntity = buildBoolean(common, "is_sword_attack_item_entity", false, "In kill mode does kill item_entity?");
        isSwordAttackProjectile = buildBoolean(common, "is_sword_attack_projectile", false, "In kill mode does kill projectile?");
        isSwordAttackLightning = buildBoolean(common, "is_sword_attack_lightning", false, "Does the right key spawn lightning with range of attack");
        isSwordAttackEndless = buildBoolean(common, "is_sword_attack_endless", true, "Does the right key cause infinity damage");
        isSwordAttackExplode = buildBoolean(common, "is_sword_attack_explode", true,
                "Whether a direct Infinity Sword hit on a player wearing Infinity Armor triggers an explosion");
        subArrowDamage = buildInt(common, "sub_arrow_damage", 10000, 100, 100000, "Infinity bow scattering light arrow damage");
        bladeSlashDamage = buildInt(common, "blade_slash_damage", 200, 0, Integer.MAX_VALUE, "Damage of BladeSlash for Crystal Sword");
        bladeSlashRadius = buildInt(common, "blade_slash_radius", 10, 5, 100, "Radius of BladeSlash for Crystal Sword");
        axeChainCount = buildInt(common, "axe_chain_count", 64, 16, 128, "Chain number of endless axe cutting trees");
        pickAxeBreakRange = buildInt(common, "pickaxe_break_range", 8, 2, 32, "The range of Infinity Pickaxe can break");
        shovelBreakRange = buildInt(common, "shovel_break_range", 8, 2, 32, "The range of Infinity Shovel can break");
        common.pop();

        common.translation("config.avaritia.category.black_hole").push("black_hole");
        endestPearlAbsorptionLimit = common.comment("Blocks, dropped items and mobs swallowed before the black hole evaporates. One block, item or mob counts as one.")
                .translation("config.avaritia.endest_pearl_absorption_limit").defineInRange("endest_pearl_absorption_limit", BlackHoleLifecycle.DEFAULT_LIMIT, 1, BlackHoleLifecycle.MAX_LIMIT);
        endestPearlEntityRadius = common.comment("Spherical radius for pulling mobs and dropped items, in blocks.")
                .translation("config.avaritia.endest_pearl_entity_radius").defineInRange("endest_pearl_entity_radius", BlackHoleLifecycle.DEFAULT_ENTITY_RADIUS, 1, BlackHoleLifecycle.MAX_ENTITY_RADIUS);
        endestPearlBlockRadius = common.comment("Spherical radius for tearing away eligible blocks. Set to zero to disable block suction.")
                .translation("config.avaritia.endest_pearl_block_radius").defineInRange("endest_pearl_block_radius", BlackHoleLifecycle.DEFAULT_BLOCK_RADIUS, 0, BlackHoleLifecycle.MAX_BLOCK_RADIUS);
        endestPearlSuctionSpeed = common.comment("Black hole pull and debris flight speed, in percent.")
                .translation("config.avaritia.endest_pearl_suction_speed")
                .defineInRange("endest_pearl_suction_speed", BlackHoleLifecycle.DEFAULT_SPEED_PERCENT,
                        BlackHoleLifecycle.MIN_SPEED_PERCENT, BlackHoleLifecycle.MAX_SPEED_PERCENT);
        common.pop();

        common.translation("config.avaritia.category.machines_storage").push("machines_storage");
        singularityTimeRequired = buildInt(common, "singularity_time_required", 240, 1, Integer.MAX_VALUE, "Singularity default time required");
        MAX_CHANNELS_PRE_PLAYER = buildInt(common, "max_channels_pre_player", 16, 4, 64, "Maximum channels per player");
        MAX_PUBLIC_CHANNELS = buildInt(common, "max_public_channels", 128, 32, 1024, "Maximum public channels");
        CHANNEL_FAST_UPDATE_RATE = buildInt(common, "channel_fast_update_rate", 1, 1, 40, "Automatic channel update interval in ticks (minimum effective interval: 4)");
        CHANNEL_FULL_UPDATE_RATE = buildInt(common, "channel_full_update_rate", 40, 20, 1200, "Legacy setting. Periodic full channel updates have been removed");
        common.pop();

        common.translation("config.avaritia.category.equipment").push("equipment");
        infinityElytraFlyingSpeed = buildDouble(common, "infinity_elytra_flying_speed", 1.5, 1, 10, "Speed of Infinity Elytra");
        infinityElytraFlyingRangeDamage = buildDouble(common, "infinity_elytra_flying_damage_range", 100, 0, 10000, "Infinity Elytra Flying Range Damage");
        InfinityArmorNightVision = buildBoolean(common, "infinity_helmet_night_vision", true, "Infinity Armor Night Vision");
        infinityChestplateClearsOmens = buildBoolean(common, "infinity_chestplate_clears_omens", false,
                "Whether the Infinity Chestplate also clears vanilla Omen effects");
        bootSpeedBase = buildDouble(common, "boot_speed_base", 0.1, 0.01, 1.0, "Infinity Boots Base movement speed for Infinity Boots");
        bootSpeedFlyingMultiplier = buildDouble(common, "boot_speed_flying_multiplier", 1.1, 0.1, 5.0, "Infinity Boots Speed multiplier when flying");
        bootSpeedSwimmingMultiplier = buildDouble(common, "boot_speed_swimming_multiplier", 1.2, 0.1, 5.0, "Infinity BootsSpeed multiplier when swimming");
        bootSpeedSneakingMultiplier = buildDouble(common, "boot_speed_sneaking_multiplier", 0.1, 0.01, 1.0, "Infinity Boots Speed multiplier when sneaking");
        bootSpeedBackwardMultiplier = buildDouble(common, "boot_speed_backward_multiplier", 0.25, 0.01, 1.0, "Infinity Boots Speed multiplier when moving backward");
        bootSpeedStrafingMultiplier = buildDouble(common, "boot_speed_strafing_multiplier", 0.45, 0.01, 1.0, "Infinity Boots Speed multiplier when strafing");
        bootSpeedSprintingMultiplier = buildDouble(common, "boot_speed_sprinting_multiplier", 0.2, 0.01, 1.0, "Infinity Boots Additional speed when sprinting");
        common.pop();

        common.translation("config.avaritia.category.world").push("world");
        growthSoulFarmland = buildDouble(common, "growth_soul_farmland", 0.8, 0.0, 1.0, "Growth soul farmland rate");
        common.pop();

        common.translation("config.avaritia.category.emc").push("emc");
        enableProjectESingularityCountBoost = buildBoolean(common, "enable_projecte_singularity_count_boost", true, "When ProjectE is loaded, raise singularity recipe ingredient counts below 10,000 to 10,000. Requires a recipe reload.");
        neutronPileEmc = buildInt(common, "neutron_pile_emc", 512, 0, Integer.MAX_VALUE, "EMC of Neutron Pile");
        blazeCubeEmc = buildInt(common, "blaze_cube_emc", 30568, 0, Integer.MAX_VALUE, "EMC of Blaze Cube");
        vanillaTotemEmc = buildInt(common, "vanilla_totem_emc", 1000, 0, Integer.MAX_VALUE, "EMC of Totem Of Undying");
        common.pop();

        COMMON = common.build();
    }

    @SuppressWarnings("removal")
    public static void register() {
        String file = "avaritia-common.toml";
        TomlConfigMigration.migrate(FMLPaths.CONFIGDIR.get().resolve(file), COMMON.getValues(), ConfigFileMigration.Format.FORGE);
        ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, COMMON, file);
    }


    private static ForgeConfigSpec.BooleanValue buildBoolean(ForgeConfigSpec.Builder builder, String name, boolean defaultValue, String comment) {
        return builder.comment(comment).translation("config.avaritia." + name).define(name, defaultValue);
    }

    private static ForgeConfigSpec.IntValue buildInt(ForgeConfigSpec.Builder builder, String name, int defaultValue, int min, int max, String comment) {
        return builder.comment(comment).translation("config.avaritia." + name).defineInRange(name, defaultValue, min, max);
    }

    private static ForgeConfigSpec.DoubleValue buildDouble(ForgeConfigSpec.Builder builder, String name, double defaultValue, double min, double max, String comment) {
        return builder.comment(comment).translation("config.avaritia." + name).defineInRange(name, defaultValue, min, max);
    }


}
