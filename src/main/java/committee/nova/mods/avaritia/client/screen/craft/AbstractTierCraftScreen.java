package committee.nova.mods.avaritia.client.screen.craft;

import com.mojang.blaze3d.platform.InputConstants;
import committee.nova.mods.avaritia.api.client.screen.BaseContainerScreen;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
//? if >=1.21.11 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

abstract class AbstractTierCraftScreen extends BaseContainerScreen<TierCraftMenu> {
    final TierFeedInput feedInput = new TierFeedInput();
    private TierFeedTab feedTab;
    int selectedFeedCell;

    protected AbstractTierCraftScreen(TierCraftMenu menu, Inventory inventory, Component title,
                                      //? if >=1.21.11 {
                                      /*Identifier texture,
                                      *///?} else {
                                      ResourceLocation texture,
                                      //?}
                                      int width, int height) {
        super(menu, inventory, title, texture, width, height);
    }

    protected AbstractTierCraftScreen(TierCraftMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, null, ExtremeCraftLayout.FULL.width, ExtremeCraftLayout.FULL.height, 512, 512);
    }

    @Override
    protected void init() {
        super.init();
        feedTab = null;
        syncTab();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        syncTab();
    }

    private void syncTab() {
        if (!menu.isFeedUnlocked()) {
            if (feedTab != null) {
                if (getFocused() == feedTab) setFocused(null);
                removeWidget(feedTab);
                feedTab = null;
                selectedFeedCell = 0;
            }
            return;
        }
        if (feedTab == null) {
            var area = TierFeedLayout.tab(leftPos, topPos, imageWidth);
            feedTab = addRenderableWidget(UiInspector.name(new TierFeedTab(area, b -> openFeed()), "tier.feed.tab"));
        }
        feedTab.update(menu.isFeedEnabled());
    }

    private void openFeed() {
        if (feedInput.canOpen() && menu.isFeedUnlocked() && minecraft.player != null
                && minecraft.player.containerMenu == menu && menu.stillValid(minecraft.player)) {
            TierFeedScreen.switchView(minecraft, this, new TierFeedScreen(this));
        }
    }

    private boolean overTab(double x, double y) {
        return feedTab != null && feedTab.isMouseOver(x, y);
    }

    private boolean tabKey(int key) {
        return feedInput.tableKey(key, feedTab != null && getFocused() == feedTab, this::openFeed);
    }

    // Keep tab gestures out of the container, even when carrying a stack or using
    // a secondary button. A release from the settings page can arrive after Back.
    //? if >=1.21.11 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!feedInput.tablePress(event.button(), overTab(event.x(), event.y()))) return super.mouseClicked(event, doubleClick);
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) feedTab.mouseClicked(event, doubleClick);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return feedInput.owns(event.button()) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return feedInput.release(event.button()) || super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return tabKey(event.key()) || super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        return feedInput.keyUp(event.key()) || super.keyReleased(event);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (!feedInput.tablePress(button, overTab(x, y))) return super.mouseClicked(x, y, button);
        if (button == InputConstants.MOUSE_BUTTON_LEFT) feedTab.mouseClicked(x, y, button);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return feedInput.owns(button) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return feedInput.release(button) || super.mouseReleased(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return tabKey(key) || super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        return feedInput.keyUp(key) || super.keyReleased(key, scanCode, modifiers);
    }
    //?}

    //? if >=26.4 {
    /*@Override
    protected boolean hasClickedOutside(double x, double y) {
        return !overTab(x, y) && super.hasClickedOutside(x, y);
    }
    *///?} else if >=1.21.11 {
    /*@Override
    protected boolean hasClickedOutside(double x, double y, int left, int top) {
        return !overTab(x, y) && super.hasClickedOutside(x, y, left, top);
    }
    *///?} else {
    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return !overTab(x, y) && super.hasClickedOutside(x, y, left, top, button);
    }
    //?}
}
