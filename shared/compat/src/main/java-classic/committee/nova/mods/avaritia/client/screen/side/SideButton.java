package committee.nova.mods.avaritia.client.screen.side;

import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.core.io.SideConfiguration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
//? if 1.21.1 {
/*import net.minecraft.client.gui.components.WidgetSprites;
*///?}
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 面配置按钮类（为NeutronCollector定制）
 */
class SideButton extends ImageButton {
    private final SideConfigScreen sideConfigScreen;
    private final Direction direction;
    private SideConfiguration.SideMode mode;
    private final List<FormattedCharSequence> tooltip;

    public SideButton(int x, int y, Direction direction, SideConfiguration.SideMode mode, SideConfigScreen sideConfigScreen) {
        //? if 1.21.1 {
        /*super(x, y, 22, 23, new WidgetSprites(Res.SIDE_CONFIG_TEX, Res.SIDE_CONFIG_TEX), button -> {
        *///?} else {
        super(x, y, 22, 23, 0, 118, 23, Res.SIDE_CONFIG_TEX, button -> {
        //?}
            sideConfigScreen.cycleModeForDirection(direction);
            // 更新按钮显示
            sideConfigScreen.updateAllButtons();
            sideConfigScreen.sendConfigUpdate();
        });
        this.sideConfigScreen = sideConfigScreen;
        this.direction = direction;
        this.mode = mode;
        this.tooltip = new ArrayList<>();
        updateTooltip();
    }

    /**
     * 更新按钮的工具提示
     */
    private void updateTooltip() {
        this.tooltip.clear();
        String sideName = Component.translatable("direction.avaritia." + this.direction.getName()).getString();
        String modeName = this.mode.getDisplayName().getString();

        this.tooltip.add(Component.literal(sideName + ": " + modeName).getVisualOrderText());
        this.tooltip.add(Component.translatable("tooltip.avaritia.side.click_to_cycle").getVisualOrderText());
    }


    public void updateMode(SideConfiguration.SideMode newMode) {
        this.mode = newMode;
        updateTooltip();
    }

    @Override
    public void renderWidget(@NotNull GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        int texX;
        int texY = 118; // 按钮纹理在图集中的Y位置

        if (this.mode == SideConfiguration.SideMode.OFF) {
            texX = 0;
        } else if (this.mode == SideConfiguration.SideMode.PASSIVE_OUTPUT || this.mode == SideConfiguration.SideMode.PASSIVE_MIXIN) {
            texX = 22;
        } else if (this.mode == SideConfiguration.SideMode.ACTIVE_INPUT) {
            texX = 2 * 22;
        } else if (this.mode == SideConfiguration.SideMode.ACTIVE_OUTPUT) {
            texX = 3 * 22;
        } else if (this.mode == SideConfiguration.SideMode.ACTIVE_MIXIN) {
            texX = 4 * 22;
        } else {
            // 非法模式，显示为OFF
            texX = 0;
        }

        if (this.isHovered) {
            texY += 23; // 悬停状态
        }

        //? if 1.21.1 {
        /*pGuiGraphics.blit(Res.SIDE_CONFIG_TEX, getX(), getY(), texX, texY, getWidth(), getHeight(), 256, 256);
        *///?} else {
        pGuiGraphics.blit(Res.SIDE_CONFIG_TEX, this.getX(), this.getY(), texX, texY, this.width, this.height, 256, 256);
        //?}

        if (this.isHovered) {
            sideConfigScreen.setTooltipForNextRenderPass(tooltip);
        }
    }
}
