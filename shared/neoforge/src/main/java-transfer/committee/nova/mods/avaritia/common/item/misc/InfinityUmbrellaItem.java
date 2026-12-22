package committee.nova.mods.avaritia.common.item.misc;

import committee.nova.mods.avaritia.init.registry.ModItems;

import committee.nova.mods.avaritia.api.iface.item.ISwitchable;
import committee.nova.mods.avaritia.api.iface.transform.IToolTransform;
import committee.nova.mods.avaritia.common.entity.RainProEntity;
import committee.nova.mods.avaritia.common.entity.StormProEntity;
import committee.nova.mods.avaritia.common.entity.SunProEntity;
import committee.nova.mods.avaritia.common.item.resources.ResourceItem;
import committee.nova.mods.avaritia.init.registry.ModEntityTypes;
import committee.nova.mods.avaritia.init.registry.ModRarities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=26.3 {
import net.minecraft.world.item.component.SwingAnimation;
//?}
import net.minecraft.world.level.Level;
//? if >=26.1.2 {
import net.minecraft.world.level.saveddata.WeatherData;
//?}
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * @Project: Avaritia
 * @Author: cnlimiter, cu6
 * @CreateTime: 2025/08/23
 * @Description: Now, We Did it,Four Modes
 */
public class InfinityUmbrellaItem extends ResourceItem implements ISwitchable, IToolTransform {

    public static final List<String> MODES = Arrays.asList("infinity_umbrella_normal", "infinity_umbrella_sun", "infinity_umbrella_rain", "infinity_umbrella_storm");

    private static final int MODE_NORMAL = 0;
    private static final int MODE_SUN = 1;
    private static final int MODE_RAIN = 2;
    private static final int MODE_STORM = 3;

    private static final int MIN_DURATION = 10 * 60 * 20;
    private static final int MAX_DURATION = 20 * 60 * 20;

    public InfinityUmbrellaItem() {
        super(ModRarities.COSMIC.getValue(), true, ModItems.properties().stacksTo(1));
    }

    private int getRandomDuration(Level level) {
        return MIN_DURATION + level.getRandom().nextInt(MAX_DURATION - MIN_DURATION + 1);
    }

    private static void setWeather(ServerLevel level, int duration, boolean raining, boolean thundering) {
        //? if 1.21.11 {
        /*// 1.21.11 sets weather in one call; 26.1 had a WeatherData object with per-field setters.
        level.setWeatherParameters(raining ? 0 : duration, raining ? duration : 0, raining, thundering);
        *///?} else {
        WeatherData weatherData = level.getWeatherData();
        weatherData.setClearWeatherTime(raining ? 0 : duration);
        weatherData.setRainTime(raining ? duration : 0);
        weatherData.setThunderTime(thundering ? duration : 0);
        weatherData.setRaining(raining);
        weatherData.setThundering(thundering);
        //?}
    }

    private void onUse(Level level, Player player, ItemStack stack, @NotNull InteractionHand hand) {

        if (level instanceof ServerLevel server) {
            float pitch = player.getXRot();

            int currentMode = ISwitchable.getCurrentMode(stack, MODES);
            int duration = getRandomDuration(level);
            switch (currentMode) {
                case MODE_NORMAL:
                    //0
                    break;
                case MODE_SUN:
                    SunProEntity sunProEntity = ModEntityTypes.SUN_PRO.get().create(level, EntitySpawnReason.EVENT);
                    if (pitch <= -85.0F) {
                        //? if 1.21.11 {
                        /*if (level.isRaining() || level.isThundering()) {
                        *///?} else {
                        if (level.isRaining() || server.getWeatherData().isThundering()) {
                        //?}
                            setWeather(server, duration, false, false);
                        }
                    } else if (sunProEntity != null) {
                        sunProEntity.setOwner(player);
                        sunProEntity.setPos(player.getX(), player.getEyeY() + 0.1, player.getZ());
                        sunProEntity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
                        level.addFreshEntity(sunProEntity);
                        level.playSound(player, player.getOnPos(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
                    }

                    break;
                case MODE_RAIN:
                    RainProEntity rainProEntity = ModEntityTypes.RAIN_PRO.get().create(level, EntitySpawnReason.EVENT);
                    if (pitch <= -85.0F) {
                        setWeather(server, duration, true, false);
                    } else if (rainProEntity != null) {
                        rainProEntity.setOwner(player);
                        rainProEntity.setPos(player.getX(), player.getEyeY() + 0.1, player.getZ());
                        rainProEntity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
                        level.addFreshEntity(rainProEntity);

                    }

                    break;
                case MODE_STORM:
                    StormProEntity stormProEntity = ModEntityTypes.STORM_PRO.get().create(level, EntitySpawnReason.EVENT);
                    if (pitch <= -85.0F) {
                        setWeather(server, duration, true, true);

                    } else if (stormProEntity != null) {
                        stormProEntity.setOwner(player);
                        stormProEntity.setPos(player.getX(), player.getEyeY() + 0.1, player.getZ());
                        stormProEntity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
                        level.addFreshEntity(stormProEntity);

                    }

                    break;
            }
            //? if >=26.3 {
            player.swing(hand, SwingAnimation.DEFAULT, true);
            //?} else {
            /*player.swing(hand, true);
            *///?}
        }
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level world, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isCrouching()) {
            cycleMode(world, player, hand, MODES);
            return InteractionResult.SUCCESS;
        }
        onUse(world, player, stack, hand);
        return super.use(world, player, hand);
    }

    @Override
    public void inventoryTick(@NotNull ItemStack pStack, @NotNull ServerLevel pLevel, @NotNull Entity pEntity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(pStack, pLevel, pEntity, slot);
        if (pEntity instanceof Player player
                && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)
                && !player.hasEffect(MobEffects.SLOW_FALLING)) {
            // Let the umbrella's effect expire without changing an existing effect from another source.
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0, false, false));
        }
    }
}
