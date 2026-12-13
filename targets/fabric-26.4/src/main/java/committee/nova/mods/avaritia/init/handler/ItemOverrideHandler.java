package committee.nova.mods.avaritia.init.handler;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.item.misc.InfinityUmbrellaItem;
import committee.nova.mods.avaritia.common.item.resources.MatterClusterItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.common.item.tools.infinity.InfinityShieldItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import javax.annotation.Nullable;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/3/31 19:50
 * Version: 1.0
 */
public final class ItemOverrideHandler {

    public static void init() {
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("mode_flag"), ModeFlag.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("umbrella_mode"), UmbrellaMode.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("matter_cluster_full"), MatterClusterFull.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("using_stack"), UsingStack.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("bow_pull"), BowPull.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("infinity_crossbow_pull"), InfinityCrossbowPull.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("infinity_crossbow_charged"), InfinityCrossbowCharged.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, Const.rl("shield_mode"), ShieldMode.MAP_CODEC);

        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, Const.rl("mode_flag"), ModeFlag.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, Const.rl("matter_cluster_full"), MatterClusterFull.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, Const.rl("using_stack"), UsingStack.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, Const.rl("infinity_crossbow_charged"), InfinityCrossbowCharged.MAP_CODEC);
    }

    public record ModeFlag(String key) implements RangeSelectItemModelProperty, ConditionalItemModelProperty {
        public static final MapCodec<ModeFlag> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.fieldOf("key").forGetter(ModeFlag::key)
        ).apply(instance, ModeFlag::new));

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            return this.enabled(stack) ? 1.0F : 0.0F;
        }

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext displayContext) {
            return this.enabled(stack);
        }

        @Override
        public MapCodec<ModeFlag> type() {
            return MAP_CODEC;
        }

        private boolean enabled(ItemStack stack) {
            return modeTag(stack).getBoolean(this.key).orElse(false);
        }
    }

    public record UmbrellaMode() implements RangeSelectItemModelProperty {
        public static final MapCodec<UmbrellaMode> MAP_CODEC = MapCodec.unit(new UmbrellaMode());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            CompoundTag mode = modeTag(stack);
            for (int i = 0; i < InfinityUmbrellaItem.MODES.size(); i++) {
                if (mode.getBoolean(InfinityUmbrellaItem.MODES.get(i)).orElse(false)) {
                    return i;
                }
            }
            return 0.0F;
        }

        @Override
        public MapCodec<UmbrellaMode> type() {
            return MAP_CODEC;
        }
    }

    public record MatterClusterFull() implements RangeSelectItemModelProperty, ConditionalItemModelProperty {
        public static final MapCodec<MatterClusterFull> MAP_CODEC = MapCodec.unit(new MatterClusterFull());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            return this.full(stack) ? 1.0F : 0.0F;
        }

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext displayContext) {
            return this.full(stack);
        }

        @Override
        public MapCodec<MatterClusterFull> type() {
            return MAP_CODEC;
        }

        private boolean full(ItemStack stack) {
            return MatterClusterItem.getClusterSize(stack) == MatterClusterItem.CAPACITY;
        }
    }

    public record UsingStack() implements RangeSelectItemModelProperty, ConditionalItemModelProperty {
        public static final MapCodec<UsingStack> MAP_CODEC = MapCodec.unit(new UsingStack());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            LivingEntity entity = owner == null ? null : owner.asLivingEntity();
            return this.using(stack, entity) ? 1.0F : 0.0F;
        }

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext displayContext) {
            return this.using(stack, entity);
        }

        @Override
        public MapCodec<UsingStack> type() {
            return MAP_CODEC;
        }

        private boolean using(ItemStack stack, @Nullable LivingEntity entity) {
            return entity != null && entity.isUsingItem() && entity.getUseItem() == stack;
        }
    }

    public record BowPull() implements RangeSelectItemModelProperty {
        public static final MapCodec<BowPull> MAP_CODEC = MapCodec.unit(new BowPull());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            LivingEntity entity = owner == null ? null : owner.asLivingEntity();
            if (entity == null || !entity.isUsingItem() || entity.getUseItem() != stack) {
                return 0.0F;
            }
            return (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
        }

        @Override
        public MapCodec<BowPull> type() {
            return MAP_CODEC;
        }
    }

    public record InfinityCrossbowPull() implements RangeSelectItemModelProperty {
        public static final MapCodec<InfinityCrossbowPull> MAP_CODEC = MapCodec.unit(new InfinityCrossbowPull());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            LivingEntity entity = owner == null ? null : owner.asLivingEntity();
            if (entity == null || CrossbowItem.isCharged(stack) || !entity.isUsingItem() || entity.getUseItem() != stack) {
                return 0.0F;
            }
            int chargeDuration = CrossbowItem.getChargeDuration(stack, entity);
            return chargeDuration <= 0 ? 0.0F : (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / (float) chargeDuration;
        }

        @Override
        public MapCodec<InfinityCrossbowPull> type() {
            return MAP_CODEC;
        }
    }

    public record InfinityCrossbowCharged() implements RangeSelectItemModelProperty, ConditionalItemModelProperty {
        public static final MapCodec<InfinityCrossbowCharged> MAP_CODEC = MapCodec.unit(new InfinityCrossbowCharged());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            return CrossbowItem.isCharged(stack) ? 1.0F : 0.0F;
        }

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext displayContext) {
            return CrossbowItem.isCharged(stack);
        }

        @Override
        public MapCodec<InfinityCrossbowCharged> type() {
            return MAP_CODEC;
        }
    }

    private static CompoundTag modeTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag().getCompound("mode").orElseGet(CompoundTag::new);
    }

    public record ShieldMode() implements RangeSelectItemModelProperty {
        public static final MapCodec<ShieldMode> MAP_CODEC = MapCodec.unit(new ShieldMode());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            CompoundTag mode = modeTag(stack);
            for (int i = 0; i < InfinityShieldItem.MODES.size(); i++) {
                if (mode.getBoolean(InfinityShieldItem.MODES.get(i)).orElse(false)) {
                    return i;
                }
            }
            return 0.0F;
        }

        @Override
        public MapCodec<ShieldMode> type() {
            return MAP_CODEC;
        }
    }
}
