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
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.11 {
/*import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

import static committee.nova.mods.avaritia.client.screen.craft.TierFeedLayout.*;

/** Keep the player's existing menu, but give neither vanilla nor recipe viewers any hidden slots to act on. */
final class TierFeedScreen extends Screen {
    private final AbstractTierCraftScreen table;
    private final TierCraftMenu menu;
    private final TierFeedInput input;
    private TierFeedLayout layout;
    private Button toggle;
    private boolean shownEnabled;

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
        layout = TierFeedLayout.centered(width, height, menu.feedSlots());
        shownEnabled = menu.isFeedEnabled();
        for (TierFeedAction action : TierFeedAction.values()) {
            var area = layout.control(action);
            var label = switch (action) {
                case TOGGLE -> text(shownEnabled ? "on" : "off");
                case MINUS_EIGHT, MINUS_ONE, PLUS_ONE, PLUS_EIGHT -> Component.literal(action.label);
                default -> text(action.label);
            };
            var button = PortableUi.button(area.left(), area.top(), area.width(), area.height(), label, b -> perform(action));
            switch (action) {
                case TOGGLE, REMEMBER, ALL_ONE, CLEAR, FREE, BLOCK, ONE -> button.setTooltip(Tooltip.create(text(action.label + ".hint")));
                default -> { }
            }
            if (action == TierFeedAction.TOGGLE) toggle = button;
            addRenderableWidget(UiInspector.name(button, "tier.feed." + action.name().toLowerCase(Locale.ROOT)));
        }
    }

    private boolean currentMenu() {
        var player = minecraft.player;
        return player != null && player.containerMenu == menu && player.isAlive() && !player.isRemoved() && menu.stillValid(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!currentMenu() || !menu.isFeedUnlocked()) {
            onClose();
            return;
        }
        if (shownEnabled != menu.isFeedEnabled()) {
            shownEnabled = menu.isFeedEnabled();
            toggle.setMessage(text(shownEnabled ? "on" : "off"));
        }
    }

    @Override
    public void onClose() {
        if (!showing(minecraft, this)) return;
        if (currentMenu()) {
            switchView(minecraft, this, table);
        } else if (minecraft.player != null && minecraft.player.containerMenu == menu) {
            minecraft.player.closeContainer();
        } else {
            switchView(minecraft, this, null);
        }
    }

    private void perform(TierFeedAction action) {
        if (action == TierFeedAction.BACK) {
            onClose();
            return;
        }
        if (!showing(minecraft, this) || !currentMenu() || !menu.isFeedUnlocked() || minecraft.gameMode == null) return;
        action.send(table.selectedFeedCell, shownEnabled, id -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id));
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
        int left = layout.panel().left(), top = layout.panel().top();
        int selected = table.selectedFeedCell;
        int hovered = layout.indexAt(mouseX, mouseY);
        PortableUi.header(graphics, font, title, left, top + 3, 178);
        PortableUi.text(graphics, font, text("select"), left + 8, top + 193, 162, PortableUi.MUTED);
        graphics.fill(left + 173, top + 8, left + 174, top + 202, 0xFF8B8B8B);
        graphics.fill(left + 174, top + 8, left + 175, top + 202, 0xFFFFFFFF);
        UiInspector.region("tier.feed.grid", layout.grid(), null, true);
        Component hoveredName = null;
        Component selectedName = null;
        for (int i = 0; i < menu.feedSlots(); i++) {
            int x = layout.x(i), y = layout.y(i);
            PortableUi.slot(graphics, x, y);
            ItemStack filter = menu.feedFilter(i);
            int limit = menu.feedLimit(i);
            String mark = limit == 0 ? "X" : limit < 0 ? "-" : Integer.toString(limit);
            if (filter.isEmpty()) {
                int color = limit == 0 ? 0xFF610B0B : limit < 0 ? 0xFF464646 : 0xFF101010;
                PortableUi.text(graphics, font, Component.literal(mark), x + (CELL - font.width(mark)) / 2, y + 5, 16, color);
            } else {
                // Show the rule as the count overlay, never the size of the remembered sample.
                //? if >=26.1.2 {
                /*graphics.item(filter, x + 1, y + 1);
                graphics.itemDecorations(font, filter, x + 1, y + 1, mark);
                *///?} else {
                graphics.renderItem(filter, x + 1, y + 1);
                graphics.renderItemDecorations(font, filter, x + 1, y + 1, mark);
                //?}
                if (i == hovered) hoveredName = filter.getHoverName();
                if (i == selected) selectedName = filter.getHoverName();
            }
            if (limit == 0) graphics.fill(x + 1, y + 1, x + 17, y + 3, 0xFF9A2121);
            if (i == hovered) graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x44FFFFFF);
        }
        int sx = layout.x(selected), sy = layout.y(selected);
        //? if >=26.1.2 {
        /*graphics.outline(sx - 1, sy - 1, 20, 20, 0xFF074950);
        graphics.outline(sx, sy, 18, 18, 0xFF6BFFEF);
        *///?} else {
        graphics.renderOutline(sx - 1, sy - 1, 20, 20, 0xFF074950);
        graphics.renderOutline(sx, sy, 18, 18, 0xFF6BFFEF);
        //?}
        int tx = left + TOOLS;
        var position = text("position", selected / layout.side() + 1, selected % layout.side() + 1);
        PortableUi.text(graphics, font, position, tx, top + 95, TOOL_WIDTH, 0xFF064A50);
        var item = selectedName == null ? text("any") : selectedName;
        PortableUi.text(graphics, font, item, tx, top + 107, TOOL_WIDTH, PortableUi.TEXT);
        int limit = menu.feedLimit(selected);
        Component rule = limit == 0 ? text("blocked") : limit < 0 ? text("unlimited") : text("limit", limit);
        PortableUi.text(graphics, font, rule, tx, top + 119, TOOL_WIDTH, limit == 0 ? PortableUi.DANGER : PortableUi.MUTED);
        if (mouseX >= tx && mouseX < tx + TOOL_WIDTH && mouseY >= top + 106 && mouseY < top + 117
                && font.width(item) > TOOL_WIDTH) hoveredName = item;
        if (hoveredName != null) {
            var lines = font.split(hoveredName, Math.min(175, width / 2 - 18));
            //? if >=1.21.11 {
            /*graphics.setTooltipForNextFrame(font, lines, mouseX, mouseY);
            *///?} else {
            graphics.renderTooltip(font, lines, mouseX, mouseY);
            //?}
        }
    }

    private boolean press(double x, double y, int button) {
        input.pagePress(button);
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return true;
        int cell = layout.indexAt(x, y);
        if (cell < 0) return false;
        table.selectedFeedCell = cell;
        setFocused(null);
        return true;
    }

    private boolean captureKey(int key) {
        boolean first = input.keyDown(key);
        if (key == InputConstants.KEY_TAB) return false;
        if (TierFeedInput.activates(key)) return !first;
        int selected = table.selectedFeedCell;
        switch (key) {
            case InputConstants.KEY_ESCAPE -> { if (first) onClose(); }
            case InputConstants.KEY_LEFT -> table.selectedFeedCell = layout.move(selected, -1, 0);
            case InputConstants.KEY_RIGHT -> table.selectedFeedCell = layout.move(selected, 1, 0);
            case InputConstants.KEY_UP -> table.selectedFeedCell = layout.move(selected, 0, -1);
            case InputConstants.KEY_DOWN -> table.selectedFeedCell = layout.move(selected, 0, 1);
            default -> { }
        }
        return true;
    }

    //? if >=1.21.11 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!press(event.x(), event.y(), event.button())) super.mouseClicked(event, doubleClick);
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
