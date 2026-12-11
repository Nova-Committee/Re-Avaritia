package committee.nova.mods.avaritia.init.handler;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.item.misc.NeutronHorseArmorItem;
import committee.nova.mods.avaritia.common.item.tools.InfinityArmorItem;
import committee.nova.mods.avaritia.common.dimension.InfinityRingDimensions;
import committee.nova.mods.avaritia.init.config.ModConfig;
import committee.nova.mods.avaritia.util.ToolUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForgeMod;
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
        final Set<UUID> hands = new HashSet<>();

        void clear() {
            helmets.clear();
            leggings.clear();
            boots.clear();
            hands.clear();
        }
    }

    public static void clearClientState() {
        CLIENT.clear();
    }

    private static AbilityState state(Player player) {
        return player.level().isClientSide ? CLIENT : SERVER;
    }

    @SubscribeEvent
    public static void serverStopping(ServerStoppingEvent event) {
        SERVER.clear();
    }


    private static final ResourceLocation FLIGHT_MODIFIER = Const.rl("infinity_chest_flight");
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
        handleChestStateChange(player, hasChest);
        handleLeggingsStateChange(player, key, hasLeggings);
        handleBootsStateChange(player, key, hasBoots);

    }

    private static void handleChestStateChange(Player player, boolean hasChest) {
        boolean personalFlight = InfinityRingDimensions.isPersonal(player.level());
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        updateFlightModifier(flight, hasChest, personalFlight);
        if (hasChest && !player.level().isClientSide) {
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
    }

    static void updateFlightModifier(AttributeInstance flight, boolean hasChest, boolean personalFlight) {
        if (flight == null) {
            return;
        }
        boolean hasModifier = flight.hasModifier(FLIGHT_MODIFIER);
        if (hasChest || personalFlight) {
            // Replacing an unchanged modifier dirties this syncable attribute every tick.
            if (!hasModifier) {
                flight.addTransientModifier(new AttributeModifier(FLIGHT_MODIFIER, 1.0D, AttributeModifier.Operation.ADD_VALUE));
            }
        } else if (hasModifier) {
            flight.removeModifier(FLIGHT_MODIFIER);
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


        //跳跃增强
    @SubscribeEvent
    public static void jumpBoost(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player && state(player).boots.contains(player.getUUID()) && player.isSprinting())
            player.setDeltaMovement(player.getDeltaMovement().add(0F, 0.305F, 0F));
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        stripAbilities(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        stripAbilities(event.getEntity());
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

    //无尽套免疫视觉效果
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void onRenderOverlay(RenderBlockScreenEffectEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && ToolUtils.isInfinite(player) && event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE) {
            event.setCanceled(true);
        }else if (player != null && ToolUtils.isInfinite(player) && event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.BLOCK) {
            event.setCanceled(true);
        }else if (player != null && ToolUtils.isInfinite(player) && event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER) {
            event.setCanceled(true);
        }
    }
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        Camera camera = event.getCamera();
        Entity entity = camera.getEntity();

        if (!(entity instanceof Player player)) return;
        if (!ToolUtils.isWearingInfinityHelmet(player)) return;

        FogType fogType = camera.getFluidInCamera();

        if (fogType == FogType.LAVA || fogType == FogType.POWDER_SNOW) {

            float farPlane = event.getRenderer().getRenderDistance();

            event.setNearPlaneDistance(-8.0f);
            event.setFarPlaneDistance(Math.min(96.0f, farPlane));
            event.setCanceled(true);
        }
    }



    private static void stripAbilities(Player player) {
        UUID key = player.getUUID();
        state(player).helmets.remove(key);
        state(player).leggings.remove(key);
        state(player).boots.remove(key);
    }

}
