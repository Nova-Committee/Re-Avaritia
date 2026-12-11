package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.api.util.PlayerUtils;
import committee.nova.mods.avaritia.common.dimension.InfinityRingDimensions;
import committee.nova.mods.avaritia.common.item.tools.InfinityArmorItem;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.ToolUtils;
import committee.nova.mods.avaritia.init.compat.trinkets.TrinketsIntegration;
import committee.nova.mods.avaritia.common.item.tools.crystal.CrystalShovelItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static committee.nova.mods.avaritia.util.ToolUtils.isPlayerWearing;
import static net.minecraft.world.entity.EquipmentSlot.*;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/21 15:38
 * Version: 1.0
 */

public class AbilityHandler {

    public static final Set<String> entitiesWithHelmets = new HashSet<>();
    public static final Set<String> entitiesWithLeggings = new HashSet<>();
    public static final Set<String> entitiesWithBoots = new HashSet<>();
    public static final Map<String, FlightInfo> entitiesWithFlight = new ConcurrentHashMap<>();


    
    public static void updateAbilities(LivingEntity entity) {
        if (entity instanceof Player player) {
            String key = player.getGameProfile().name() + ":" + player.level().isClientSide;

            boolean hasHelmet = isPlayerWearing(player, HEAD, item -> item instanceof InfinityArmorItem);
            boolean hasChest = isPlayerWearing(player, CHEST, item -> item instanceof InfinityArmorItem);
            boolean hasLeggings = isPlayerWearing(player, LEGS, item -> item instanceof InfinityArmorItem);
            boolean hasBoots = isPlayerWearing(player, FEET, item -> item instanceof InfinityArmorItem);


            handleHelmetStateChange(player, key, hasHelmet);
            handleChestStateChange(player, key, hasChest);
            handleLeggingsStateChange(player, key, hasLeggings);
            handleBootsStateChange(player, key, hasBoots);
            if (!player.level().isClientSide && !TrinketsIntegration.find(player,
                    stack -> stack.getItem() instanceof CrystalShovelItem).isEmpty()) {
                CrystalShovelItem.applyPassiveEffects(player);
            }
        }
    }
    private static void handleChestStateChange(Player player, String key, boolean hasChest) {

        boolean isFlyingGameMode = !PlayerUtils.isPlayingMode(player);
        boolean personalFlight = InfinityRingDimensions.isPersonal(player.level());
        FlightInfo flightInfo = entitiesWithFlight.computeIfAbsent(key, uuid -> new FlightInfo());
        if (isFlyingGameMode || hasChest || personalFlight) {
            boolean ownedSource = hasChest || personalFlight;
            if (!flightInfo.hadFlightItem) {
                if (ownedSource && !player.getAbilities().mayfly) {
                    updateClientServerFlight(player, true);
                    flightInfo.grantedByUs = true;
                }
                flightInfo.hadFlightItem = true;
            } else if (flightInfo.wasFlyingGameMode && !isFlyingGameMode && ownedSource) {
                updateClientServerFlight(player, true, flightInfo.wasFlying);
                flightInfo.grantedByUs = true;
            } else if (flightInfo.grantedByUs && flightInfo.wasFlyingAllowed && !player.getAbilities().mayfly && ownedSource) {
                updateClientServerFlight(player, true, flightInfo.wasFlying);
            }
            flightInfo.wasFlyingGameMode = isFlyingGameMode;
            flightInfo.wasFlying = player.getAbilities().flying;
            flightInfo.wasFlyingAllowed = player.getAbilities().mayfly;
            if (hasChest && !player.level().isClientSide()) {
                boolean clearOmens = ModConfig.infinityChestplateClearsOmens.get();
                for (MobEffectInstance potion : List.copyOf(player.getActiveEffects())) {
                    var effect = potion.getEffect();
                    boolean isOmen = effect.equals(MobEffects.BAD_OMEN)
                            || effect.equals(MobEffects.RAID_OMEN)
                            || effect.equals(MobEffects.TRIAL_OMEN);
                    if (!effect.value().isBeneficial() && (clearOmens || !isOmen)) {
                        player.removeEffect(effect);
                    }
                }
            }
        } else {
            if (flightInfo.hadFlightItem) {
                if (flightInfo.grantedByUs && player.getAbilities().mayfly) {
                    updateClientServerFlight(player, false);
                }
                flightInfo.hadFlightItem = false;
                flightInfo.grantedByUs = false;
            }
            flightInfo.wasFlyingGameMode = false;
            flightInfo.wasFlying = player.getAbilities().flying;
            flightInfo.wasFlyingAllowed = player.getAbilities().mayfly;
        }
    }

    private static void handleHelmetStateChange(Player player, String key, boolean hasHelmet) {
        if (hasHelmet) {
            if (entitiesWithHelmets.contains(key)) {
                player.setAirSupply(300);
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(20f);
                if (ModConfig.InfinityArmorNightVision.get()) {
                    if (!player.hasEffect(MobEffects.NIGHT_VISION)
                            || player.getEffect(MobEffects.NIGHT_VISION).getDuration() < 220) {
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false));
                    }

                }
            }else {
                entitiesWithHelmets.add(key);
            }
        } else {
            entitiesWithHelmets.remove(key);
        }
    }

    private static void handleLeggingsStateChange(Player player, String key, boolean hasLeggings) {
        if (hasLeggings) {
            if (entitiesWithLeggings.contains(key)) {
                if (player.isOnFire()) {
                    player.clearFire();
                    player.fireImmune();
                }
            } else {
                entitiesWithLeggings.add(key);
            }
        } else {
            entitiesWithLeggings.remove(key);
        }
    }

    private static void handleBootsStateChange(Player player, String key, boolean hasBoots) {
        if (hasBoots) {
            if (entitiesWithBoots.contains(key)) {
                setStepHeight(player, 1.0625D);//Step 17 pixels, Allows for stepping directly from a path to the top of a block next to the path.
                boolean flying = player.getAbilities().flying;
                boolean swimming = player.isInWater();
                boolean sneaking = player.isShiftKeyDown();
                if (player.onGround() || flying || swimming) {

                    float speed = (float) (ModConfig.bootSpeedBase.get() * (flying ? ModConfig.bootSpeedFlyingMultiplier.get() : 1.0f)
                            * (swimming ? ModConfig.bootSpeedSwimmingMultiplier.get() : 1.0f)
                            * (sneaking ? ModConfig.bootSpeedSneakingMultiplier.get() : 1.0f));

                    if (player.zza > 0f) {
                        player.moveRelative(speed, new Vec3(0, 0, 1));
                    } else if (player.zza < 0f) {
                        player.moveRelative((float) (-speed * ModConfig.bootSpeedBackwardMultiplier.get()), new Vec3(0, 0, 1));
                    }

                    if (player.xxa != 0f) {
                        player.moveRelative((float) (speed * ModConfig.bootSpeedStrafingMultiplier.get() * Math.signum(player.xxa)), new Vec3(1, 0, 0));
                    }
                }

                if (player.isSprinting()) {
                    float f = player.getYRot() * ((float) Math.PI / 180F);
                    player.setDeltaMovement(player.getDeltaMovement().add(-Mth.sin(f) * ModConfig.bootSpeedSprintingMultiplier.get(), 0.0D, Mth.cos(f) * ModConfig.bootSpeedSprintingMultiplier.get()));
                }

            } else {
                entitiesWithBoots.add(key);
            }
        } else {
            setStepHeight(player, 0.6D);
            entitiesWithBoots.remove(key);
        }
    }

    /** 26.3 起台阶高度由 {@link Attributes#STEP_HEIGHT} 属性驱动，{@code setMaxUpStep} 已移除。 */
    private static void setStepHeight(Player player, double value) {
        AttributeInstance stepHeight = player.getAttribute(Attributes.STEP_HEIGHT);
        if (stepHeight != null) stepHeight.setBaseValue(value);
    }

    //跳跃增强
    
    public static void jumpBoost(LivingEntity entity) {
        if (entity instanceof Player player && entitiesWithLeggings.contains(player.getGameProfile().name() + ":" + player.level().isClientSide) && player.isSprinting())
            player.setDeltaMovement(player.getDeltaMovement().add(0F, 0.305F, 0F));
    }



    public static void stripAbilities(Player player) {
        String key = player.getGameProfile().name() + ":" + player.level().isClientSide;
        entitiesWithHelmets.remove(key);
        entitiesWithFlight.remove(key);
        entitiesWithLeggings.remove(key);
        entitiesWithBoots.remove(key);
    }

    private static void clearFly(Player player) {
        entitiesWithFlight.remove(player.getGameProfile().name() + ":" + player.level().isClientSide);
    }

    public static void reapplyFly(Player player) {
        //For when the dimension changes/we need to reapply the flight info values to the client
        FlightInfo flightInfo = entitiesWithFlight.get(player.getGameProfile().name() + ":" + player.level().isClientSide);
        if (flightInfo != null) {
            if (flightInfo.wasFlyingAllowed || flightInfo.wasFlying) {
                updateClientServerFlight(player, flightInfo.wasFlyingAllowed, flightInfo.wasFlying);
            }
        }
    }

    private static void updateClientServerFlight(Player player, boolean allowFlying) {
        updateClientServerFlight(player, allowFlying, allowFlying && player.getAbilities().flying);
    }

    private static void updateClientServerFlight(Player player, boolean allowFlying, boolean isFlying) {
        player.getAbilities().mayfly = allowFlying;
        player.getAbilities().flying = isFlying;
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.onUpdateAbilities();
        }
    }

    public static class FlightInfo {
        public boolean hadFlightItem;
        public boolean grantedByUs;
        public boolean wasFlyingGameMode;
        public boolean wasFlyingAllowed;
        public boolean wasFlying;
    }

}
