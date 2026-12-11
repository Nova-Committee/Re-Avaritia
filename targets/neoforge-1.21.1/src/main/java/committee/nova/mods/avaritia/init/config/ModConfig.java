package committee.nova.mods.avaritia.init.config;

import committee.nova.mods.avaritia.common.entity.BlackHoleLifecycle;


import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.ModContainer;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/5/17 15:04
 * Version: 1.0
 */
public class ModConfig {

    public static final ModConfigSpec COMMON;

    public static final ModConfigSpec.BooleanValue isMergeMatterCluster;
    public static final ModConfigSpec.IntValue swordRangeDamage;
    public static final ModConfigSpec.IntValue swordAttackRange;
    public static final ModConfigSpec.BooleanValue isSwordAttackItemEntity;
    public static final ModConfigSpec.BooleanValue isSwordAttackProjectile;
    public static final ModConfigSpec.BooleanValue isSwordAttackLightning;
    public static final ModConfigSpec.BooleanValue isSwordAttackEndless;
    public static final ModConfigSpec.IntValue subArrowDamage;
    public static final ModConfigSpec.IntValue axeChainCount;
    public static final ModConfigSpec.IntValue pickAxeBreakRange;
    public static final ModConfigSpec.IntValue shovelBreakRange;
    public static final ModConfigSpec.IntValue singularityTimeRequired;
    public static final ModConfigSpec.DoubleValue growthSoulFarmland;
    public static final ModConfigSpec.IntValue bladeSlashDamage;
    public static final ModConfigSpec.IntValue bladeSlashRadius;
    public static final ModConfigSpec.IntValue endestPearlAbsorptionLimit;
    public static final ModConfigSpec.IntValue endestPearlEntityRadius;
    public static final ModConfigSpec.IntValue endestPearlBlockRadius;
    public static final ModConfigSpec.IntValue endestPearlSuctionSpeed;
    public static final ModConfigSpec.BooleanValue enableProjectESingularityCountBoost;
    public static final ModConfigSpec.IntValue neutronPileEmc;
    public static final ModConfigSpec.IntValue blazeCubeEmc;
    public static final ModConfigSpec.IntValue vanillaTotemEmc;
    public static ModConfigSpec.IntValue CHANNEL_FAST_UPDATE_RATE;
    public static ModConfigSpec.IntValue CHANNEL_FULL_UPDATE_RATE;
    public static final ModConfigSpec.BooleanValue useAdvanceTooltips;
    public static final ModConfigSpec.DoubleValue immortalItemEntitySpeed;
    public static final ModConfigSpec.DoubleValue immortalItemEntityRange;
    public static final ModConfigSpec.DoubleValue infinityElytraFlyingSpeed;
    public static final ModConfigSpec.DoubleValue infinityElytraFlyingRangeDamage;
    public static final ModConfigSpec.BooleanValue InfinityArmorNightVision;
    public static final ModConfigSpec.BooleanValue infinityChestplateClearsOmens;
    public static final ModConfigSpec.DoubleValue bootSpeedBase;
    public static final ModConfigSpec.DoubleValue bootSpeedFlyingMultiplier;
    public static final ModConfigSpec.DoubleValue bootSpeedSwimmingMultiplier;
    public static final ModConfigSpec.DoubleValue bootSpeedSneakingMultiplier;
    public static final ModConfigSpec.DoubleValue bootSpeedBackwardMultiplier;
    public static final ModConfigSpec.DoubleValue bootSpeedStrafingMultiplier;
    public static final ModConfigSpec.DoubleValue bootSpeedSprintingMultiplier;
    public static final ModConfigSpec.BooleanValue neutronWolfArmorEnabled;
    public static final ModConfigSpec.DoubleValue neutronWolfBondRadius;
    public static final ModConfigSpec.DoubleValue neutronWolfMaxRange;
    public static final ModConfigSpec.DoubleValue neutronWolfMinReduction;
    public static final ModConfigSpec.DoubleValue neutronWolfHaxReduction;
    public static final ModConfigSpec.IntValue neutronWolfTotemDurabilityCost;
    public static final ModConfigSpec.IntValue neutronWolfBondCooldownSeconds;
    public static final ModConfigSpec.DoubleValue neutronWolfHealthBonus;
    public static ModConfigSpec.IntValue MAX_CHANNELS_PRE_PLAYER;
    public static ModConfigSpec.IntValue MAX_PUBLIC_CHANNELS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> swordAttackEntityBlacklist;

    static {
        final var common = new ModConfigSpec.Builder();
        common.comment("Avaritia Common Config");
        common.translation("config.avaritia.category.general").push("general");
        isMergeMatterCluster = buildBoolean(common, "is_merge_matter_cluster", true, "Whether to merge matter cluster");
        useAdvanceTooltips = buildBoolean(common, "use_advance_tooltips", false, "For develop");
        immortalItemEntitySpeed = buildDouble(common, "endless_item_entity_speed", 3, 1, 10,"The speed of Endless ItemEntity");
        immortalItemEntityRange = buildDouble(common, "endless_item_entity_range", 1000, 1, 10000, "The range of Endless ItemEntity");
        common.pop();

        common.translation("config.avaritia.category.tools").push("tools");
        swordRangeDamage = buildInt(common, "sword_range_damage", 10000, 100, 100000, "Range damage value of the right key of Infinity sword");
        swordAttackRange = buildInt(common, "sword_attack_range", 32, 8, 64, "Infinity sword right click attack range");
        swordAttackEntityBlacklist = common
                .comment("Entity type IDs excluded from both sword right-click AoE modes; does not affect direct attacks or the Infinity Totem")
                .translation("config.avaritia.sword_attack_entity_blacklist")
                .defineListAllowEmpty("sword_attack_entity_blacklist", List.<String>of(), () -> "minecraft:zombie",
                        value -> value instanceof String id && id.indexOf(':') > 0
                                && !id.endsWith(":") && ResourceLocation.tryParse(id) != null);
        isSwordAttackItemEntity = buildBoolean(common, "is_sword_attack_item_entity", false, "In kill mode does kill item_entity?");
        isSwordAttackProjectile= buildBoolean(common, "is_sword_attack_projectile", false, "In kill mode does kill projectile?");
        isSwordAttackLightning = buildBoolean(common, "is_sword_attack_lightning", false, "Does the right key spawn lightning with range of attack");
        isSwordAttackEndless = buildBoolean(common, "is_sword_attack_endless", true, "Does the right key cause infinity damage");
        subArrowDamage = buildInt(common, "sub_arrow_damage", 10000, 100, 100000, "Infinity bow scattering light arrow damage");
        bladeSlashDamage = buildInt(common, "blade_slash_damage", 200, 0, Integer.MAX_VALUE, "Damage of BladeSlash for Crystal Sword");
        bladeSlashRadius = buildInt(common, "blade_slash_radius", 10, 5, 100, "Radius of BladeSlash for Crystal Sword");
        axeChainCount = buildInt(common, "axe_chain_count", 64, 16, 128, "Chain number of endless axe cutting trees");
        pickAxeBreakRange = buildInt(common, "pickaxe_break_range", 8, 2, 32, "The range of Infinity PickAxe can break");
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
        MAX_CHANNELS_PRE_PLAYER = buildInt(common, "max_channels_pre_player", 16, 4, 64,
                "Maximum channels per player");
        MAX_PUBLIC_CHANNELS = buildInt(common, "max_public_channels", 128, 32, 1024,
                "Maximum public channels");
        CHANNEL_FAST_UPDATE_RATE = buildInt(common,  "channel_fast_update_rate", 1, 1, 40, "Automatic channel update interval in ticks (minimum effective interval: 4)");
        CHANNEL_FULL_UPDATE_RATE = buildInt(common, "channel_full_update_rate", 40, 20, 1200, "Legacy setting. Periodic full channel updates have been removed");
        common.pop();

        common.translation("config.avaritia.category.equipment").push("equipment");
        infinityElytraFlyingSpeed = buildDouble(common, "infinity_elytra_flying_speed", 1.5, 1, 10, "Infinity Elytra Flying Speed");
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

        common.translation("config.avaritia.category.companions").push("companions");
        neutronWolfArmorEnabled = buildBoolean(common, "wolf_enabled", true, "Whether the Neutron Wolf Armor grants its guard, bond and totem mechanics");
        neutronWolfBondRadius = buildDouble(common, "wolf_bond_radius", 5.0, 0.0, 64.0, "Radius around its owner in which the wolf is unharmed and can absorb a lethal hit");
        neutronWolfMaxRange = buildDouble(common, "wolf_max_range", 25.0, 1.0, 128.0, "Distance at which damage reduction stops decaying");
        neutronWolfMinReduction = buildDouble(common, "wolf_min_reduction", 0.5, 0.0, 1.0, "Damage reduction kept at and beyond wolf_max_range");
        neutronWolfHaxReduction = buildDouble(common, "wolf_hax_reduction", 0.3, 0.0, 1.0, "Damage reduction cap against armor-bypassing or invulnerability-bypassing damage");
        neutronWolfTotemDurabilityCost = buildInt(common, "wolf_totem_durability_cost", 500, 0, 100000, "Durability the wolf armor must pay to refuse a lethal hit");
        neutronWolfBondCooldownSeconds = buildInt(common, "wolf_bond_cooldown_seconds", 3, 0, 3600, "Cooldown of the bond that absorbs a lethal hit aimed at the owner");
        neutronWolfHealthBonus = buildDouble(common, "wolf_health_bonus", 100.0, 0.0, 1024.0, "Extra max health granted to a wolf wearing the armor");
        common.pop();

        common.translation("config.avaritia.category.world").push("world");
        growthSoulFarmland = buildDouble(common, "growth_soul_farmland", 0.8, 0.0, 1.0, "Growth soul farmland rate");
        common.pop();

        common.translation("config.avaritia.category.emc").push("emc");
        enableProjectESingularityCountBoost = buildBoolean(common, "enable_projecte_singularity_count_boost", true, "When ProjectE is loaded, raise singularity recipe ingredient counts below 10,000 to 10,000. Requires a recipe reload.");
        neutronPileEmc = buildInt(common, "neutron_pile_emc", 512, 0, Integer.MAX_VALUE, "Emc of Neutron Pile");
        blazeCubeEmc = buildInt(common, "blaze_cube_emc", 30568, 0, Integer.MAX_VALUE, "Emc of Blaze Cube");
        vanillaTotemEmc = buildInt(common, "vanilla_totem_emc", 1000, 0, Integer.MAX_VALUE, "Emc of Totem Of Undying");
        common.pop();

        COMMON = common.build();
    }

    public static void register(ModContainer modContainer) {
        String file = "avaritia-common.toml";
        TomlConfigMigration.migrate(FMLPaths.CONFIGDIR.get().resolve(file), COMMON.getValues(), ConfigFileMigration.Format.NEOFORGE_1_21_1);
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, ModConfig.COMMON, file);
    }


    private static ModConfigSpec.BooleanValue buildBoolean(ModConfigSpec.Builder builder, String name, boolean defaultValue, String comment) {
        return builder.comment(comment).translation("config.avaritia." + name).define(name, defaultValue);
    }

    private static ModConfigSpec.IntValue buildInt(ModConfigSpec.Builder builder, String name, int defaultValue, int min, int max, String comment) {
        return builder.comment(comment).translation("config.avaritia." + name).defineInRange(name, defaultValue, min, max);
    }

    private static ModConfigSpec.DoubleValue buildDouble(ModConfigSpec.Builder builder, String name, double defaultValue, double min, double max, String comment) {
        return builder.comment(comment).translation("config.avaritia." + name).defineInRange(name, defaultValue, min, max);
    }


    public static void save() {
        COMMON.save();
    }
}
