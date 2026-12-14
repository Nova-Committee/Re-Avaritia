package committee.nova.mods.avaritia.client.screen;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.GuiPipeline;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.client.screen.component.ScreenGuiScale;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.common.menu.ChestLockData;
import committee.nova.mods.avaritia.common.menu.InfinityChestMenu;
import committee.nova.mods.avaritia.common.net.chest.C2SInfinityChestFilterPack;
import committee.nova.mods.avaritia.core.chest.InfinityChestContainer;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_THUMB_HEIGHT;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_THUMB_U;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_PRESSED_THUMB_U;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_THUMB_V;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.LOCK_BUTTON_X;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.LOCK_BUTTON_Y;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.LOCK_TEXTURE_Y;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_HEIGHT;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_WIDTH;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_X;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SCROLLBAR_Y;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SEARCH_HEIGHT;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SEARCH_WIDTH;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SEARCH_X;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SEARCH_Y;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SORT_BUTTON_HEIGHT;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SORT_BUTTON_WIDTH;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SORT_BUTTON_X;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SORT_BUTTON_Y;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.SORT_TEXTURE_Y;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.STORAGE_HEIGHT;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.TITLE_X;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.TITLE_Y;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.lockTextureX;
import static committee.nova.mods.avaritia.client.screen.InfinityChestScreenLayout.sortTextureX;

/**
 * 无尽箱界面（15×9 虚拟库存）。
 * <p>26.3 Fabric：假槽位交互（左/右键、Shift、拖拽、Q 丢弃、中键克隆）全部由
 * {@code InfinityChestMenu#clicked} 内部处理并发包，屏幕层只负责布局、搜索、滚动与锁/排序按钮。</p>
 */
public class InfinityChestScreen extends AbstractContainerScreen<InfinityChestMenu> {
    private static final Identifier TEXTURE = Const.rl("textures/gui/chest/infinity_chest1.png");
    private static final int TEXTURE_SIZE = 550;
    private static final int LABEL_COLOR = 0xFF404040;
    private static final int SCREEN_MARGIN = 4;

    private final ScreenGuiScale guiScale = new ScreenGuiScale();
    private EditBox searchBox;
    private final WidgetSprites legacyButtonSprites = new WidgetSprites(TEXTURE, TEXTURE);
    private boolean draggingScrollbar;

    public InfinityChestScreen(InfinityChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 302, 268);
        titleLabelX = TITLE_X;
        titleLabelY = TITLE_Y;
        inventoryLabelX = 62;
        inventoryLabelY = 180;
    }

    @Override
    protected void init() {
        if (guiScale.resizeToFit(minecraft, width, height, imageWidth, imageHeight, SCREEN_MARGIN)) {
            return;
        }
        super.init();
        if (menu.subscribeToLock()) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChestLockData.SUBSCRIBE);
        }
        Component searchTitle = Component.translatable("gui.avaritia.search");
        searchBox = new EditBox(font, leftPos + SEARCH_X, topPos + SEARCH_Y, SEARCH_WIDTH, SEARCH_HEIGHT, searchTitle);
        searchBox.setMaxLength(64);
        searchBox.setBordered(false);
        searchBox.setHint(searchTitle);
        searchBox.setValue(menu.filter);
        searchBox.setResponder(value -> {
            menu.filter = value;
            menu.chestContainer.refreshContainer(true);
            NetworkHandler.CHANNEL.sendToServer(new C2SInfinityChestFilterPack(menu.containerId, value));
        });
        addRenderableWidget(UiInspector.name(searchBox, "chest.search"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F,
                imageWidth, STORAGE_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, leftPos, topPos + STORAGE_HEIGHT,
                0.0F, STORAGE_HEIGHT,
                imageWidth, imageHeight - STORAGE_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        // The handle covers the track and must extract after its background.
        graphics.nextStratum();
        drawScrollbar(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        graphics.text(font, title, titleLabelX, titleLabelY, LABEL_COLOR, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR, false);
    }

    @Override
    protected void updateSlotWidgets() {
        // The slot group spans both inventories and wins the first hit even in the gap beside the backpack.
        addRenderableWidget(UiInspector.name(
                new LegacyLockButton(leftPos + LOCK_BUTTON_X, topPos + LOCK_BUTTON_Y), "chest.lock"));
        addRenderableWidget(UiInspector.name(
                new LegacySortButton(leftPos + SORT_BUTTON_X, topPos + SORT_BUTTON_Y), "chest.sort"));

        List<SlotWidget> widgets = new ArrayList<>(menu.slots.size());
        for (Slot slot : menu.slots) {
            widgets.add(slot.container == menu.chestContainer ? new ChestSlot(slot)
                    : new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, SlotWidget.defaultTooltip(minecraft)));
        }
        setSlotWidgets(widgets);
    }

    private Tooltip chestTooltip(Slot slot, ItemStack stack) {
        List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, stack));
        int index = slot.getContainerSlot();
        if (menu.getCarried().isEmpty() && index < menu.chestContainer.viewingObject.size()) {
            String key = menu.chestContainer.viewingObject.get(index);
            lines.add(Component.literal(InfinityChestContainer.formatExactAmount(menu.chest.getRealItemAmount(key))));
        }
        return Tooltip.createForItem(lines, stack);
    }

    private final class ChestSlot extends SlotWidget {
        ChestSlot(Slot slot) {
            super(slot, InfinityChestScreen.this.minecraft, imageWidth, leftPos, topPos, InfinityChestScreen.this::chestTooltip);
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            // The fake slot supplies a single item. Vanilla draws its icon and decorations once.
            super.extractWidgetRenderState(graphics);
            int index = slot().getContainerSlot();
            if (index >= menu.chestContainer.formatCount.size() || !slot().hasItem()) return;
            String count = menu.chestContainer.formatCount.get(index);
            var font = InfinityChestScreen.this.font;
            int width = font.width(count);
            float scale = Math.min(1.0F, 16.0F / width);
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(getX() + 17, getY() + 17);
            pose.scale(scale, scale);
            graphics.text(font, count, -width, -font.lineHeight, 0xFFFFFFFF, true);
            pose.popMatrix();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (searchBox != null && searchBox.isMouseOver(event.x(), event.y())) {
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                searchBox.setValue("");
                setFocused(searchBox);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (searchBox != null && getFocused() == searchBox) {
            setFocused(null);
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && insideScrollbar(event.x(), event.y()) && canScroll()) {
            draggingScrollbar = true;
            updateScrollFromMouse(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingScrollbar) {
            updateScrollFromMouse(event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingScrollbar = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= leftPos + 8 && mouseX < leftPos + SCROLLBAR_X + SCROLLBAR_WIDTH
                && mouseY >= topPos + SCROLLBAR_Y && mouseY < topPos + SCROLLBAR_Y + SCROLLBAR_HEIGHT
                && canScroll()) {
            menu.chestContainer.onMouseScrolled(scrollY > 0);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (searchBox != null && searchBox.isFocused() && !event.isEscape()
                && minecraft.options.keyInventory.matches(event)) {
            // Printable input still arrives through charTyped.
            searchBox.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        NetworkHandler.CHANNEL.sendToServer(new C2SInfinityChestFilterPack(menu.containerId, menu.filter));
        super.onClose();
    }

    @Override
    public void removed() {
        super.removed();
        guiScale.restore(minecraft);
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics) {
        int x = leftPos + SCROLLBAR_X;
        int y = topPos + SCROLLBAR_Y;
        int thumbY = y + (int) Math.round(menu.chestContainer.getScrollOn() * (SCROLLBAR_HEIGHT - SCROLLBAR_THUMB_HEIGHT));
        int thumbU = draggingScrollbar ? SCROLLBAR_PRESSED_THUMB_U : SCROLLBAR_THUMB_U;
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, x, thumbY,
                thumbU, SCROLLBAR_THUMB_V, SCROLLBAR_WIDTH, SCROLLBAR_THUMB_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        UiInspector.region("chest.scrollbar", x, y, SCROLLBAR_WIDTH, SCROLLBAR_HEIGHT, null, canScroll());
    }

    private boolean canScroll() {
        return menu.chestContainer.sortedObject.size() > InfinityChestContainer.SIZE;
    }

    private void updateScrollFromMouse(double mouseY) {
        double value = (mouseY - topPos - SCROLLBAR_Y - SCROLLBAR_THUMB_HEIGHT / 2.0D)
                / (SCROLLBAR_HEIGHT - SCROLLBAR_THUMB_HEIGHT);
        menu.chestContainer.onScrollTo(Math.clamp(value, 0.0D, 1.0D));
    }

    private boolean insideScrollbar(double mouseX, double mouseY) {
        return mouseX >= leftPos + SCROLLBAR_X && mouseX < leftPos + SCROLLBAR_X + SCROLLBAR_WIDTH
                && mouseY >= topPos + SCROLLBAR_Y && mouseY < topPos + SCROLLBAR_Y + SCROLLBAR_HEIGHT;
    }

    private void toggleLock() {
        if (minecraft == null || minecraft.player == null || !menu.owner.equals(minecraft.player.getUUID())) {
            return;
        }
        menu.locked = !menu.locked;
        searchBox.setFocused(false);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
    }

    private String ownerDisplayName() {
        if (minecraft != null && minecraft.player != null && menu.owner.equals(minecraft.player.getUUID())) {
            return minecraft.player.getGameProfile().name();
        }
        return menu.owner.toString();
    }

    private void cycleSort() {
        if (isShiftDown()) {
            menu.reverseSort();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 2);
        } else {
            menu.nextSort();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1);
        }
    }

    private boolean isShiftDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }

    private final class LegacyLockButton extends ImageButton {
        private LegacyLockButton(int x, int y) {
            super(x, y, SORT_BUTTON_WIDTH, SORT_BUTTON_HEIGHT, legacyButtonSprites,
                    ignored -> toggleLock());
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
            float partialTick = graphics.partialTicks();
            int textureY = LOCK_TEXTURE_Y + (isHovered() ? SORT_BUTTON_HEIGHT : 0);
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, getX(), getY(),
                    lockTextureX(menu.locked), textureY,
                    width, height, TEXTURE_SIZE, TEXTURE_SIZE);
            setTooltip(Tooltip.create(menu.locked
                    ? Component.translatable("gui.avaritia.owner", "§c" + ownerDisplayName())
                    : Component.translatable("gui.avaritia.public")));
        }
    }

    private final class LegacySortButton extends ImageButton {
        private LegacySortButton(int x, int y) {
            super(x, y, SORT_BUTTON_WIDTH, SORT_BUTTON_HEIGHT, legacyButtonSprites,
                    ignored -> cycleSort());
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
            float partialTick = graphics.partialTicks();
            int textureY = SORT_TEXTURE_Y + (isHovered() ? SORT_BUTTON_HEIGHT : 0);
            graphics.blit(GuiPipeline.TEXTURED, TEXTURE, getX(), getY(),
                    sortTextureX(menu.sortType), textureY,
                    width, height, TEXTURE_SIZE, TEXTURE_SIZE);
        }
    }
}
