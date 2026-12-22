package committee.nova.mods.avaritia.client.screen;

import committee.nova.mods.avaritia.common.net.ItemFilterTags;
import committee.nova.mods.avaritia.common.net.ToolFilterStorage;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import committee.nova.mods.avaritia.api.client.screen.component.PortableItemGrid;
import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import committee.nova.mods.avaritia.api.client.screen.component.PortableUi;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.client.AvaritiaClient;
import committee.nova.mods.avaritia.common.net.C2SItemFilterPacket;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
//? if 1.21.11 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Held IFilterItem registry-keyed filter list with a shared 9×5 item grid. */
public class ItemFilterScreen extends Screen {
    private static final int COLUMNS = 9;
    private static final int ROWS = 5;
    private static final int GRID_WIDTH = COLUMNS * 19 + 12;
    private static final int GRID_HEIGHT = ROWS * 19 + 3;
    private static final int MARGIN = 8;
    private static final int HEADER_H = 20;
    private static final int FOOTER_H = 24;
    private static final int BUTTON_H = 20;
    private static final int GAP = 8;

    private final List<ItemStack> itemList = new ArrayList<>();
    private ItemStack selectedItem = ItemStack.EMPTY;
    private ScreenRectangle panel = ScreenRectangle.empty();
    private PortableItemGrid itemGrid;
    private final Item toolItem;
    private final int toolSlot;
    private boolean whitelist;

    public ItemFilterScreen() {
        super(Component.translatable("gui.avaritia.tool_filter.title"));
        var player = Minecraft.getInstance().player;
        this.toolItem = player == null ? Items.AIR : player.getMainHandItem().getItem();
        this.toolSlot = player == null ? -1 : player.getInventory().getSelectedSlot();
        this.loadFilters();
    }

    @Override
    protected void init() {
        int previousScroll = this.itemGrid == null ? 0 : this.itemGrid.getScrollOffset();
        ItemStack previousSelected = this.selectedItem;
        this.panel = PortableLayout.centered(this.width, this.height,
                MARGIN + GRID_WIDTH + MARGIN,
                HEADER_H + 4 + GRID_HEIGHT + GAP + FOOTER_H,
                MARGIN);
        int innerX = this.panel.left() + MARGIN;
        int innerW = Math.max(0, this.panel.width() - MARGIN * 2);
        int gridY = this.panel.top() + HEADER_H + 4;
        int footerY = this.panel.bottom() - FOOTER_H;
        int buttonWidth = Math.max(0, (innerW - 2 * GAP) / 3);

        this.itemGrid = this.addRenderableWidget(UiInspector.name(
                new PortableItemGrid(this.minecraft, innerX, gridY, COLUMNS, ROWS, "filter", this::selectItem),
                "filter.grid"));
        this.itemGrid.setTooltipProvider(this::itemTooltip);
        this.itemGrid.setItems(this.itemList);
        this.itemGrid.setScrollOffset(previousScroll);
        this.itemGrid.setSelected(previousSelected);

        this.addRenderableWidget(UiInspector.name(PortableUi.button(
                innerX, footerY, buttonWidth, BUTTON_H,
                Component.translatable("gui.avaritia.tool_filter.remove"), button -> this.removeSelected()),
                "filter.remove"));
        this.addRenderableWidget(UiInspector.name(PortableUi.button(
                innerX + innerW - buttonWidth, footerY, buttonWidth, BUTTON_H,
                Component.translatable("gui.avaritia.tool_filter.add"), button -> this.openSelector()),
                "filter.add"));
        Button mode = UiInspector.name(PortableUi.button(
                innerX + (innerW - buttonWidth) / 2, footerY, buttonWidth, BUTTON_H,
                this.modeLabel(), button -> {
                    sendFilterUpdate(ItemStack.EMPTY, this.whitelist ? ItemFilterTags.BLACKLIST : ItemFilterTags.WHITELIST);
                    button.setMessage(this.modeLabel());
                    button.setTooltip(this.modeTooltip());
                }), "filter.mode");
        mode.setTooltip(this.modeTooltip());
        this.addRenderableWidget(mode);
    }

    @Override
    //? if 26.4 {
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        extractTransparentBackground(graphics);
    //?} else if >=26.1.2 {
    /*public void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        extractTransparentBackground(graphics);
    *///?} else {
    /*public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
    *///?}
        if (this.panel.width() > 0 && this.panel.height() > 0) {
            PortableUi.panel(graphics, this.panel);
            PortableUi.header(graphics, this.font, this.title, this.panel.left(), this.panel.top(), this.panel.width());
            UiInspector.region("filter.panel", this.panel, null, false);
        }
    }

    @Override
    //? if 26.4 {
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);
    //?} else if >=26.1.2 {
    /*public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    *///?} else {
    /*public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    *///?}
        if (this.itemGrid != null) {
            this.itemGrid.renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = super.mouseReleased(event);
        if (itemGrid != null) {
            itemGrid.cancelInteraction();
        }
        return handled;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (AvaritiaClient.FILTER_KEY.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void openSelector() {
        //? if >=26.3 {
        Minecraft.getInstance().gui.setScreen(new ItemSelectScreen(this, this::addItem, Items.DIRT.getDefaultInstance()));
        //?} else {
        /*Minecraft.getInstance().setScreen(new ItemSelectScreen(this, this::addItem, Items.DIRT.getDefaultInstance()));
        *///?}
    }

    private void addItem(ItemStack input) {
        sendFilterUpdate(input, ItemFilterTags.ADD);
    }

    private void selectItem(ItemStack stack) {
        this.selectedItem = stack;
    }

    private void removeSelected() {
        if (this.selectedItem.isEmpty()) {
            return;
        }
        sendFilterUpdate(this.selectedItem, ItemFilterTags.REMOVE);
        this.selectedItem = ItemStack.EMPTY;
        if (this.itemGrid != null) {
            this.itemGrid.setSelected(ItemStack.EMPTY);
        }
    }

    private Component modeLabel() {
        return Component.translatable(this.whitelist ? "gui.avaritia.tool_filter.whitelist" : "gui.avaritia.tool_filter.blacklist");
    }

    private Tooltip modeTooltip() {
        return Tooltip.create(Component.translatable(this.whitelist
                ? "gui.avaritia.tool_filter.whitelist.tooltip" : "gui.avaritia.tool_filter.blacklist.tooltip"));
    }

    private void sendFilterUpdate(ItemStack stack, int action) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getInventory().getSelectedSlot() != this.toolSlot || !player.getMainHandItem().is(this.toolItem)) {
            return;
        }
        ItemStack filter = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        NetworkHandler.sendToServer(new C2SItemFilterPacket(filter, action));
        ToolFilterStorage.apply(player.getMainHandItem(), filter, action);
        loadFilters();
        if (this.itemGrid != null) {
            this.itemGrid.setItems(this.itemList);
        }
    }

    private void loadFilters() {
        this.itemList.clear();
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        CompoundTag filters = ToolFilterStorage.read(player.getMainHandItem());
        this.whitelist = ItemFilterTags.isWhitelist(filters);
        filters.keySet().stream().filter(ItemFilterTags::isItemKey).sorted().forEach(key -> {
            Identifier id = Identifier.tryParse(key);
            if (id == null) {
                return;
            }
            Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                CompoundTag data = filters.getCompoundOrEmpty(key);
                if (!data.isEmpty()) {
                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
                }
                this.itemList.add(stack);
            }
        });
    }

    private List<Component> itemTooltip(ItemStack stack) {
        Minecraft minecraft = this.minecraft;
        if (minecraft == null || stack.isEmpty()) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, stack));
        int insert = Math.min(1, lines.size());
        //? if 1.21.11 {
        /*stack.getItemHolder().tags()
        *///?} else {
        stack.typeHolder().tags()
        //?}
                .sorted(Comparator.comparing(tag -> tag.location().toString()))
                .forEach(tag -> lines.add(insert, Component.literal("#" + tag.location()).withStyle(ChatFormatting.DARK_PURPLE)));
        return lines;
    }
}
