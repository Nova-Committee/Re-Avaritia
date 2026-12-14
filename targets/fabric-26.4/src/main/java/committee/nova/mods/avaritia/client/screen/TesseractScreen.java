package committee.nova.mods.avaritia.client.screen;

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
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntSupplier;

import static committee.nova.mods.avaritia.client.screen.TesseractScreenLayout.*;

/** 11x9 Tesseract storage view with crafting controls and long-count overlays. */
public final class TesseractScreen extends BaseContainerScreen<TesseractMenu> {
    private static final Identifier TEXTURE = Const.rl("textures/gui/chest/channel_panel.png");
    private static final int TEXTURE_SIZE = 256;
    private TesseractScreenLayout layout;
    private List<Slice> storageBackground;
    private List<Slice> craftingBackground;
    private EditBox search;
    private final List<Button> craftingButtons = new ArrayList<>();
    private final WidgetSprites legacySprites = new WidgetSprites(TEXTURE, TEXTURE);

    public TesseractScreen(TesseractMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, null, WIDTH, HEIGHT, WIDTH, HEIGHT);
        titleLabelX = 8;
        titleLabelY = 5;
    }

    @Override
    protected void updateSlotWidgets() {
        // AbstractContainerScreen.init calls this once per screen rebuild.
        layout = forHeight(height);
        leftPos = (width - imageWidth + 4) / 2;
        topPos = (height - layout.height()) / 2;
        storageBackground = layout.background(false);
        craftingBackground = layout.background(true);
        inventoryLabelX = layout.compact() ? 6 : layout.inventoryX();
        inventoryLabelY = layout.compact() ? 188 : 190;
        // getChildAt stops at the first hit. SlotGroup also covers the gaps between its slots.
        addTerminalControls();
        List<SlotWidget> widgets = new ArrayList<>(menu.slots.size());
        for (Slot slot : menu.slots) widgets.add(new TerminalSlot(slot));
        setSlotWidgets(widgets);
    }

    @Override
    protected boolean hasClickedOutside(double x, double y) {
        return x < leftPos || y < topPos || x >= leftPos + imageWidth || y >= topPos + layout.height();
    }

    private void addTerminalControls() {
        craftingButtons.clear();
        search = new EditBox(font, leftPos + SEARCH_X, topPos + SEARCH_Y, SEARCH_WIDTH, SEARCH_HEIGHT,
                Component.translatable("gui.avaritia.search"));
        search.setBordered(false);
        search.setMaxLength(64);
        search.setValue(menu.filter());
        search.setResponder(menu::setFilterFromClient);
        addRenderableWidget(UiInspector.name(search, "tesseract.search"));

        UiInspector.name(addLegacyButton(0,
                () -> toggleTextureX(menu.isCraftingMode()), () -> CRAFTING_ICON_TEXTURE_Y, 1,
                null), "tesseract.crafting");
        UiInspector.name(addLegacyButton(1,
                () -> toggleTextureX(menu.isLocked()), () -> LOCK_ICON_TEXTURE_Y, 0,
                Component.translatable("gui.avaritia.owner", menu.player.getName())), "tesseract.lock");
        UiInspector.name(addLegacyButton(2,
                () -> ICON_TEXTURE_X, () -> CHANNEL_ICON_TEXTURE_Y, 5,
                Component.translatable("gui.avaritia.channel.tip1", menu.channel.getName())), "tesseract.channel");
        UiInspector.name(addLegacyButton(3,
                () -> ICON_TEXTURE_X, () -> sortTextureY(menu.sortType()), -1,
                Component.translatable("gui.avaritia.sort.tip1")), "tesseract.sort");
        UiInspector.name(addLegacyButton(4,
                () -> ICON_TEXTURE_X, () -> viewTextureY(menu.viewType()), 4,
                Component.translatable("gui.avaritia.view.all")), "tesseract.view");

        craftingButtons.add(UiInspector.name(addCraftButton(0,
                CRAFT_TO_CHANNEL_TEXTURE_Y, 6, Component.translatable("gui.avaritia.craft.channel")), "tesseract.craft.channel"));
        craftingButtons.add(UiInspector.name(addCraftButton(1,
                CRAFT_TO_INVENTORY_TEXTURE_Y, 10, Component.translatable("gui.avaritia.craft.inv")), "tesseract.craft.inventory"));
        craftingButtons.add(UiInspector.name(addCraftButton(2,
                CRAFT_AND_DROP_TEXTURE_Y, 14, Component.translatable("gui.avaritia.craft.drop")), "tesseract.craft.drop"));
        updateCraftingButtons();
    }

    private Button addLegacyButton(int index, IntSupplier textureX,
                                   IntSupplier textureY, int id, Component tooltip) {
        LegacyButton button = new LegacyButton(leftPos + layout.controlX(index), topPos + layout.controlY(index),
                CONTROL_SIZE, CONTROL_SIZE, textureX, textureY,
                () -> sendMenuButton(id == -1 && isShiftDown() ? 3 : id == -1 ? 2 : id));
        if (tooltip != null) {
            button.setTooltip(Tooltip.create(tooltip));
        }
        return addRenderableWidget(button);
    }

    private Button addCraftButton(int index, int textureY, int baseId, Component tooltip) {
        LegacyButton button = new LegacyButton(leftPos + layout.craftButtonX(index), topPos + layout.craftButtonY(index),
                CRAFT_BUTTON_WIDTH, CRAFT_BUTTON_HEIGHT, () -> ICON_TEXTURE_X, () -> textureY, () -> {
                int amountOffset = isControlDown() ? (isShiftDown() ? 3 : 2) : (isShiftDown() ? 1 : 0);
                sendMenuButton(baseId + amountOffset);
            });
        button.setTooltip(Tooltip.create(tooltip));
        return addRenderableWidget(button);
    }

    private void sendMenuButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void updateCraftingButtons() {
        boolean visible = menu.isCraftingMode();
        craftingButtons.forEach(button -> {
            button.setVisible(visible);
            button.active = visible;
        });
    }

    private boolean isShiftDown() {
        return com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT)
                || com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT);
    }

    private boolean isControlDown() {
        return com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL)
                || com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        updateCraftingButtons();
        for (Slice slice : menu.isCraftingMode() ? craftingBackground : storageBackground) {
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, leftPos + slice.x(), topPos + slice.y(),
                    slice.u(), slice.v(), slice.width(), slice.height(), TEXTURE_SIZE, TEXTURE_SIZE);
        }
        UiInspector.region("tesseract.storage", storageBounds(), null, true);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, titleLabelX, titleLabelY, LABEL_COLOR, false);
        if (!layout.compact() || font.width(playerInventoryTitle) <= 52) {
            graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR, false);
        }
    }

    private int slotX(Slot slot) {
        if (slot.index < TesseractMenu.PLAYER_END) return layout.playerX(slot.x);
        if (slot.index < TesseractMenu.CHANNEL_START) return layout.craftingX(slot.x);
        return slot.x;
    }

    private int slotY(Slot slot) {
        return slot.index < TesseractMenu.PLAYER_END ? layout.playerY(slot.y) : layout.gridY(slot.y);
    }

    private final class TerminalSlot extends SlotWidget {
        TerminalSlot(Slot slot) {
            super(slot, TesseractScreen.this.minecraft, WIDTH, leftPos, topPos, defaultTooltip(TesseractScreen.this.minecraft));
            setPosition(leftPos + slotX(slot), topPos + slotY(slot));
            // Vanilla uses 18px. Adjacent cells in this atlas share a 17px pitch.
            setSize(PITCH, PITCH);
        }

        @Override
        public void updateX(int left) {
            setX(left + slotX(slot()));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            if (slot().index < TesseractMenu.CHANNEL_START) {
                super.extractWidgetRenderState(graphics);
                return;
            }
            extractSlotHighlight(graphics, SLOT_HIGHLIGHT_BACK_SPRITE);
            DummyChannelContainer.Entry entry = menu.projected().entry(slot().getContainerSlot());
            int x = getX() + 1;
            int y = getY() + 1;
            if (entry.kind() == DummyChannelContainer.Kind.FLUID) {
                var state = entry.fluid().getFluid().defaultFluidState();
                FluidModel model = minecraft.getModelManager().getFluidStateModelSet().get(state);
                TextureAtlasSprite sprite = model.stillMaterial().sprite();
                var tint = model.tintSource();
                int color = tint == null ? -1 : tint.color(state.createLegacyBlock()) | 0xFF000000;
                graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, 16, 16, color);
            } else if (entry.kind() != DummyChannelContainer.Kind.EMPTY) {
                graphics.item(entry.item(), x, y);
                graphics.itemDecorations(TesseractScreen.this.font, entry.item(), x, y);
            }
            if (entry.kind() != DummyChannelContainer.Kind.EMPTY) {
                drawAmount(graphics, formatAmount(entry.amount()), x, y);
            }
            extractSlotHighlight(graphics, SLOT_HIGHLIGHT_FRONT_SPRITE);
        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            if (slot().index < TesseractMenu.CHANNEL_START) {
                super.extractTooltipForNextRenderPass(graphics);
                return;
            }
            if (!menu.getCarried().isEmpty() || !(isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard())) return;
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

    private void drawAmount(GuiGraphicsExtractor graphics, String amount, int x, int y) {
        int textWidth = font.width(amount);
        float scale = Math.min(1.0F, 15.0F / textWidth);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + 15, y + 15);
        pose.scale(scale, scale);
        graphics.text(font, amount, -textWidth, -font.lineHeight, 0xFFFFFFFF, true);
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
        return PortableLayout.translate(
                new ScreenRectangle(7, layout.gridY(17), 205, (menu.isCraftingMode() ? 7 : 9) * PITCH), leftPos, topPos);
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

    private static String formatAmount(long value) {
        if (value < 1_000) return Long.toString(value);
        if (value == Long.MAX_VALUE) return "MAX";
        String[] suffixes = {"K", "M", "G", "T", "P", "E"};
        double scaled = value;
        int suffix = -1;
        while (scaled >= 1_000 && suffix + 1 < suffixes.length) {
            scaled /= 1_000;
            suffix++;
        }
        return (scaled >= 100 ? String.format(Locale.ROOT, "%.0f", scaled)
                : String.format(Locale.ROOT, "%.1f", scaled)) + suffixes[suffix];
    }

    private final class LegacyButton extends ImageButton {
        private final IntSupplier textureX;
        private final IntSupplier textureY;

        private LegacyButton(int x, int y, int width, int height, IntSupplier textureX,
                             IntSupplier textureY, Runnable action) {
            super(x, y, width, height, legacySprites, ignored -> action.run());
            this.textureX = textureX;
            this.textureY = textureY;
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics) {
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, getX(), getY(), textureX.getAsInt(),
                    textureY.getAsInt(), width, height, TEXTURE_SIZE, TEXTURE_SIZE);
        }
    }
}
