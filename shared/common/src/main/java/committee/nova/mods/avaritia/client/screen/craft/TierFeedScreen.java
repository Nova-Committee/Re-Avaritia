package committee.nova.mods.avaritia.client.screen.craft;

import com.mojang.blaze3d.platform.InputConstants;
import committee.nova.mods.avaritia.api.client.screen.component.PortableUi;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import net.minecraft.client.Minecraft;
//? if >=26.1.2 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.11 {
/*import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

import static committee.nova.mods.avaritia.client.screen.craft.TierFeedAction.*;
import static committee.nova.mods.avaritia.client.screen.craft.TierFeedInput.Bar;
import static committee.nova.mods.avaritia.client.screen.craft.TierFeedInput.Grid;

/** Keep the player's existing menu, but give neither vanilla nor recipe viewers hidden slots to act on. */
final class TierFeedScreen extends Screen {
    private final AbstractTierCraftScreen table;
    private final TierCraftMenu menu;
    private final TierFeedInput input;
    private final EnumMap<TierFeedAction, Button> buttons = new EnumMap<>(TierFeedAction.class);
    private TierFeedLayout layout;
    private Grid grid;
    private boolean keyboardCell;
    private int lastMouseX, lastMouseY;
    private Pattern confirming;
    private boolean changed;

    TierFeedScreen(AbstractTierCraftScreen table) {
        super(text("title"));
        this.table = table;
        this.menu = table.getMenu();
        this.input = table.feedInput;
    }

    static Component text(String key, Object... args) {
        return Component.translatable("gui.avaritia.tier_feed." + key, args);
    }

    private static boolean showing(Minecraft client, Screen screen) {
        //? if >=26.3 {
        /*return client.gui.screen() == screen;
        *///?} else {
        return client.screen == screen;
        //?}
    }

    static void switchView(Minecraft client, Screen from, Screen to) {
        if (!showing(client, from)) return;
        //? if >=26.3 {
        /*client.gui.setScreen(to);
        *///?} else {
        client.setScreen(to);
        //?}
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        layout = TierFeedLayout.centered(width, height, menu.feedSlots(), input.bar());
        grid = null;
        buttons.clear();
        for (TierFeedAction action : input.bar().actions) {
            var area = layout.control(action);
            var label = switch (action) {
                case BACK, MORE, MINUS_ONE, PLUS_ONE, TOGGLE, CONFIRM -> Component.empty();
                case CLOSE -> Component.literal("×");
                default -> text(action.label);
            };
            var button = PortableUi.button(area.left(), area.top(), area.width(), area.height(), label, b -> perform(action));
            switch (action) {
                case BACK -> button.setTooltip(Tooltip.create(text(input.pending() == null ? "back" : "cancel")));
                case MORE, MINUS_ONE, PLUS_ONE, CLOSE -> button.setTooltip(Tooltip.create(text(action.label)));
                case ALL_ONE, CLEAR -> button.setTooltip(Tooltip.create(text(action.label + ".hint")));
                default -> { }
            }
            buttons.put(action, addRenderableWidget(UiInspector.name(button, "tier.feed." + action.name().toLowerCase(Locale.ROOT))));
        }
        syncControls();
        if (input.pending() != null) setInitialFocus(buttons.get(CANCEL));
    }

    // Change the live widget list only after the native button has finished assigning focus.
    private void finishInput() {
        if (showing(minecraft, this) && layout.bar() != input.bar()) {
            setFocused(null);
            clearWidgets();
            init();
        }
    }

    private boolean currentMenu() {
        var player = minecraft.player;
        return player != null && player.containerMenu == menu && player.isAlive() && !player.isRemoved() && menu.stillValid(player);
    }

    private ItemStack sample(int i) {
        return menu.getSlot(i + 1).getItem(); // menu slot zero is the crafting result
    }

    private Grid readGrid() {
        boolean materials = false, configured = false;
        for (int i = 0; i < menu.feedSlots() && !(materials && configured); i++) {
            materials |= !sample(i).isEmpty();
            if (!configured) configured = menu.feedLimit(i) != -1 || !menu.feedFilter(i).isEmpty();
        }
        return new Grid(materials, configured, menu.isFeedEnabled());
    }

    // Only compare identities and limits used by the action. A changing stack count is immaterial.
    private record Cell(Item filter, int limit, Item material) { }
    private record Pattern(boolean enabled, List<Cell> cells) { }

    private Pattern snapshot() {
        var cells = new ArrayList<Cell>(menu.feedSlots());
        for (int i = 0; i < menu.feedSlots(); i++) {
            cells.add(new Cell(menu.feedFilter(i).getItem(), menu.feedLimit(i),
                    input.pending() == CLEAR ? null : sample(i).getItem()));
        }
        return new Pattern(menu.isFeedEnabled(), cells);
    }

    private boolean patternChanged() {
        if (confirming == null || confirming.enabled() != menu.isFeedEnabled()
                || confirming.cells().size() != menu.feedSlots()) return true;
        for (int i = 0; i < menu.feedSlots(); i++) {
            Cell cell = confirming.cells().get(i);
            if (cell.limit() != menu.feedLimit(i) || cell.filter() != menu.feedFilter(i).getItem()
                    || (cell.material() != null && cell.material() != sample(i).getItem())) return true;
        }
        return false;
    }

    private void syncControls() {
        var current = readGrid();
        boolean stale = input.pending() != null && (changed || patternChanged());
        if (current.equals(grid) && changed == stale) return;
        grid = current;
        changed = stale;
        buttons.forEach((action, button) -> {
            button.active = input.active(action, grid) && !(action == CONFIRM && changed);
            if (action == TOGGLE) {
                button.setMessage(text(grid.enabled() ? "on" : "off"));
                button.setTooltip(button.active ? Tooltip.create(text(grid.enabled() ? "disable" : "enable")) : null);
            } else if (action == APPLY || action == REMEMBER) {
                button.setTooltip(!grid.hasMaterials() ? Tooltip.create(text("empty"))
                        : action == REMEMBER ? Tooltip.create(text("remember.hint")) : null);
            } else if (action == CONFIRM) {
                button.setTooltip(Tooltip.create(text(changed ? "changed" : input.pending().label)));
            }
        });
    }

    @Override
    public void tick() {
        super.tick();
        if (!currentMenu() || !menu.isFeedUnlocked()) onClose();
        else syncControls();
    }

    @Override
    public void onClose() {
        if (!showing(minecraft, this)) return;
        if (input.selected() < 0) input.resetTools();
        if (currentMenu()) {
            switchView(minecraft, this, table);
        } else if (minecraft.player != null && minecraft.player.containerMenu == menu) {
            minecraft.player.closeContainer();
        } else {
            switchView(minecraft, this, null);
        }
    }

    private boolean shiftDown() {
        //? if >=1.21.11 {
        /*return minecraft.hasShiftDown();
        *///?} else {
        return Screen.hasShiftDown();
        //?}
    }

    private void perform(TierFeedAction action) {
        if (!showing(minecraft, this) || !currentMenu() || !menu.isFeedUnlocked() || minecraft.gameMode == null) return;
        syncControls();
        if (!buttons.containsKey(action) || !buttons.get(action).active) return;
        var request = input.request(action, grid);
        if (request == BACK) {
            onClose();
            return;
        }
        if (input.pending() != null) {
            confirming = snapshot();
            changed = false;
        }
        if (request != null) {
            request.send(input.selected(), grid.enabled(), shiftDown(),
                    id -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id));
        }
    }

    @Override
    //? if >=26.1.2 {
    /*protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
    *///?} else if 1.20.1 {
    /*public void renderBackground(GuiGraphics graphics) {
    *///?} else {
    protected void renderMenuBackground(GuiGraphics graphics) {
    //?}
        graphics.fill(0, 0, width, height, 0xA0000000);
        PortableUi.panel(graphics, layout.panel());
        UiInspector.region("tier.feed.panel", layout.panel(), null, false);
    }

    @Override
    //? if >=26.4 {
    /*public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        super.extractRenderState(graphics);
    *///?} else if >=26.1.2 {
    /*public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tick) {
        super.extractRenderState(graphics, mouseX, mouseY, tick);
    *///?} else {
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
        //? if 1.20.1 {
        /*renderBackground(graphics);
        *///?}
        super.render(graphics, mouseX, mouseY, tick);
    //?}
        drawTools(graphics);
        int selected = input.selected();
        int hovered = layout.indexAt(mouseX, mouseY);
        if (mouseX != lastMouseX || mouseY != lastMouseY) keyboardCell = false;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        boolean keyboard = keyboardCell && selected >= 0 && getFocused() == null;
        int hint = keyboard ? selected : hovered;
        boolean preview = !grid.configured() && grid.hasMaterials();
        UiInspector.region("tier.feed.grid", layout.grid(), null, input.pending() == null);
        Component tooltip = null;
        for (int i = 0; i < menu.feedSlots(); i++) {
            int x = layout.x(i), y = layout.y(i);
            PortableUi.slot(graphics, x, y);
            ItemStack stack = preview ? sample(i) : menu.feedFilter(i);
            int limit = menu.feedLimit(i);
            if (!stack.isEmpty()) {
                // Omit stack counts on previews and unlimited rules. Never draw the size of the real sample.
                //? if >=26.1.2 {
                /*graphics.item(stack, x + 1, y + 1);
                if (limit > 0) graphics.itemDecorations(font, stack, x + 1, y + 1, Integer.toString(limit));
                *///?} else {
                graphics.renderItem(stack, x + 1, y + 1);
                if (limit > 0) graphics.renderItemDecorations(font, stack, x + 1, y + 1, Integer.toString(limit));
                //?}
            } else if (limit > 0) {
                var count = Component.literal(Integer.toString(limit));
                PortableUi.text(graphics, font, count, x + (18 - font.width(count)) / 2, y + 5, 16, 0xFF101010);
            }
            if (limit == 0 || (preview && !stack.isEmpty()) || i == hovered) {
                //? if <1.21.11 {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 300);
                //?}
                if (preview && !stack.isEmpty()) graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x7CD7F0F1);
                if (limit == 0) {
                    if (!stack.isEmpty()) graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x86505050);
                    for (int k = 0; k < 4; k++) graphics.fill(x + 2, y + 2 + k, x + 6 - k, y + 3 + k, 0xFF64696E);
                }
                if (i == hovered && !keyboard && input.pending() == null) graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x44FFFFFF);
                //? if <1.21.11 {
                graphics.pose().popPose();
                //?}
            }
            if (i == hint && input.pending() == null) {
                Component state = limit == 0 ? text("block") : limit > 0 ? text("limit", limit)
                        : stack.isEmpty() ? text("free") : text(preview ? "preview" : "unlimited");
                tooltip = stack.isEmpty() ? state : stack.getHoverName().copy().append(" · ").append(state);
            }
        }
        if (selected >= 0) {
            int sx = layout.x(selected), sy = layout.y(selected);
            //? if >=26.1.2 {
            /*graphics.outline(sx - 1, sy - 1, 20, 20, 0xFF074950);
            graphics.outline(sx, sy, 18, 18, 0xFF6BFFEF);
            *///?} else {
            graphics.renderOutline(sx - 1, sy - 1, 20, 20, 0xFF074950);
            graphics.renderOutline(sx, sy, 18, 18, 0xFF6BFFEF);
            //?}
        }
        if (tooltip != null) {
            var lines = font.split(tooltip, Math.min(175, width / 2 - 18));
            int tx = keyboard ? layout.x(selected) + 9 : mouseX;
            int ty = keyboard ? layout.y(selected) + 9 : mouseY;
            //? if >=1.21.11 {
            /*graphics.setTooltipForNextFrame(font, lines, tx, ty);
            *///?} else {
            graphics.renderTooltip(font, lines, tx, ty);
            //?}
        }
    }

    // The arrow, ellipsis and +/- are native pixels so even narrow font packs retain their strokes.
    private void drawTools(
            //? if >=26.1.2 {
            /*GuiGraphicsExtractor graphics
            *///?} else {
            GuiGraphics graphics
            //?}
    ) {
        var panel = layout.panel();
        int titleWidth = Math.min(font.width(title), panel.width() - 88);
        PortableUi.text(graphics, font, title, panel.left() + (panel.width() - titleWidth) / 2,
                panel.top() + 11, titleWidth, PortableUi.TEXT);
        var back = layout.control(BACK);
        int x = back.left(), y = back.top();
        graphics.fill(x + 6, y + 8, x + 16, y + 10, 0xFFFFFFFF);
        for (int d = -4; d <= 4; d++) {
            int dx = x + 5 + Math.abs(d);
            graphics.fill(dx, y + 8 + d, dx + 2, y + 10 + d, 0xFFFFFFFF);
        }
        if (grid.enabled()) {
            var toggle = layout.control(TOGGLE);
            graphics.fill(toggle.left() + 5, toggle.top() + 14, toggle.right() - 5, toggle.top() + 16, 0xFF54F2CF);
        }
        if (layout.bar() == Bar.MAIN) {
            var more = layout.control(MORE);
            for (int d = 7; d <= 15; d += 4) {
                graphics.fill(more.left() + d, more.top() + 8, more.left() + d + 2, more.top() + 10, 0xFFFFFFFF);
            }
        } else if (layout.bar() == Bar.EDIT) {
            ScreenRectangle minus = layout.control(MINUS_ONE), plus = layout.control(PLUS_ONE);
            graphics.fill(minus.left() + 5, minus.top() + 8, minus.left() + 13, minus.top() + 10, 0xFFFFFFFF);
            graphics.fill(plus.left() + 5, plus.top() + 8, plus.left() + 13, plus.top() + 10, 0xFFFFFFFF);
            graphics.fill(plus.left() + 8, plus.top() + 5, plus.left() + 10, plus.top() + 13, 0xFFFFFFFF);
            int limit = menu.feedLimit(input.selected());
            var count = Component.literal(limit < 0 ? "∞" : Integer.toString(limit));
            var area = layout.quantity();
            PortableUi.text(graphics, font, count, area.left() + (area.width() - font.width(count)) / 2,
                    area.top() + 5, area.width(), PortableUi.TEXT);
        } else if (input.pending() != null) {
            var area = layout.question();
            Component question = text(changed ? "changed" : "confirm." + input.pending().label);
            int span = Math.min(area.width(), font.width(question));
            PortableUi.text(graphics, font, question, area.left() + (area.width() - span) / 2,
                    area.top() + 5, span, PortableUi.TEXT);
            var check = layout.control(CONFIRM);
            int color = buttons.get(CONFIRM).active ? 0xFFFFFFFF : 0xFF888888;
            for (int i = 0; i < 10; i++) {
                int cx = check.left() + 4 + i, cy = check.top() + 11 - Math.abs(3 - i);
                graphics.fill(cx, cy, cx + 2, cy + 2, color);
            }
        }
    }

    private boolean press(double x, double y, int button) {
        input.pagePress(button);
        keyboardCell = false;
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return true;
        int cell = layout.indexAt(x, y);
        if (cell < 0) return false;
        if (input.pending() == null) {
            input.select(input.selected() == cell ? -1 : cell);
            setFocused(null);
        }
        return true;
    }

    private boolean captureKey(int key) {
        boolean first = input.keyDown(key);
        if (key == InputConstants.KEY_TAB) {
            keyboardCell = false;
            return false;
        }
        if (TierFeedInput.activates(key)) return !first;
        int dx = 0, dy = 0;
        switch (key) {
            case InputConstants.KEY_ESCAPE -> {
                if (first && !input.dismiss()) onClose();
                return true;
            }
            case InputConstants.KEY_LEFT -> dx = -1;
            case InputConstants.KEY_RIGHT -> dx = 1;
            case InputConstants.KEY_UP -> dy = -1;
            case InputConstants.KEY_DOWN -> dy = 1;
            default -> { return true; }
        }
        if (input.pending() == null) {
            input.select(layout.move(input.selected(), dx, dy));
            keyboardCell = true;
            setFocused(null);
        }
        return true;
    }

    //? if >=1.21.11 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!press(event.x(), event.y(), event.button())) super.mouseClicked(event, doubleClick);
        finishInput();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        input.release(event.button());
        super.mouseReleased(event);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) { return true; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!captureKey(event.key())) super.keyPressed(event);
        finishInput();
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        input.keyUp(event.key());
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) { return true; }
    *///?} else {
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (!press(x, y, button)) super.mouseClicked(x, y, button);
        finishInput();
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        input.release(button);
        super.mouseReleased(x, y, button);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) { return true; }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!captureKey(key)) super.keyPressed(key, scanCode, modifiers);
        finishInput();
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        input.keyUp(key);
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) { return true; }
    //?}

    @Override
    //? if 1.20.1 {
    /*public boolean mouseScrolled(double x, double y, double delta) { return true; }
    *///?} else {
    public boolean mouseScrolled(double x, double y, double dx, double dy) { return true; }
    //?}
}
