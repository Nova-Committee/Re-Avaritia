package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.utils.PlayerUtils;
import committee.nova.mods.avaritia.common.item.misc.NeutronHorseArmorItem;
import committee.nova.mods.avaritia.common.item.tools.InfinityArmorItem;
import committee.nova.mods.avaritia.common.dimension.InfinityRingDimensions;
import committee.nova.mods.avaritia.init.config.ModConfig;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.util.*;

import static committee.nova.mods.avaritia.util.ToolUtils.isPlayerWearing;
import static net.minecraft.world.entity.EquipmentSlot.*;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/21 15:38
 * Version: 1.0
 */
@EventBusSubscriber(modid = Const.MOD_ID)
public class AbilityHandler {

    private static final AttributeModifier BOOT_STEP = new AttributeModifier(Const.rl("avaritia_boots"), 1.0625F - 0.6F, AttributeModifier.Operation.ADD_VALUE);
    private static final AbilityState SERVER = new AbilityState();
    private static final AbilityState CLIENT = new AbilityState();

    private static final class AbilityState {
        final Set<UUID> helmets = new HashSet<>();
        final Set<UUID> leggings = new HashSet<>();
        final Set<UUID> boots = new HashSet<>();
        final Map<UUID, FlightInfo> flight = new HashMap<>();
        final Set<UUID> hands = new HashSet<>();

        void clear() {
            helmets.clear();
            leggings.clear();
            boots.clear();
            flight.clear();
            hands.clear();
        }
    }

    public static void clearClientState() {
        CLIENT.clear();
    }

    private static AbilityState state(Player player) {
        return player.level().isClientSide() ? CLIENT : SERVER;
    }

    public static FlightInfo flightInfo(Player player) {
        return state(player).flight.get(player.getUUID());
    }

    @SubscribeEvent
    public static void serverStopping(ServerStoppingEvent event) {
        SERVER.clear();
    }


    private static final Set<Integer> ARMORED_HORSES = new HashSet<>();

    @SubscribeEvent
    public static void updateAbilities(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        UUID key = player.getUUID();

        boolean hasHelmet = isPlayerWearing(player, HEAD, item -> item instanceof InfinityArmorItem);
        boolean hasChest = isPlayerWearing(player, CHEST, item -> item instanceof InfinityArmorItem);
        boolean hasLeggings = isPlayerWearing(player, LEGS, item -> item instanceof InfinityArmorItem);
        boolean hasBoots = isPlayerWearing(player, FEET, item -> item instanceof InfinityArmorItem);


        handleHelmetStateChange(player, key, hasHelmet);
        handleChestStateChange(player, key, hasChest);
        handleLeggingsStateChange(player, key, hasLeggings);
        handleBootsStateChange(player, key, hasBoots);

    }

    private static void handleChestStateChange(Player player, UUID key, boolean hasChest) {
        boolean isFlyingGameMode = !PlayerUtils.isPlayingMode(player);
        boolean personalFlight = InfinityRingDimensions.isPersonal(player.level());
        FlightInfo flightInfo = state(player).flight.computeIfAbsent(key, uuid -> new FlightInfo());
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
                List<MobEffectInstance> removed = null;
                for (MobEffectInstance potion : player.getActiveEffects()) {
                    var effect = potion.getEffect();
                    boolean isOmen = effect.equals(MobEffects.BAD_OMEN)
                            || effect.equals(MobEffects.RAID_OMEN)
                            || effect.equals(MobEffects.TRIAL_OMEN);
                    if (!effect.value().isBeneficial() && (clearOmens || !isOmen)) {
                        if (removed == null) removed = new ArrayList<>();
                        removed.add(potion);
                    }
                }
                if (removed != null) {
                    for (MobEffectInstance potion : removed) player.removeEffect(potion.getEffect());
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

    private static void handleHelmetStateChange(Player player, UUID key, boolean hasHelmet) {
        if (hasHelmet) {
            if (state(player).helmets.contains(key)) {
                player.setAirSupply(300);
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(20f);
                if (!player.level().isClientSide() && ModConfig.InfinityArmorNightVision.get()) {
                    MobEffectInstance effect = player.getEffect(MobEffects.NIGHT_VISION);
                    if (effect == null || (effect.getDuration() >= 0 && effect.getDuration() <= 220)) {
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, false, false));
                    }
                }
            } else {
                state(player).helmets.add(key);
            }
        } else {
            state(player).helmets.remove(key);
        }
    }

    private static void handleLeggingsStateChange(Player player, UUID key, boolean hasLeggings) {
        if (hasLeggings) {
            if (state(player).leggings.contains(key)) {
                if (player.isOnFire()) {
                    player.clearFire();
                    player.fireImmune();
                }
            } else {
                state(player).leggings.add(key);
            }
        } else {
            state(player).leggings.remove(key);
        }
    }

    private static void handleBootsStateChange(Player player, UUID key, boolean hasBoots) {
        AttributeInstance step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null) {
            AttributeModifier current = step.getModifier(BOOT_STEP.id());
            if (hasBoots && (current == null || current.amount() != BOOT_STEP.amount()
                    || current.operation() != BOOT_STEP.operation())) {
                step.addOrUpdateTransientModifier(BOOT_STEP);
            } else if (!hasBoots && current != null) {
                step.removeModifier(BOOT_STEP.id());
            }
        }
        if (hasBoots) {
            if (state(player).boots.contains(key)) {
                boolean flying = player.getAbilities().flying;
                boolean swimming = player.isInWater();
                boolean sneaking = player.isCrouching();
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
                state(player).boots.add(key);
            }
        } else {
            state(player).boots.remove(key);
        }
    }

    private static void handleHandItemChange(Player player, UUID key, ItemStack itemStack) {
        if (player.getMainHandItem().is(itemStack.getItem()) || player.getOffhandItem().is(itemStack.getItem())) {
            if (state(player).hands.contains(key)) {

            }

        }
    }


        //璺宠穬澧炲己
    @SubscribeEvent
    public static void jumpBoost(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player && state(player).boots.contains(player.getUUID()) && player.isSprinting())
            player.setDeltaMovement(player.getDeltaMovement().add(0F, 0.305F, 0F));
    }

    @SubscribeEvent
    public static void onPlayerDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        reapplyFly(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        stripAbilities(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        stripAbilities(event.getEntity());
        clearFly(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        stripAbilities(event.getEntity());
    }

    @SubscribeEvent
    public static void onEntityDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player entity) {
            stripAbilities(entity);
        }
    }

    private static void stripAbilities(Player player) {
        UUID key = player.getUUID();
        state(player).helmets.remove(key);
        state(player).flight.remove(key);
        state(player).leggings.remove(key);
        state(player).boots.remove(key);
    }

    private static void clearFly(Player player) {
        state(player).flight.remove(player.getUUID());
    }

    private static void reapplyFly(Player player) {
        //For when the dimension changes/we need to reapply the flight info values to the client
        FlightInfo flightInfo = state(player).flight.get(player.getUUID());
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
        player.onUpdateAbilities(); 
    }

    public static class FlightInfo {
        public boolean hadFlightItem;
        public boolean grantedByUs;
        public boolean wasFlyingGameMode;
        public boolean wasFlyingAllowed;
        public boolean wasFlying;
    }

}
