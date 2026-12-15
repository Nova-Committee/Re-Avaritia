package committee.nova.mods.avaritia.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.api.client.render.FluidItemRender;
import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.net.channel.C2SChannelFilterPack;
import committee.nova.mods.avaritia.core.channel.ClientChannel;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntSupplier;

import static committee.nova.mods.avaritia.client.screen.TesseractPanel.*;

/** 使用 1.20.1 材质图集的超立方体存储与合成界面。 */
public class TesseractScreen extends AbstractContainerScreen<TesseractMenu> {
    private static final ResourceLocation GUI_IMG = Res.BLACK_HOLE_CHANNEL_PANEL;
    private static final int TEXTURE_SIZE = 256;
    private static final int CHANNEL_SLOT_START = 51;

    private final List<Button> craftingButtons = new ArrayList<>();
    private TesseractPanel panel;
    private EditBox searchBox;
    private int controlPress = -1;

    private TesseractOwnerTooltip ownerTooltip;

    public TesseractScreen(TesseractMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        titleLabelX = TITLE_X;
        titleLabelY = TITLE_Y;
        inventoryLabelX = INVENTORY_TITLE_X;
        inventoryLabelY = INVENTORY_TITLE_Y;
    }

    @Override
    protected void init() {
        String query = searchBox == null ? menu.filter : searchBox.getValue();
        super.init();
        panel = TesseractPanel.fit(width, height);
        leftPos = panel.left();
        topPos = panel.top();
        controlPress = -1;
        craftingButtons.clear();

        searchBox = new EditBox(font, leftPos + SEARCH_X, topPos + SEARCH_Y, SEARCH_WIDTH, SEARCH_HEIGHT,
                Component.translatable("gui.avaritia.search"));
        searchBox.setMaxLength(64);
        searchBox.setBordered(false);
        searchBox.setValue(query);
        searchBox.setResponder(value -> {
            String filter = value.toLowerCase(Locale.ROOT);
            if (filter.equals(menu.filter)) return;
            menu.filter = filter;
            menu.dummyChannelContainer.refreshContainer(true);
            menu.dummyChannelContainer.onScrollTo(0);
        });
        addRenderableWidget(UiInspector.name(searchBox, "tesseract.search"));

        UiInspector.name(addLegacyButton(CONTROL_X, CRAFTING_TOGGLE_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> toggleTextureX(menu.craftingMode), () -> CRAFTING_ICON_TEXTURE_Y,
                this::toggleCraftingMode, null), "tesseract.crafting");
        if (minecraft.gameMode != null && menu.subscribeToLock()) sendMenuButton(TesseractMenu.LOCK_UPDATES);
        Button lockButton = UiInspector.name(addLegacyButton(CONTROL_X, LOCK_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> toggleTextureX(menu.lockIconState()), () -> LOCK_ICON_TEXTURE_Y,
                this::toggleLock, null), "tesseract.lock");
        ownerTooltip = new TesseractOwnerTooltip(lockButton, menu.owner,
                profile -> profile.getId(), profile -> profile.getName());
        UiInspector.name(addLegacyButton(CONTROL_X, CHANNEL_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> ICON_TEXTURE_X, () -> CHANNEL_ICON_TEXTURE_Y,
                () -> sendMenuButton(5), Component.translatable("gui.avaritia.channel.tip1", menu.channel.getName())), "tesseract.channel");
        UiInspector.name(addLegacyButton(CONTROL_X, SORT_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> ICON_TEXTURE_X, () -> sortTextureY(menu.sortType),
                this::cycleSort, Component.translatable("gui.avaritia.sort.tip1")), "tesseract.sort");
        UiInspector.name(addLegacyButton(CONTROL_X, VIEW_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> ICON_TEXTURE_X, () -> viewTextureY(menu.viewType),
                this::changeViewType, Component.translatable("gui.avaritia.view.all")), "tesseract.view");

        UiInspector.name(addCraftButton(CRAFT_TO_CHANNEL_Y, CRAFT_TO_CHANNEL_TEXTURE_Y, 0,
                Component.translatable("gui.avaritia.craft.channel")), "tesseract.craft.channel");
        UiInspector.name(addCraftButton(CRAFT_TO_INVENTORY_Y, CRAFT_TO_INVENTORY_TEXTURE_Y, 1,
                Component.translatable("gui.avaritia.craft.inv")), "tesseract.craft.inventory");
        UiInspector.name(addCraftButton(CRAFT_AND_DROP_Y, CRAFT_AND_DROP_TEXTURE_Y, 2,
                Component.translatable("gui.avaritia.craft.drop")), "tesseract.craft.drop");
        updateCraftingButtons();
        menu.dummyChannelContainer.refreshContainer(true);
        menu.craftModeSetter = () -> {
            if (!menu.craftingMode) {
                toggleCraftingMode();
            }
        };
    }

    private Button addLegacyButton(int x, int y, int buttonWidth, int buttonHeight, IntSupplier textureX,
                                   IntSupplier textureY, Runnable action, Component tooltip) {
        LegacyButton button = new LegacyButton(leftPos + x, topPos + y, buttonWidth, buttonHeight,
                textureX, textureY, action);
        if (tooltip != null) {
            button.setTooltip(Tooltip.create(tooltip));
        }
        return addRenderableWidget(button);
    }

    private Button addCraftButton(int y, int textureY, int row, Component tooltip) {
        Button button = addLegacyButton(CRAFT_BUTTON_X, y, CRAFT_BUTTON_WIDTH, CRAFT_BUTTON_HEIGHT,
                () -> ICON_TEXTURE_X, () -> textureY,
                () -> sendMenuButton(craftButton(row, InputConstants.MOUSE_BUTTON_LEFT, hasShiftDown())), tooltip);
        craftingButtons.add(button);
        return button;
    }

    private void sendMenuButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void toggleCraftingMode() {
        menu.craftingMode = !menu.craftingMode;
        menu.dummyChannelContainer.refreshContainer(true);
        searchBox.setFocused(false);
        updateCraftingButtons();
        sendMenuButton(1);
    }

    private void toggleLock() {
        if (menu.owner.equals(menu.player.getUUID()) || menu.owner.equals(Const.AVARITIA_FAKE_PLAYER.getId())) {
            menu.locked = !menu.locked;
            searchBox.setFocused(false);
            sendMenuButton(0);
        }
    }

    private void cycleSort() {
        if (hasShiftDown()) {
            menu.reverseSort();
            sendMenuButton(3);
        } else {
            menu.nextSort();
            sendMenuButton(2);
        }
    }

    private void changeViewType() {
        menu.changeViewType();
        sendMenuButton(4);
    }

    private void updateCraftingButtons() {
        craftingButtons.forEach(button -> {
            button.visible = menu.craftingMode;
            button.active = menu.craftingMode;
        });
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (ownerTooltip != null) ownerTooltip.update();
        if (searchBox.isFocused()) {
            searchBox.tick();
        }
        updateCraftingButtons();
    }

    private ScreenRectangle storageBounds() {
        return new ScreenRectangle(panel.x(5), panel.y(17), panel.width(5, 210),
                panel.height(17, menu.craftingMode ? 120 : 154));
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (BackgroundSlice slice : background(menu.craftingMode)) {
            graphics.blit(GUI_IMG, leftPos, topPos + slice.destinationY(), 0, slice.sourceY(),
                    imageWidth, slice.height(), TEXTURE_SIZE, TEXTURE_SIZE);
        }
        graphics.blit(GUI_IMG, leftPos + CONTROL_X, topPos + CRAFTING_TOGGLE_Y, CONTROL_X, CONTROL_COLUMN_TEXTURE_Y,
                CONTROL_SIZE, CONTROL_COLUMN_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        UiInspector.region("tesseract.storage", storageBounds(), null, true);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        // This version draws the carried stack inside super.render, in the same coordinates as the slots.
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(leftPos, topPos, 0);
        pose.scale(panel.scale(), panel.scale(), 1F);
        pose.translate(-leftPos, -topPos, 0);
        super.render(graphics, panel.unscale(mouseX, leftPos), panel.unscale(mouseY, topPos), partialTick);
        renderFluids(graphics);
        renderStoredCounts(graphics);
        pose.popPose();
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderFluids(GuiGraphics graphics) {
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(leftPos, topPos, 300.0D);
        menu.dummyChannelContainer.fluidStacks.forEach((index, fluidStack) -> {
            Slot slot = menu.slots.get(CHANNEL_SLOT_START + index);
            if (slot.isActive()) {
                FluidItemRender.renderFluid(fluidStack, poseStack, slot.x, slot.y, 0);
            }
        });
        poseStack.popPose();
    }

    private void renderStoredCounts(GuiGraphics graphics) {
        int count = Math.min(menu.dummyChannelContainer.formatCount.size(), menu.slots.size() - CHANNEL_SLOT_START);
        for (int index = 0; index < count; index++) {
            Slot slot = menu.slots.get(CHANNEL_SLOT_START + index);
            if (!slot.isActive() || slot.getItem().isEmpty()) {
                continue;
            }
            String value = menu.dummyChannelContainer.formatCount.get(index);
            int textWidth = font.width(value);
            var window = minecraft.getWindow();
            var label = TesseractCount.fit(panel.scale(), window.getWidth(), window.getHeight(),
                    window.getGuiScaledWidth(), window.getGuiScaledHeight(), textWidth);
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(leftPos + slot.x + 16, topPos + slot.y + 15, 300);
            pose.scale(label.scale(), label.scale(), 1F);
            if (label.columns() == 0) graphics.drawString(font, value, -textWidth, -8, 0xFFFFFFFF, true);
            else label.compact(value, graphics::fill);
            pose.popPose();
        }
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        if (hoveredSlot == null || hoveredSlot.index < CHANNEL_SLOT_START) {
            super.renderTooltip(graphics, mouseX, mouseY);
            return;
        }
        int index = hoveredSlot.getContainerSlot();
        var view = menu.dummyChannelContainer;
        if (!menu.getCarried().isEmpty() || !hoveredSlot.isActive() || index >= view.viewingObject.size()) return;
        String[] entry = view.viewingObject.get(index);
        String id = entry[1];
        List<Component> lines = new ArrayList<>();
        String count;
        switch (entry[0]) {
            case "fluid" -> {
                var fluid = view.fluidStacks.get(index);
                if (fluid == null) return;
                lines.add(fluid.getDisplayName());
                lines.add(Component.literal(id).withStyle(style -> style.withColor(0x777777)));
                count = StorageUtils.DECIMAL_FORMAT.format(menu.channel.getRealFluidAmount(id)) + " mB";
            }
            case "energy" -> {
                lines.add(hoveredSlot.getItem().getHoverName());
                lines.add(Component.literal(id).withStyle(style -> style.withColor(0x777777)));
                count = StorageUtils.DECIMAL_FORMAT.format(menu.channel.getRealFEAmount()) + " FE";
            }
            default -> {
                lines.addAll(getTooltipFromItem(minecraft, hoveredSlot.getItem()));
                count = StorageUtils.DECIMAL_FORMAT.format(menu.channel.getRealItemAmount(id));
            }
        }
        lines.add(Component.literal(count));
        graphics.renderTooltip(font, lines, hoveredSlot.getItem().getTooltipImage(), mouseX, mouseY);
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        double dx = mouseX - leftPos - x, dy = mouseY - topPos - y;
        return dx >= 0 && dx < width + 1 && dy >= 0 && dy < height + 1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = panel.unscale(mouseX, leftPos), y = panel.unscale(mouseY, topPos);
        controlPress = -1;
        if (searchBox.isMouseOver(x, y)) {
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                searchBox.setValue("");
                setFocused(searchBox);
                controlPress = button;
                return true;
            }
        } else if (getFocused() == searchBox) {
            setFocused(null);
        }
        if (menu.craftingMode) {
            for (int i = 0; i < craftingButtons.size(); i++) {
                Button arrow = craftingButtons.get(i);
                if (!arrow.isMouseOver(x, y)) continue;
                int id = craftButton(i, button, hasShiftDown());
                if (id < 0) return false;
                controlPress = button;
                arrow.playDownSound(minecraft.getSoundManager());
                sendMenuButton(id);
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == controlPress) {
            controlPress = -1;
            return true;
        }
        return super.mouseReleased(panel.unscale(x, leftPos), panel.unscale(y, topPos), button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return super.mouseDragged(panel.unscale(x, leftPos), panel.unscale(y, topPos), button,
                dx / panel.scale(), dy / panel.scale());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) return super.keyPressed(keyCode, scanCode, modifiers);
        return searchBox.keyPressed(keyCode, scanCode, modifiers) || searchBox.canConsumeInput()
                || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int visibleSlots = menu.craftingMode ? 77 : 99;
        if (PortableLayout.contains(storageBounds(), mouseX, mouseY)
                && menu.dummyChannelContainer.sortedObject.size() > visibleSlots) {
            menu.dummyChannelContainer.onMouseScrolled(delta > 0);
            return true;
        }
        return super.mouseScrolled(panel.unscale(mouseX, leftPos), panel.unscale(mouseY, topPos), delta);
    }

    @Override
    public void onClose() {
        NetworkHandler.CHANNEL.sendToServer(new C2SChannelFilterPack(menu.containerId, menu.filter));
        if (menu.channel instanceof ClientChannel channel) {
            channel.removeListener();
        }
        super.onClose();
    }

    private final class LegacyButton extends ImageButton {
        private final IntSupplier textureX;
        private final IntSupplier textureY;

        private LegacyButton(int x, int y, int buttonWidth, int buttonHeight, IntSupplier textureX,
                             IntSupplier textureY, Runnable action) {
            super(x, y, buttonWidth, buttonHeight, 0, 0, GUI_IMG, ignored -> action.run());
            this.textureX = textureX;
            this.textureY = textureY;
        }

        @Override
        public void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.blit(GUI_IMG, getX(), getY(), textureX.getAsInt(), textureY.getAsInt(),
                    width, height, TEXTURE_SIZE, TEXTURE_SIZE);
        }
    }
}
