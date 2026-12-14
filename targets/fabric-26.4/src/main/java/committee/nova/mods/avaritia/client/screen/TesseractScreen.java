package committee.nova.mods.avaritia.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.common.container.DummyChannelContainer;
import committee.nova.mods.avaritia.core.chest.InfinityChestContainer;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.net.channel.C2SChannelFilterPack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import static committee.nova.mods.avaritia.client.screen.TesseractPanel.*;

/** 11x9 Tesseract storage view with crafting controls and long-count overlays. */
public final class TesseractScreen extends BaseContainerScreen<TesseractMenu> {
    private static final Identifier TEXTURE = Const.rl("textures/gui/chest/channel_panel.png");
    private static final int TEXTURE_SIZE = 256;
    private TesseractPanel panel;
    private EditBox search;
    private final List<Button> craftingButtons = new ArrayList<>();
    private final WidgetSprites legacySprites = new WidgetSprites(TEXTURE, TEXTURE);
    private int controlPress = -1;

    private TesseractOwnerTooltip ownerTooltip;

    public TesseractScreen(TesseractMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, null, WIDTH, HEIGHT, WIDTH, HEIGHT);
        titleLabelX = TITLE_X;
        titleLabelY = TITLE_Y;
        inventoryLabelX = INVENTORY_TITLE_X;
        inventoryLabelY = INVENTORY_TITLE_Y;
    }

    @Override
    protected void updateSlotWidgets() {
        panel = TesseractPanel.fit(width, height);
        leftPos = panel.left();
        topPos = panel.top();
        controlPress = -1;
        if (menu.requestEquipment()) sendMenuButton(TesseractMenu.EQUIPMENT_READY);
        // SlotGroup covers the gaps too. Keep search and buttons first in the event list.
        addTerminalControls();
        List<SlotWidget> widgets = new ArrayList<>(menu.slots.size());
        for (Slot slot : menu.slots) widgets.add(new TerminalSlot(slot));
        setSlotWidgets(widgets);
    }

    private void addTerminalControls() {
        craftingButtons.clear();
        search = new EditBox(font, panel.x(SEARCH_X), panel.y(SEARCH_Y), panel.width(SEARCH_X, SEARCH_WIDTH),
                panel.height(SEARCH_Y, SEARCH_HEIGHT), Component.translatable("gui.avaritia.search")) {
            @Override
            public int getInnerWidth() {
                return SEARCH_WIDTH;
            }

            private MouseButtonEvent local(MouseButtonEvent event) {
                return new MouseButtonEvent(getX() + (event.x() - getX()) / panel.scale(),
                        getY() + (event.y() - getY()) / panel.scale(), event.buttonInfo());
            }

            @Override
            public void onClick(MouseButtonEvent event, boolean twice) {
                super.onClick(local(event), twice);
            }

            @Override
            protected void onDrag(MouseButtonEvent event, double dx, double dy) {
                super.onDrag(local(event), dx / panel.scale(), dy / panel.scale());
            }

            @Override
            public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
                graphics.pose().pushMatrix();
                graphics.pose().translate(leftPos + SEARCH_X - getX(), topPos + SEARCH_Y - getY());
                super.extractWidgetRenderState(graphics);
                graphics.pose().popMatrix();
            }
        };
        search.setBordered(false);
        search.setMaxLength(64);
        search.setValue(menu.filter());
        search.setResponder(menu::setFilterFromClient);
        addRenderableWidget(UiInspector.name(search, "tesseract.search"));

        UiInspector.name(addLegacyButton(CONTROL_X, CRAFTING_TOGGLE_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> toggleTextureX(menu.isCraftingMode()), () -> CRAFTING_ICON_TEXTURE_Y, 1,
                null), "tesseract.crafting");
        Button lockButton = UiInspector.name(addLegacyButton(CONTROL_X, LOCK_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> toggleTextureX(menu.isLocked()), () -> LOCK_ICON_TEXTURE_Y, 0,
                null), "tesseract.lock");
        ownerTooltip = new TesseractOwnerTooltip(lockButton, menu.owner,
                profile -> profile.id(), profile -> profile.name());
        UiInspector.name(addLegacyButton(CONTROL_X, CHANNEL_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> ICON_TEXTURE_X, () -> CHANNEL_ICON_TEXTURE_Y, 5,
                Component.translatable("gui.avaritia.channel.tip1", menu.channel.getName())), "tesseract.channel");
        UiInspector.name(addLegacyButton(CONTROL_X, SORT_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> ICON_TEXTURE_X, () -> sortTextureY(menu.sortType()), -1,
                Component.translatable("gui.avaritia.sort.tip1")), "tesseract.sort");
        UiInspector.name(addLegacyButton(CONTROL_X, VIEW_Y, CONTROL_SIZE, CONTROL_SIZE,
                () -> ICON_TEXTURE_X, () -> viewTextureY(menu.viewType()), 4,
                Component.translatable("gui.avaritia.view.all")), "tesseract.view");

        craftingButtons.add(UiInspector.name(addCraftButton(CRAFT_BUTTON_X, CRAFT_TO_CHANNEL_Y,
                CRAFT_TO_CHANNEL_TEXTURE_Y, 0, Component.translatable("gui.avaritia.craft.channel")), "tesseract.craft.channel"));
        craftingButtons.add(UiInspector.name(addCraftButton(CRAFT_BUTTON_X, CRAFT_TO_INVENTORY_Y,
                CRAFT_TO_INVENTORY_TEXTURE_Y, 1, Component.translatable("gui.avaritia.craft.inv")), "tesseract.craft.inventory"));
        craftingButtons.add(UiInspector.name(addCraftButton(CRAFT_BUTTON_X, CRAFT_AND_DROP_Y,
                CRAFT_AND_DROP_TEXTURE_Y, 2, Component.translatable("gui.avaritia.craft.drop")), "tesseract.craft.drop"));
        updateCraftingButtons();
    }

    private Button addLegacyButton(int x, int y, int width, int height, IntSupplier textureX,
                                   IntSupplier textureY, int id, Component tooltip) {
        LegacyButton button = new LegacyButton(x, y, width, height, textureX, textureY,
                () -> sendMenuButton(id == -1 && isShiftDown() ? 3 : id == -1 ? 2 : id));
        if (tooltip != null) {
            button.setTooltip(Tooltip.create(tooltip));
        }
        return addRenderableWidget(button);
    }

    private Button addCraftButton(int x, int y, int textureY, int row, Component tooltip) {
        LegacyButton button = new LegacyButton(x, y, CRAFT_BUTTON_WIDTH, CRAFT_BUTTON_HEIGHT,
                () -> ICON_TEXTURE_X, () -> textureY, () -> sendMenuButton(craftButton(row, InputConstants.MOUSE_BUTTON_LEFT, isShiftDown())));
        button.setTooltip(Tooltip.create(tooltip));
        return addRenderableWidget(button);
    }

    private void sendMenuButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (ownerTooltip != null) ownerTooltip.update();
    }

    private void updateCraftingButtons() {
        boolean visible = menu.isCraftingMode();
        craftingButtons.forEach(button -> {
            button.setVisible(visible);
            button.active = visible;
        });
    }

    private boolean isShiftDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        controlPress = -1;
        updateCraftingButtons();
        if (search.isMouseOver(event.x(), event.y())) {
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                search.setValue("");
                setFocused(search);
                controlPress = event.button();
                return true;
            }
        } else if (getFocused() == search) {
            setFocused(null);
        }
        if (menu.isCraftingMode()) {
            for (int i = 0; i < craftingButtons.size(); i++) {
                Button arrow = craftingButtons.get(i);
                if (!arrow.isMouseOver(event.x(), event.y())) continue;
                int id = craftButton(i, event.button(), event.hasShiftDown());
                if (id < 0) return false;
                controlPress = event.button();
                arrow.playDownSound(minecraft.getSoundManager());
                sendMenuButton(id);
                return true;
            }
        }
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() != controlPress) return super.mouseReleased(event);
        controlPress = -1;
        return true;
    }

    @Override
    protected boolean hasClickedOutside(double x, double y) {
        return !panel.contains(x, y, 0, 0, WIDTH, HEIGHT);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        updateCraftingButtons();
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(leftPos, topPos);
        pose.scale(panel.scale(), panel.scale());
        for (BackgroundSlice slice : background(menu.isCraftingMode())) {
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, 0, slice.destinationY(),
                    0, slice.sourceY(), WIDTH, slice.height(), TEXTURE_SIZE, TEXTURE_SIZE);
        }
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, CONTROL_X, CRAFTING_TOGGLE_Y,
                CONTROL_X, CONTROL_COLUMN_TEXTURE_Y, CONTROL_SIZE, CONTROL_COLUMN_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        pose.popMatrix();
        UiInspector.region("tesseract.storage", storageBounds(), null, true);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        // Only scale the panel. Vanilla draws the carried stack and tooltips in screen coordinates.
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(leftPos, topPos);
        pose.scale(panel.scale(), panel.scale());
        pose.translate(-leftPos, -topPos);
        super.extractContents(graphics);
        pose.popMatrix();
    }

    private final class TerminalSlot extends SlotWidget {
        TerminalSlot(Slot slot) {
            super(slot, TesseractScreen.this.minecraft, WIDTH, leftPos, topPos, defaultTooltip(TesseractScreen.this.minecraft));
            setPosition(panel.x(slot.x), panel.y(slot.y));
            setSize(panel.width(slot.x, PITCH), panel.height(slot.y, PITCH));
        }

        @Override
        public void updateX(int left) {
            setX(panel.x(slot().x));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            if (!slot().isActive()) return;
            // Vanilla offsets the item by one pixel inside an 18px widget. The atlas pitch is 17.
            graphics.pose().pushMatrix();
            graphics.pose().translate(leftPos + slot().x - getX() - 1, topPos + slot().y - getY() - 1);
            if (slot().index < TesseractMenu.CHANNEL_START) {
                super.extractWidgetRenderState(graphics);
            } else {
                extractSlotHighlight(graphics, SLOT_HIGHLIGHT_BACK_SPRITE);
                drawStorage(graphics, slot().getContainerSlot(), getX() + 1, getY() + 1);
                extractSlotHighlight(graphics, SLOT_HIGHLIGHT_FRONT_SPRITE);
            }
            graphics.pose().popMatrix();
        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            if (slot().index < TesseractMenu.CHANNEL_START) {
                super.extractTooltipForNextRenderPass(graphics);
                return;
            }
            if (!slot().isActive() || !menu.getCarried().isEmpty() || !(isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard())) return;
            DummyChannelContainer.Entry entry = menu.projected().entry(slot().getContainerSlot());
            if (entry.kind() == DummyChannelContainer.Kind.EMPTY) return;
            List<Component> lines = new ArrayList<>();
            if (entry.kind() == DummyChannelContainer.Kind.ITEM) {
                lines.addAll(getTooltipFromItem(minecraft, entry.item()));
            } else {
                lines.add(Component.literal(entry.displayName()));
                lines.add(Component.literal(entry.identifier()).withColor(0x777777));
            }
            String unit = entry.kind() == DummyChannelContainer.Kind.FLUID ? " mB"
                    : entry.kind() == DummyChannelContainer.Kind.ENERGY ? " FE" : "";
            lines.add(Component.literal(InfinityChestContainer.formatExactAmount(entry.amount()) + unit));
            graphics.setComponentTooltipForNextFrame(TesseractScreen.this.font, lines, graphics.mouseX(), graphics.mouseY());
        }
    }

    private void drawStorage(GuiGraphicsExtractor graphics, int index, int x, int y) {
        DummyChannelContainer.Entry entry = menu.projected().entry(index);
        if (entry.kind() == DummyChannelContainer.Kind.EMPTY) return;
        if (entry.kind() == DummyChannelContainer.Kind.FLUID) {
            var state = entry.fluid().getFluid().defaultFluidState();
            FluidModel model = minecraft.getModelManager().getFluidStateModelSet().get(state);
            TextureAtlasSprite sprite = model.stillMaterial().sprite();
            var tint = model.tintSource();
            int color = tint == null ? -1 : tint.colorInWorld(state.createLegacyBlock(), minecraft.level,
                    menu.player.blockPosition()) | 0xFF000000;
            graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, 16, 16, color);
        } else {
            graphics.item(entry.item(), x, y);
            graphics.itemDecorations(font, entry.item(), x, y);
        }
        if (index >= menu.projected().formatCount.size()) return;
        String amount = menu.projected().formatCount.get(index);
        int textWidth = font.width(amount);
        var window = minecraft.getWindow();
        var label = TesseractCount.fit(panel.scale(), window.getWidth(), window.getHeight(),
                window.getGuiScaledWidth(), window.getGuiScaledHeight(), textWidth);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + 16, y + 15);
        pose.scale(label.scale(), label.scale());
        if (label.columns() == 0) graphics.text(font, amount, -textWidth, -8, 0xFFFFFFFF, true);
        else label.compact(amount, graphics::fill);
        pose.popMatrix();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int visibleSlots = menu.isCraftingMode() ? 77 : 99;
        if (PortableLayout.contains(storageBounds(), mouseX, mouseY)
                && menu.projected().sortedObject.size() > visibleSlots) {
            menu.projected().onMouseScrolled(scrollY > 0);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private ScreenRectangle storageBounds() {
        return new ScreenRectangle(panel.x(5), panel.y(17), panel.width(5, 210),
                panel.height(17, menu.isCraftingMode() ? 120 : 154));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) return super.keyPressed(event);
        return search.keyPressed(event) || search.canConsumeInput() || super.keyPressed(event);
    }

    @Override
    public void onClose() {
        NetworkHandler.sendToServer(new C2SChannelFilterPack(menu.containerId, search.getValue()));
        super.onClose();
    }

    private final class LegacyButton extends ImageButton {
        private final IntSupplier textureX;
        private final IntSupplier textureY;
        private final int localX, localY, localWidth, localHeight;

        private LegacyButton(int x, int y, int width, int height, IntSupplier textureX,
                             IntSupplier textureY, Runnable action) {
            super(panel.x(x), panel.y(y), panel.width(x, width), panel.height(y, height), legacySprites, ignored -> action.run());
            this.textureX = textureX;
            this.textureY = textureY;
            localX = x;
            localY = y;
            localWidth = width;
            localHeight = height;
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics) {
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, leftPos + localX, topPos + localY, textureX.getAsInt(),
                    textureY.getAsInt(), localWidth, localHeight, TEXTURE_SIZE, TEXTURE_SIZE);
        }
    }
}
