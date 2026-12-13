package committee.nova.mods.avaritia.client.screen;
import net.minecraft.client.gui.GuiPipeline;

import committee.nova.mods.avaritia.client.screen.side.SideConfigButton;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.registry.ModTooltips;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;

/**
 * 中子压缩机界面。
 */
public class NeutronCompressorScreen extends BaseContainerScreen<NeutronCompressorMenu> {
    private Button lockButton;
    private Button ejectButton;
    private Button configButton;
    private ScreenRectangle material;
    private ScreenRectangle progress;

    public NeutronCompressorScreen(NeutronCompressorMenu container, Inventory inventory, Component title) {
        super(container, inventory, title, ScreenTextures.NEUTRON_COMPRESSOR);
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;
        material = PortableLayout.translate(new ScreenRectangle(63, 35, 17, 16), x, y);
        progress = PortableLayout.translate(new ScreenRectangle(89, 35, 23, 16), x, y);

        this.lockButton = UiInspector.name(new LockButton(x + 40, y + 55), "compressor.lock");
        this.ejectButton = UiInspector.name(new EjectButton(x + 40, y + 20), "compressor.eject");
        this.configButton = UiInspector.name(new SideConfigButton(this, x - 20, y), "compressor.config");
        this.addRenderableWidget(this.lockButton);
        this.addRenderableWidget(this.ejectButton);
        this.addRenderableWidget(this.configButton);
    }


    private void lockRecipe() {
        if (this.minecraft != null && this.minecraft.player != null) {
            NetworkHandler.sendCompressorLockPacket(this.menu.getBlockPos(), !isRecipeLocked());
        }
    }
    private void ejectMaterials() {
        if (this.minecraft != null && this.minecraft.player != null) {
            NetworkHandler.sendCompressorEjectPacket(this.menu.getBlockPos());
        }
    }

    private class LockButton extends ImageButton {
        private final List<FormattedCharSequence> tips = new ArrayList<>();
        private Boolean displayedLock;

        public LockButton(int pX, int pY) {
            super(pX, pY, 14, 13, new WidgetSprites(ScreenTextures.NEUTRON_COMPRESSOR, ScreenTextures.NEUTRON_COMPRESSOR), pButton -> lockRecipe());
            updateLockState();
        }

        private void updateLockState() {
            boolean locked = isRecipeLocked();
            if (displayedLock != null && displayedLock == locked) return;
            displayedLock = locked;
            setMessage(Component.literal(locked ? "🔒" : "🔓"));
            tips.clear();
            if (locked) {
                tips.add(Component.translatable("button.avaritia.lock_button_1").withStyle(ChatFormatting.GREEN).getVisualOrderText());
                tips.add(Component.translatable("button.avaritia.lock_button_2").withStyle(ChatFormatting.GRAY).getVisualOrderText());
            } else {
                tips.add(Component.translatable("button.avaritia.lock_button_3").withStyle(ChatFormatting.YELLOW).getVisualOrderText());
                tips.add(Component.translatable("button.avaritia.lock_button_4").withStyle(ChatFormatting.GRAY).getVisualOrderText());
            }
        }

        @Override
        @ParametersAreNonnullByDefault
        public void extractContents(GuiGraphicsExtractor pPoseStack) {
            updateLockState();
            int pMouseX = pPoseStack.mouseX();
            int pMouseY = pPoseStack.mouseY();
            float pPartialTick = pPoseStack.partialTicks();
            var resourceLocation = ScreenTextures.NEUTRON_COMPRESSOR;
            var xTexStart = 177;
            var yTexStart = 47;
            if (this.isHovered) {
                if (isRecipeLocked()) pPoseStack.blit(GuiPipeline.TEXTURED, resourceLocation, this.getX(), this.getY(), xTexStart + 14 + 1, yTexStart + 13 + 1, this.width, this.height, 256, 256);
                else pPoseStack.blit(GuiPipeline.TEXTURED, resourceLocation, this.getX(), this.getY(), xTexStart + 14 + 1, yTexStart, this.width, this.height, 256, 256);
                pPoseStack.setTooltipForNextFrame(font, tips, pMouseX, pMouseY);
            } else {
                if (isRecipeLocked()) pPoseStack.blit(GuiPipeline.TEXTURED, resourceLocation, this.getX(), this.getY(), xTexStart, yTexStart + 13 + 1, this.width, this.height, 256, 256);
                else pPoseStack.blit(GuiPipeline.TEXTURED, resourceLocation, this.getX(), this.getY(), xTexStart, yTexStart, this.width, this.height, 256, 256);
            }


        }
    }

    private class EjectButton extends ImageButton {
        private final List<FormattedCharSequence> tips = new ArrayList<>();

        public EjectButton(int pX, int pY) {
            super(pX, pY, 14, 11, new WidgetSprites(ScreenTextures.NEUTRON_COMPRESSOR, ScreenTextures.NEUTRON_COMPRESSOR), pButton -> ejectMaterials());
            tips.add(Component.translatable("button.avaritia.eject_button_1").withStyle(ChatFormatting.AQUA).getVisualOrderText());
            tips.add(Component.translatable("button.avaritia.eject_button_2").withStyle(ChatFormatting.GRAY).getVisualOrderText());
        }

        @Override
        @ParametersAreNonnullByDefault
        public void extractContents(GuiGraphicsExtractor pPoseStack) {
            int pMouseX = pPoseStack.mouseX();
            int pMouseY = pPoseStack.mouseY();
            float pPartialTick = pPoseStack.partialTicks();
            var resourceLocation = ScreenTextures.NEUTRON_COMPRESSOR;
            var xTexStart = 177;
            var yTexStart = 35;
            if (this.isHovered) {
                pPoseStack.setTooltipForNextFrame(font, tips, pMouseX, pMouseY);
                pPoseStack.blit(GuiPipeline.TEXTURED, resourceLocation, this.getX(), this.getY(), xTexStart + 14 + 1, yTexStart, this.width, this.height, 256, 256);
            } else {
                pPoseStack.blit(GuiPipeline.TEXTURED, resourceLocation, this.getX(), this.getY(), xTexStart, yTexStart, this.width, this.height, 256, 256);
            }
        }
    }

    @Override
    protected void renderFg(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        if (PortableLayout.contains(material, pMouseX, pMouseY)) {
            List<Component> tooltip = new ArrayList<>();

            if (this.getMaterialCount() < 1) {
                tooltip.add(ModTooltips.EMPTY.color(ChatFormatting.WHITE).build());
            } else {
                if (this.hasMaterialStack()) {
                    tooltip.add(this.getMaterialStackDisplayName());
                }

                var text = Component.translatable(
                        "gui.avaritia.neutron_compressor.material_count",
                        number(this.getMaterialCount()),
                        number(this.getMaterialsRequired()));

                tooltip.add(text);
            }

            pGuiGraphics.setComponentTooltipForNextFrame(font, tooltip, pMouseX, pMouseY);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphicsExtractor stack, int mouseX, int mouseY) {
        var title = this.getTitle().getString();
        stack.text(font, title, (this.imageWidth / 2 - this.font.width(title) / 2), 6, LABEL_COLOR, false);
        stack.text(font, this.playerInventoryTitle, 8, this.imageHeight - 94, LABEL_COLOR, false);
        int pending = getMenu().getInputCount();
        if (pending > 0) {
            var count = Component.translatable("gui.avaritia.compressor.pending", Integer.toString(pending));
            stack.text(font, count, 62, 58, LABEL_COLOR, false);
        }
    }


    @Override
    protected void renderBgs(GuiGraphicsExtractor pGuiGraphics, float pPartialTick, int pX, int pY) {
        if (this.hasRecipe()) {
            if (this.getMaterialCount() > 0 && this.getMaterialsRequired() > 0) {
                int filled = this.getMaterialBarScaled(material.width() - 1);
                pGuiGraphics.blit(GuiPipeline.TEXTURED, ScreenTextures.NEUTRON_COMPRESSOR, material.left(), material.top(), 176, 18, filled + 1, material.height(), 256, 256);
            }

            if (this.getProgress() > 0 && this.getMaterialCount() >= this.getMaterialsRequired()) {
                int filled = this.getProgressBarScaled(progress.width() - 1);
                pGuiGraphics.blit(GuiPipeline.TEXTURED, ScreenTextures.NEUTRON_COMPRESSOR, progress.left(), progress.top(), 176, 0, filled + 1, progress.height(), 256, 256);
            }
        }
        UiInspector.region("compressor.material", material, null, true);
        UiInspector.region("compressor.progress", progress, null, false);
    }

    private Component getMaterialStackDisplayName() {
        var level = Minecraft.getInstance().level;

        if (level != null) {
            var container = this.getMenu();
            var tile = level.getBlockEntity(container.getBlockPos());

            if (tile instanceof NeutronCompressorTile compressor) {
                var materialStack = compressor.getMaterialStack();

                return materialStack.getHoverName();
            }
        }

        return Component.literal("");
    }

    public boolean hasRecipe() {
        return this.menu.getMaterialsRequired() > 0;
    }

    public boolean hasMaterialStack() {
        if (this.menu.getTileEntity() == null)
            return false;

        return this.menu.getTileEntity().hasMaterialStack();
    }

    public int getProgress() {
        return this.menu.getProgress();
    }

    public int getMaterialCount() {
        return this.menu.getMaterialCount();
    }

    public int getMaterialsRequired() {
        return this.menu.getMaterialsRequired();
    }

    public int getTimeRequired() {
        return this.menu.getTimeRequired();
    }

    public int getMaterialBarScaled(int pixels) {
        int i = Math.clamp(this.getMaterialCount(), 0, this.getMaterialsRequired());
        int j = this.getMaterialsRequired();
        return j != 0 && i != 0 ? (int) ((long) i * pixels / j) : 0;
    }

    public int getProgressBarScaled(int pixels) {
        int i = Math.clamp(this.getProgress(), 0, this.getTimeRequired());
        int j = this.getTimeRequired();
        return j != 0 && i != 0 ? (int) ((long) i * pixels / j) : 0;
    }

    public boolean isRecipeLocked() {
        return this.menu.isRecipeLocked();
    }

    public boolean canEjectMaterials() {
        return this.getMaterialCount() > 0;
    }


}
