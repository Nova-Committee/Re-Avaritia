package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.api.util.PlayerUtils;
import committee.nova.mods.avaritia.common.dimension.InfinityRingDimensions;
import committee.nova.mods.avaritia.common.item.tools.InfinityArmorItem;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.ToolUtils;
import net.minecraft.client.Camera;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static committee.nova.mods.avaritia.util.ToolUtils.isPlayerWearing;
import static net.minecraft.world.entity.EquipmentSlot.*;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/21 15:38
 * Version: 1.0
 */
@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.FORGE)
public class AbilityHandler {

    private static final AbilityState SERVER = new AbilityState();
    private static final AbilityState CLIENT = new AbilityState();

    private static final class AbilityState {
        final Set<UUID> helmets = new HashSet<>();
        final Set<UUID> leggings = new HashSet<>();
        final Set<UUID> boots = new HashSet<>();
        final Map<UUID, FlightInfo> flight = new HashMap<>();

        void clear() {
            helmets.clear();
            leggings.clear();
            boots.clear();
            flight.clear();
        }
    }

    public static void clearClientState() {
        CLIENT.clear();
    }

    private static AbilityState state(Player player) {
        return player.level().isClientSide ? CLIENT : SERVER;
    }

    public static FlightInfo flightInfo(Player player) {
        return state(player).flight.get(player.getUUID());
    }

    @SubscribeEvent
    public static void serverStopping(ServerStoppingEvent event) {
        SERVER.clear();
    }




    @SubscribeEvent
    public static void updateAbilities(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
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
            if (hasChest && !player.level().isClientSide) {
                boolean clearOmens = ModConfig.infinityChestplateClearsOmens.get();
                List<MobEffectInstance> removed = null;
                for (MobEffectInstance potion : player.getActiveEffects()) {
                    var effect = potion.getEffect();
                    boolean isOmen = effect == MobEffects.BAD_OMEN;
                    if (!effect.isBeneficial() && (clearOmens || !isOmen)) {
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
                if (!player.level().isClientSide && ModConfig.InfinityArmorNightVision.get()) {
                    MobEffectInstance effect = player.getEffect(MobEffects.NIGHT_VISION);
                    if (effect == null || (effect.getDuration() >= 0 && effect.getDuration() <= 220)) {
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, false, false));
                    }
                }
            }else {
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
        if (hasBoots) {
            if (state(player).boots.contains(key)) {
                player.setMaxUpStep(1.0625F);//Step 17 pixels, Allows for stepping directly from a path to the top of a block next to the path.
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
                state(player).boots.add(key);
            }
        } else {
            if (state(player).boots.remove(key)) player.setMaxUpStep(0.6F);
        }
    }

    //跳跃增强
    @SubscribeEvent
    public static void jumpBoost(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player && state(player).leggings.contains(player.getUUID()) && player.isSprinting())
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
