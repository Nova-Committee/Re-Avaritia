package committee.nova.mods.avaritia.init.config;

import committee.nova.mods.avaritia.common.entity.BlackHoleLifecycle;


import net.minecraft.resources.ResourceLocation;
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

    public static final ModConfigSpec.BooleanValue isInfinityLight;

    public static final ModConfigSpec.BooleanValue isMergeMatterCluster;
    public static final ModConfigSpec.IntValue swordRangeDamage;
    public static final ModConfigSpec.IntValue swordAttackRange;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> swordAttackEntityBlacklist;
    public static final ModConfigSpec.BooleanValue isSwordAttackAnimal;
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
    public static ModConfigSpec.IntValue MAX_CHANNELS_PRE_PLAYER;
    public static ModConfigSpec.IntValue MAX_PUBLIC_CHANNELS;

    public static final ModConfigSpec.BooleanValue useAdvanceTooltips;
    public static final ModConfigSpec.DoubleValue immortalItemEntityRange;
    public static final ModConfigSpec.DoubleValue immortalItemEntitySpeed;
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

    //SERVER
    static {
        final var common = new ModConfigSpec.Builder();
        common.comment("Avaritia Common Config");
        common.push("blocks");
        isInfinityLight = buildBoolean(common, "Is Infinity Light", false, "The blocks near the infinity blocks are the brightest");
        common.pop();
        common.push("tools");
        isMergeMatterCluster = buildBoolean(common, "Is Merge Matter Cluster", true, "Whether to merge matter cluster");
        swordRangeDamage = buildInt(common, "Sword Range Damage", 10000, 100, 100000, "Range damage value of the right key of Infinity sword");
        swordAttackRange = buildInt(common, "Sword Attack Range", 32, 8, 64, "Infinity sword right click attack range");
        swordAttackEntityBlacklist = common
                .comment("Entity type IDs excluded from both sword right-click AoE modes; does not affect direct attacks or the Infinity Totem")
                .translation("config.avaritia.sword_attack_entity_blacklist")
                .defineListAllowEmpty("sword_attack_entity_blacklist", List.<String>of(), () -> "minecraft:zombie",
                        value -> value instanceof String id && id.indexOf(':') > 0
                                && !id.endsWith(":") && ResourceLocation.tryParse(id) != null);
        isSwordAttackAnimal = buildBoolean(common, "Is Sword Damage Animal", false, "Does the right key range attack of endless sword attack neutral creatures");
        isSwordAttackItemEntity = buildBoolean(common, "config.avaritia.is_sword_attack_item_entity", false, "config.avaritia.is_sword_attack_item_entity.tooltip");
        isSwordAttackProjectile= buildBoolean(common, "config.avaritia.is_sword_attack_projectile", false, "config.avaritia.is_sword_attack_projectile.tooltip");
        isSwordAttackLightning = buildBoolean(common, "Is Sword Cause Lightning", false, "Does the right key spawn lightning with range of attack");
        isSwordAttackEndless = buildBoolean(common, "Is Sword Cause Endless damage", true, "Does the right key cause infinity damage");
        subArrowDamage = buildInt(common, "Sub Arrow Damage", 10000, 100, 100000, "Infinity bow scattering light arrow damage");
        axeChainCount = buildInt(common, "Axe Chain Count", 64, 16, 128, "Chain number of endless axe cutting trees");
        pickAxeBreakRange = buildInt(common, "PickAxe Break Range", 8, 2, 32, "The range of Infinity PickAxe can break");
        shovelBreakRange = buildInt(common, "Shovel Break Range", 8, 2, 32, "The range of Infinity Shovel can break");
        singularityTimeRequired = buildInt(common, "Singularity Time Required", 240, 1, Integer.MAX_VALUE, "Singularity default time required");
        growthSoulFarmland = buildDouble(common, "Growth soul farmland rate", 0.8, 0.0, 1.0, "Growth soul farmland rate");
        bladeSlashDamage = buildInt(common, "BladeSlash Damage", 200, 0, Integer.MAX_VALUE, "Damage of BladeSlash for Crystal Sword");
        bladeSlashRadius = buildInt(common, "BladeSlash Radius", 10, 5, 100, "Radius of BladeSlash for Crystal Sword");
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
        common.push("emc");
        enableProjectESingularityCountBoost = buildBoolean(common, "config.avaritia.enable_projecte_singularity_count_boost", true, "config.avaritia.enable_projecte_singularity_count_boost.tooltip");
        neutronPileEmc = buildInt(common, "Neutron Pile Emc", 512, 0, Integer.MAX_VALUE, "Emc of Neutron Pile");
        blazeCubeEmc = buildInt(common, "Blaze Cube Emc", 30568, 0, Integer.MAX_VALUE, "Emc of Blaze Cube");
        vanillaTotemEmc = buildInt(common, "Vanilla Totem Emc", 1000, 0, Integer.MAX_VALUE, "Emc of Totem Of Undying");
        common.pop();
        common.push("channel");
        CHANNEL_FAST_UPDATE_RATE = buildInt(common,  "FastUpdate Rate", 1, 1, 40, "");
        CHANNEL_FULL_UPDATE_RATE = buildInt(common, "FullUpdate Rate", 40, 20, 1200, "");
        MAX_CHANNELS_PRE_PLAYER = buildInt(common, "config.avaritia.max_channels_pre_player", 16, 4, 64,
                "config.avaritia.max_channels_pre_player.tooltip");
        MAX_PUBLIC_CHANNELS = buildInt(common, "config.avaritia.max_public_channels", 128, 32, 1024,
                "config.avaritia.max_public_channels.tooltip");
        common.pop();
        common.push("misc");
        useAdvanceTooltips = buildBoolean(common, "Use Advance Tooltips", false, "For develop");
        immortalItemEntityRange = buildDouble(common, "Endless ItemEntity Range", 1000, 1, 10000, "The range of Endless ItemEntity");
        immortalItemEntitySpeed = buildDouble(common, "Endless ItemEntity Speed", 3, 1, 10,"The speed of Endless ItemEntity");
        infinityElytraFlyingSpeed = buildDouble(common, "Infinity Elytra Flying Speed", 1.5, 1, 10, "Infinity Elytra Flying Speed");
        infinityElytraFlyingRangeDamage = buildDouble(common, "Infinity Elytra Flying Range Damage", 100, 0, 10000, "Infinity Elytra Flying Range Damage");
        InfinityArmorNightVision = buildBoolean(common, "Infinity Open or Off Night Vision", true, "Infinity Armor Night Vision");
        infinityChestplateClearsOmens = buildBoolean(common, "config.avaritia.infinity_chestplate_clears_omens", false,
                "Whether the Infinity Chestplate also clears vanilla Omen effects");
        bootSpeedBase = buildDouble(common, "config.avaritia.boot_speed_base", 0.1, 0.01, 1.0, "config.avaritia.boot_speed_base.tooltip");
        bootSpeedFlyingMultiplier = buildDouble(common, "config.avaritia.boot_speed_flying_multiplier", 1.1, 0.1, 5.0, "config.avaritia.boot_speed_flying_multiplier.tooltip");
        bootSpeedSwimmingMultiplier = buildDouble(common, "config.avaritia.boot_speed_swimming_multiplier", 1.2, 0.1, 5.0, "config.avaritia.boot_speed_swimming_multiplier.tooltip");
        bootSpeedSneakingMultiplier = buildDouble(common, "config.avaritia.boot_speed_sneaking_multiplier", 0.1, 0.01, 1.0, "config.avaritia.boot_speed_sneaking_multiplier");
        bootSpeedBackwardMultiplier = buildDouble(common, "config.avaritia.boot_speed_backward_multiplier", 0.25, 0.01, 1.0, "config.avaritia.boot_speed_backward_multiplier.tooltip");
        bootSpeedStrafingMultiplier = buildDouble(common, "config.avaritia.boot_speed_strafing_multiplier", 0.45, 0.01, 1.0, "config.avaritia.boot_speed_strafing_multiplier");
        bootSpeedSprintingMultiplier = buildDouble(common, "config.avaritia.boot_speed_sprinting_multiplier", 0.2, 0.01, 1.0, "config.avaritia.boot_speed_sprinting_multiplier");
        neutronWolfArmorEnabled = buildBoolean(common, "config.avaritia.wolf_enabled", true, "Whether the Neutron Wolf Armor grants its guard, bond and totem mechanics");
        neutronWolfBondRadius = buildDouble(common, "config.avaritia.wolf_bond_radius", 5.0, 0.0, 64.0, "Radius around its owner in which the wolf is unharmed and can absorb a lethal hit");
        neutronWolfMaxRange = buildDouble(common, "config.avaritia.wolf_max_range", 25.0, 1.0, 128.0, "Distance at which damage reduction stops decaying");
        neutronWolfMinReduction = buildDouble(common, "config.avaritia.wolf_min_reduction", 0.5, 0.0, 1.0, "Damage reduction kept at and beyond wolf_max_range");
        neutronWolfHaxReduction = buildDouble(common, "config.avaritia.wolf_hax_reduction", 0.3, 0.0, 1.0, "Damage reduction cap against armor-bypassing or invulnerability-bypassing damage");
        neutronWolfTotemDurabilityCost = buildInt(common, "config.avaritia.wolf_totem_durability_cost", 500, 0, 100000, "Durability the wolf armor must pay to refuse a lethal hit");
        neutronWolfBondCooldownSeconds = buildInt(common, "config.avaritia.wolf_bond_cooldown_seconds", 3, 0, 3600, "Cooldown of the bond that absorbs a lethal hit aimed at the owner");
        neutronWolfHealthBonus = buildDouble(common, "config.avaritia.wolf_health_bonus", 100.0, 0.0, 1024.0, "Extra max health granted to a wolf wearing the armor");
        common.pop();
        COMMON = common.build();
    }

    public static void register(ModContainer modContainer) {
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, ModConfig.COMMON);
    }


    private static ModConfigSpec.BooleanValue buildBoolean(ModConfigSpec.Builder builder, String name, boolean defaultValue, String comment) {
        return builder.comment(comment).translation(name).define(name, defaultValue);
    }

    private static ModConfigSpec.IntValue buildInt(ModConfigSpec.Builder builder, String name, int defaultValue, int min, int max, String comment) {
        return builder.comment(comment).translation(name).defineInRange(name, defaultValue, min, max);
    }

    private static ModConfigSpec.DoubleValue buildDouble(ModConfigSpec.Builder builder, String name, double defaultValue, double min, double max, String comment) {
        return builder.comment(comment).translation(name).defineInRange(name, defaultValue, min, max);
    }

    private static ModConfigSpec.LongValue buildLong(ModConfigSpec.Builder builder, String name, long defaultValue, long min, long max, String comment) {
        return builder.comment(comment).translation(name).defineInRange(name, defaultValue, min, max);
    }

    public static void save() {
        COMMON.save();
    }
}
