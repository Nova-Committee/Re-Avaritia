package committee.nova.mods.avaritia.api.iface.item;

import committee.nova.mods.avaritia.api.utils.ItemUtils;
import committee.nova.mods.avaritia.init.registry.ModTooltips;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
//? if >=26.3 {
import net.minecraft.world.item.component.SwingAnimation;
//?}
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @Project: Avaritia
 * @Author: cnlimiter
 * @CreateTime: 2024/11/4 00:16
 * @Description: 切换状态接口 - 支持多模式切换
 */
public interface ISwitchable {

    /**
     * 检查指定功能是否处于激活状态
     */
    static boolean isMode(ItemStack stack, String funcName) {
        CompoundTag modeTag = ItemUtils.getOrCreateChildTag(stack, "mode");
        return modeTag.contains(funcName) && modeTag.getBoolean(funcName).orElse(false);
    }

    /**
     * 检查指定功能是否处于激活状态（实例方法）
     */
    default boolean isActive(ItemStack stack, String funcName) {
        return isMode(stack, funcName);
    }

    /**
     * 获取当前激活的模式
     */
    /**
     * 获取当前激活的模式，如果没有激活模式则默认激活第一个
     */
    static int getCurrentMode(ItemStack stack, List<String> modeList) {
        CompoundTag modeTag = ItemUtils.getOrCreateChildTag(stack, "mode");
        for (int i = 0; i < modeList.size(); i++) {
            String mode = modeList.get(i);
            if (modeTag.contains(mode) && modeTag.getBoolean(mode).orElse(false)) {
                return i;
            }
        }
        // 如果没有找到激活的模式且模式列表不为空，默认激活第一个模式
        if (!modeList.isEmpty()) {
            stack.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY,
                    customData -> customData.update(tag -> {
                        CompoundTag newModeTag = tag.getCompound("mode").orElseGet(CompoundTag::new);
                        newModeTag.putBoolean(modeList.get(0), true);
                        tag.put("mode", newModeTag);
                    }));
            return 0;
        }
        return -1; // 无激活模式
    }

    /**
     * 获取当前激活的模式（实例方法）
     */
    default int getCurrentModeIndex(ItemStack stack, List<String> modeList) {
        return getCurrentMode(stack, modeList);
    }

    /**
     * 设置指定模式为激活状态
     */
    default void setMode(ItemStack stack, List<String> modeList, int modeIndex) {
        stack.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY,
                (customData) ->
                        customData.update(
                                tag -> {
                                    CompoundTag modeTag  = new CompoundTag();
                                    modeTag = tag.getCompound("mode").orElse(modeTag);

                                    // 先关闭所有模式
                                    for (String mode : modeList) {
                                        modeTag.putBoolean(mode, false);
                                    }

                                    // 激活指定模式
                                    if (modeIndex >= 0 && modeIndex < modeList.size()) {
                                        modeTag.putBoolean(modeList.get(modeIndex), true);
                                    }

                                    tag.put("mode", modeTag);
                                }
                        ));

    }

    /**
     * 循环切换模式
     */
    default void cycleMode(@NotNull Level world, Player player, @NotNull InteractionHand hand, List<String> modeList) {
        if (modeList.isEmpty()) return;

        ItemStack stack = player.getItemInHand(hand);
        int currentIndex = getCurrentModeIndex(stack, modeList);
        int nextIndex = (currentIndex + 1) % modeList.size();

        setMode(stack, modeList, nextIndex);

        if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            String nextMode = modeList.get(nextIndex);
            Component modeTooltip = Component.translatable("tooltip.avaritia.tool." + nextMode);
            serverPlayer.sendSystemMessage(
                    ModTooltips.ACTIVE.args(modeTooltip).build(),
                    true
            );
        }
        //? if >=26.3 {
        player.swing(hand, SwingAnimation.DEFAULT, false);
        //?} else {
        /*player.swing(hand);
        *///?}
    }

    /**
     * 切换到指定功能模式
     */
    default void switchToMode(@NotNull Level world, Player player, @NotNull InteractionHand hand, List<String> modeList, String modeName) {
        if (!modeList.contains(modeName)) return;

        ItemStack stack = player.getItemInHand(hand);
        setMode(stack, modeList, modeList.indexOf(modeName));

        if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            Component modeTooltip = Component.translatable("tooltip.avaritia.tool." + modeName);
            serverPlayer.sendSystemMessage(
                    ModTooltips.ACTIVE.args(modeTooltip).build(),
                    true
            );
        }
        //? if >=26.3 {
        player.swing(hand, SwingAnimation.DEFAULT, false);
        //?} else {
        /*player.swing(hand);
        *///?}
    }

    /**
     * 保持原有的单功能切换方法（向后兼容）
     */
    default void switchMode(@NotNull Level world, Player player, @NotNull InteractionHand hand, String funcName) {
        ItemStack stack = player.getItemInHand(hand);

        stack.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY,
                (customData) ->
                        customData.update(
                                tag -> {
                                    CompoundTag modeTag  = new CompoundTag();
                                    modeTag = tag.getCompound("mode").orElse(modeTag);

                                    Component funcTooltip = Component.translatable("tooltip.avaritia.tool." + funcName);
                                    boolean active = !modeTag.getBoolean(funcName).orElse(false);

                                    modeTag.putBoolean(funcName, active);

                                    if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                                        serverPlayer.sendSystemMessage(
                                                active
                                                        ? ModTooltips.ACTIVE.args(funcTooltip).build()
                                                        : ModTooltips.INACTIVE.args(funcTooltip).build(),
                                                true
                                        );
                                    }

                                    tag.put("mode", modeTag);
                                }
                        )
        );
        //? if >=26.3 {
        player.swing(hand, SwingAnimation.DEFAULT, false);
        //?} else {
        /*player.swing(hand);
        *///?}
    }
}
