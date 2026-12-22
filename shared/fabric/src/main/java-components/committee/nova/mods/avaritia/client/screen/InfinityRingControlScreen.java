package committee.nova.mods.avaritia.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import committee.nova.mods.avaritia.api.client.screen.component.OperationMenu;
import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import committee.nova.mods.avaritia.api.client.screen.component.PortableSelectionList;
import committee.nova.mods.avaritia.api.client.screen.component.PortableUi;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.common.dimension.InfinityRingKeys;
import committee.nova.mods.avaritia.common.dimension.InfinityRingSettings;
import committee.nova.mods.avaritia.common.dimension.InfinityRingSpawnPoint;
import committee.nova.mods.avaritia.common.net.C2SInfinityRingPack;
import committee.nova.mods.avaritia.common.net.InfinityRingSpawnPayloads.Reply;
import committee.nova.mods.avaritia.common.net.InfinityRingSpawnPayloads.Request;
import committee.nova.mods.avaritia.common.net.InfinityRingSpawnPayloads.Result;
import committee.nova.mods.avaritia.common.net.S2CInfinityRingOpenPack;
import committee.nova.mods.avaritia.common.net.S2CUpdateDimensionsPack;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Owner / admin control panel: settings and actions on the left, player roster on the right. */
public final class InfinityRingControlScreen extends Screen {
    private static final int MARGIN = 8;
    private static final int HEADER_H = 20;
    private static final int FOOTER_H = 24;
    private static final int BTN_H = 20;
    private static final int GAP = 3;
    private static final long SPAWN_FEEDBACK_MS = 4000;
    private static final String SPAWN_KEY = "gui.avaritia.infinity_ring.spawn.";
    /** SDL 扫描码 key.keyboard.menu（原 GLFW_KEY_MENU），InputConstants 未提供该常量 */
    private static final int KEY_MENU = 118;

    private int time;
    private int weather;
    private int access;
    private final List<String> friends;
    private final UUID owner;
    private boolean canDelete;
    private String nameInput = "";
    private String filter = "";
    @Nullable
    private String selectedName;
    private double listScroll;
    private ScreenRectangle panel;
    private ScreenRectangle roster;
    private ScreenRectangle spawnDetails;
    @Nullable
    private SpawnButton spawnButton;
    @Nullable
    private UUID pendingSpawnRequest;
    @Nullable
    private InfinityRingSpawnPoint spawn;
    @Nullable
    private Component spawnFeedback;
    private long spawnFeedbackUntil;
    private boolean spawnReady;

    @Nullable
    private PlayerList playerList;
    @Nullable
    private EditBox searchBox;
    @Nullable
    private String menuName;
    @Nullable
    private String menuRole;

    private final OperationMenu menu = new OperationMenu();

    public InfinityRingControlScreen(int time, int weather, int access, List<String> friends,
                                     UUID owner, boolean canDelete) {
        super(Component.translatable("gui.avaritia.infinity_ring.control"));
        this.time = time;
        this.weather = weather;
        this.access = access;
        this.friends = new ArrayList<>(friends);
        this.owner = owner;
        this.canDelete = canDelete;
    }

    public static void open(S2CInfinityRingOpenPack packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (packet.create()) {
            minecraft.gui.setScreen(new InfinityRingCreateScreen(
                    packet.terrain(), packet.time(), packet.weather(), packet.access()));
            return;
        }
        Screen root = PortableUi.root(minecraft.gui.screen());
        if (root instanceof InfinityRingControlScreen screen && screen.owner.equals(packet.owner())) {
            screen.apply(packet);
            return;
        }
        minecraft.gui.setScreen(new InfinityRingControlScreen(
                packet.time(), packet.weather(), packet.access(), packet.friends(),
                packet.owner(), packet.canDelete()));
    }

    public static void acceptSpawn(Reply reply) {
        Screen root = PortableUi.root(Minecraft.getInstance().gui.screen());
        if (!(root instanceof InfinityRingControlScreen screen) || !screen.owner.equals(reply.owner())
                || !reply.requestId().equals(screen.pendingSpawnRequest)) {
            return;
        }
        screen.pendingSpawnRequest = null;
        switch (reply.result()) {
            case STATUS, SAVED -> {
                screen.spawn = reply.spawn().orElse(null);
                screen.spawnReady = true;
                if (reply.result() == Result.SAVED) {
                    screen.spawnFeedback = null;
                }
            }
            case UNSAFE -> {
                screen.spawn = reply.spawn().orElse(null);
                screen.spawnReady = true;
                screen.showSpawnFailure("unsafe");
            }
            case DENIED -> {
                reply.spawn().ifPresent(point -> {
                    screen.spawn = point;
                    screen.spawnReady = true;
                });
                screen.showSpawnFailure("denied");
            }
        }
        screen.updateSpawnButton();
    }

    public static void applyKnownLevels(S2CUpdateDimensionsPack packet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Set<ResourceKey<Level>> levels = player.connection.levels();
        if (levels == null) {
            return;
        }
        Consumer<ResourceKey<Level>> op = packet.add() ? levels::add : levels::remove;
        packet.keys().forEach(op);
    }

    private void apply(S2CInfinityRingOpenPack packet) {
        captureTransientState();
        time = packet.time();
        weather = packet.weather();
        access = packet.access();
        friends.clear();
        friends.addAll(packet.friends());
        canDelete = packet.canDelete();
        if (selectedName != null && findRaw(selectedName) == null) {
            selectedName = null;
        }
        if (menu.isOpen() && (menuName == null || !roleMatches(menuName, menuRole))) {
            menu.close();
            menuName = null;
            menuRole = null;
        }
        rebuildWidgets();
        if (spawnButton != null) {
            requestSpawn(false);
        }
    }

    @Override
    public void resize(int width, int height) {
        captureTransientState();
        menu.close();
        super.resize(width, height);
    }

    private void captureTransientState() {
        if (searchBox != null) {
            filter = searchBox.getValue().trim();
        }
        if (playerList != null) {
            listScroll = playerList.scrollAmount();
            PlayerList.PlayerEntry selected = playerList.getSelected();
            if (selected != null) {
                selectedName = selected.name;
            }
        }
    }

    @Override
    protected void init() {
        playerList = null;
        panel = PortableLayout.centered(width, height, 400, 224, MARGIN);
        int panelX = panel.left();
        int panelY = panel.top();
        int panelW = panel.width();
        int panelH = panel.height();
        int innerX = panelX + 8;
        int innerW = panelW - 16;
        int contentY = panelY + HEADER_H + 2;
        int footerY = panelY + panelH - FOOTER_H;
        int contentH = Math.max(48, footerY - contentY - GAP);
        int colGap = 6;
        boolean spawnSupported = supportsSpawn();
        Component spawnLabel = Component.translatable(SPAWN_KEY + "set_here");
        int leftW = Math.min(168, Math.max(120, (innerW - colGap) / 2));
        if (spawnSupported) {
            leftW = Math.max(leftW, font.width(spawnLabel) + 12);
        }
        int listW = Math.max(80, innerW - leftW - colGap);
        leftW = innerW - listW - colGap;
        int listX = innerX + leftW + colGap;
        int rows = spawnSupported ? 5 : 4;
        int rowGap = Math.max(1, Math.min(GAP, (contentH - rows * BTN_H) / Math.max(1, rows - 1)));
        GridLayout left = new GridLayout(innerX, contentY);
        left.rowSpacing(rowGap);
        left.addChild(addCycle(leftW,
                "gui.avaritia.infinity_ring.option.time", "gui.avaritia.infinity_ring.time.",
                InfinityRingSettings.TimeMode.values(), InfinityRingSettings.TimeMode.byId(time), value -> {
                    time = value.ordinal();
                    sendModes();
                }), 0, 0);
        left.addChild(addCycle(leftW,
                "gui.avaritia.infinity_ring.option.weather", "gui.avaritia.infinity_ring.weather.",
                InfinityRingSettings.WeatherMode.values(), InfinityRingSettings.WeatherMode.byId(weather), value -> {
                    weather = value.ordinal();
                    sendModes();
                }), 1, 0);
        left.addChild(addCycle(leftW,
                "gui.avaritia.infinity_ring.option.access", "gui.avaritia.infinity_ring.access.",
                InfinityRingSettings.Access.values(), InfinityRingSettings.Access.byId(access), value -> {
                    access = value.ordinal();
                    sendModes();
                }), 2, 0);
        spawnButton = spawnSupported ? UiInspector.name(new SpawnButton(leftW, spawnLabel), "ring.control.spawn") : null;
        if (spawnButton != null) {
            left.addChild(spawnButton, 3, 0);
        }
        Button delete = PortableUi.dangerButton(0, 0, leftW, BTN_H,
                Component.translatable("gui.avaritia.infinity_ring.delete"),
                button -> confirmDelete());
        delete.active = canDelete;
        left.addChild(UiInspector.name(delete, "ring.control.delete"), rows - 1, 0);
        left.arrangeElements();
        left.visitWidgets(this::addRenderableWidget);
        if (spawnButton != null) {
            int detailsY = left.getY() + left.getHeight() + GAP;
            spawnDetails = new ScreenRectangle(innerX, detailsY, leftW, footerY - detailsY);
            updateSpawnButton();
            if (!spawnReady && spawnFeedback == null) {
                requestSpawn(false);
            }
        }

        int doneW = 80;
        addRenderableWidget(UiInspector.name(PortableUi.button(panelX + panelW - 8 - doneW, footerY, doneW, BTN_H,
                CommonComponents.GUI_DONE, button -> onClose()), "ring.control.done"));

        int searchH = BTN_H;
        int listY = contentY + searchH + GAP;
        int listH = Math.max(16, contentH - searchH - GAP);
        Component searchTitle = Component.translatable("gui.avaritia.infinity_ring.search_players");
        searchBox = addRenderableWidget(new EditBox(font, listX, contentY, listW, searchH, searchTitle));
        UiInspector.name(searchBox, "ring.control.search");
        searchBox.setMaxLength(32);
        searchBox.setHint(searchTitle);
        searchBox.setValue(filter);
        searchBox.setResponder(value -> {
            String next = value.trim();
            if (filter.equals(next)) {
                return;
            }
            filter = next;
            listScroll = 0;
            if (playerList != null) {
                playerList.populate();
                playerList.setScrollAmount(0);
            }
        });
        playerList = addRenderableWidget(new PlayerList(listW, listH, listY));
        UiInspector.name(playerList, "ring.control.players");
        playerList.setX(listX);
        playerList.setScrollAmount(listScroll);
        roster = new ScreenRectangle(listX - 2, contentY - 2, listW + 4, listY + listH - contentY + 4);
    }

    @Override
    //? if 26.3 {
    /*public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    *///?} else {
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);
    //?}
        if (playerList != null && playerList.children().isEmpty()) {
            int textY = playerList.getY() + 6;
            int textW = Math.max(40, playerList.getWidth() - 8);
            PortableUi.text(graphics, font, Component.translatable(friends.isEmpty()
                            ? "gui.avaritia.infinity_ring.empty_players"
                            : "gui.avaritia.infinity_ring.no_matching_players"),
                    playerList.getX() + 4, textY, textW, PortableUi.MUTED);
        }
        if (spawnButton != null && spawnFeedback != null && Util.getMillis() < spawnFeedbackUntil) {
            int y = spawnDetails.top();
            for (var line : font.split(spawnFeedback, spawnDetails.width())) {
                graphics.text(font, line, spawnDetails.left(), y, PortableUi.DANGER, false);
                y += font.lineHeight;
            }
        }
        menu.render(graphics, font, mouseX, mouseY);
    }

    @Override
    protected void extractMenuBackground(@NotNull GuiGraphicsExtractor graphics) {
        PortableUi.panel(graphics, panel);
        UiInspector.region("ring.control.panel", panel, null, false);
        PortableUi.header(graphics, font, title, panel.left(), panel.top(), panel.width());
        PortableUi.inset(graphics, roster);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (searchBox != null && searchBox.isFocused() && !searchBox.isMouseOver(event.x(), event.y())) {
            searchBox.setFocused(false);
            if (getFocused() == searchBox) {
                setFocused(null);
            }
        }
        if (menu.mouseClicked(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.isOpen() && menu.mouseScrolled(scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (menu.isOpen()) {
            if (menu.keyPressed(event.key())) {
                return true;
            }
            if (event.isEscape()) {
                menu.close();
                return true;
            }
            return true;
        }
        if (event.key() == KEY_MENU || (event.key() == InputConstants.KEY_F10 && event.hasShiftDown())) {
            PlayerList.PlayerEntry selected = playerList == null ? null : playerList.getSelected();
            if (selected != null) {
                if (selected.addCandidate) {
                    addFriend(selected.name);
                } else {
                    openPlayerMenu(selected.name, selected.role, selected.menuX(), selected.menuY());
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean supportsSpawn() {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(Request.TYPE);
    }

    private void requestSpawn(boolean save) {
        if (pendingSpawnRequest != null || !supportsSpawn()) {
            return;
        }
        var level = Minecraft.getInstance().level;
        if (save && (level == null || !level.dimension().equals(InfinityRingKeys.levelKey(owner)))) {
            showSpawnFailure("inside");
            return;
        }
        pendingSpawnRequest = UUID.randomUUID();
        ClientPlayNetworking.send(new Request(owner, pendingSpawnRequest, save));
        updateSpawnButton();
    }

    private void showSpawnFailure(String reason) {
        spawnFeedback = Component.translatable(SPAWN_KEY + reason);
        spawnFeedbackUntil = Util.getMillis() + SPAWN_FEEDBACK_MS;
    }

    private Component spawnStatus() {
        if (pendingSpawnRequest != null || !spawnReady) {
            return Component.translatable(SPAWN_KEY + "waiting");
        }
        return spawn == null ? Component.translatable(SPAWN_KEY + "default")
                : Component.translatable(SPAWN_KEY + "position", coordinate(spawn.x()), coordinate(spawn.y()), coordinate(spawn.z()));
    }

    private void updateSpawnButton() {
        if (spawnButton != null) {
            spawnButton.active = pendingSpawnRequest == null;
            spawnButton.setTooltip(Tooltip.create(spawnStatus()));
        }
    }

    private static String coordinate(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private final class SpawnButton extends Button.Plain {
        private SpawnButton(int width, Component label) {
            super(0, 0, width, BTN_H, label, button -> requestSpawn(true), DEFAULT_NARRATION);
        }

        @Override
        //? if 26.3 {
        /*protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        *///?} else {
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
        //?}
            boolean focusedByKeyboard = isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
            if (menu.isOpen() || (!isHovered() && !focusedByKeyboard)) {
                return;
            }
            var lines = font.split(spawnStatus(), Math.max(1, spawnDetails.width() - 8));
            graphics.setTooltipForNextFrame(font, lines,
                    (screenWidth, screenHeight, x, y, width, height) -> new Vector2i(
                            spawnDetails.left() + 4, spawnDetails.bottom() - height - 6), mouseX, mouseY, false);
        }
    }

    private void sendModes() {
        NetworkHandler.sendToServer(pack(C2SInfinityRingPack.SET_MODES, access, ""));
    }

    private C2SInfinityRingPack pack(int action, int extra, String name) {
        return new C2SInfinityRingPack(action, 0, time, weather, extra, name, owner);
    }

    private void addFriend(String name) {
        if (name.isEmpty()) {
            return;
        }
        nameInput = name;
        NetworkHandler.sendToServer(pack(C2SInfinityRingPack.ADD_FRIEND, access, name));
    }

    private void confirmDelete() {
        if (!canDelete) {
            return;
        }
        PortableUi.confirm(this,
                Component.translatable("gui.avaritia.infinity_ring.delete"),
                Component.translatable("gui.avaritia.infinity_ring.delete_message"),
                () -> {
                    NetworkHandler.sendToServer(pack(C2SInfinityRingPack.DELETE, access, ""));
                    onClose();
                });
    }

    private void confirmBan(String name) {
        if (name.isEmpty()) {
            return;
        }
        nameInput = name;
        PortableUi.confirm(this,
                Component.translatable("gui.avaritia.infinity_ring.ban"),
                Component.translatable("gui.avaritia.infinity_ring.ban_confirm", name),
                () -> NetworkHandler.sendToServer(pack(C2SInfinityRingPack.BAN, access, name)));
    }

    private void confirmRemove(String name) {
        PortableUi.confirm(this,
                Component.translatable("gui.avaritia.infinity_ring.remove_friend"),
                Component.translatable("gui.avaritia.infinity_ring.remove_confirm", name),
                () -> NetworkHandler.sendToServer(pack(C2SInfinityRingPack.REMOVE_FRIEND, access, name)));
    }

    private void selectPlayer(PlayerList.PlayerEntry entry) {
        selectedName = entry.name;
        playerList.setSelected(entry);
    }

    private void openPlayerMenu(String name, String role, double mouseX, double mouseY) {
        menuName = name;
        menuRole = role;
        UUID expectedOwner = owner;
        List<OperationMenu.Entry> entries = new ArrayList<>();
        if ("BANNED".equals(role)) {
            entries.add(OperationMenu.Entry.of("gui.avaritia.infinity_ring.unban",
                    () -> runIfCurrent(expectedOwner, name, role,
                            () -> NetworkHandler.sendToServer(pack(C2SInfinityRingPack.UNBAN, access, name)))));
        } else {
            for (InfinityRingSettings.Role next : InfinityRingSettings.Role.values()) {
                if (next.name().equals(role)) {
                    continue;
                }
                entries.add(new OperationMenu.Entry(
                        Component.translatable("gui.avaritia.infinity_ring.role." + next.name().toLowerCase(Locale.ROOT)),
                        () -> runIfCurrent(expectedOwner, name, role,
                                () -> NetworkHandler.sendToServer(pack(C2SInfinityRingPack.SET_ROLE, next.ordinal(), name)))));
            }
            entries.add(OperationMenu.Entry.danger("gui.avaritia.infinity_ring.remove_friend",
                    () -> runIfCurrent(expectedOwner, name, role, () -> confirmRemove(name))));
            entries.add(OperationMenu.Entry.danger("gui.avaritia.infinity_ring.ban",
                    () -> runIfCurrent(expectedOwner, name, role, () -> confirmBan(name))));
            entries.add(OperationMenu.Entry.of("gui.avaritia.infinity_ring.visit", () -> runIfCurrent(expectedOwner, name, role, () -> {
                NetworkHandler.sendToServer(pack(C2SInfinityRingPack.VISIT, access, name));
                onClose();
            })));
        }
        menu.open((int) mouseX, (int) mouseY, width, height, font, entries);
    }

    private void runIfCurrent(UUID expectedOwner, String name, String expectedRole, Runnable action) {
        if (!owner.equals(expectedOwner) || !roleMatches(name, expectedRole)) {
            return;
        }
        action.run();
    }

    private boolean roleMatches(String name, @Nullable String role) {
        String raw = findRaw(name);
        return raw != null && roleOf(raw).equals(role);
    }

    @Nullable
    private String findRaw(String name) {
        for (String raw : friends) {
            if (nameOf(raw).equals(name)) {
                return raw;
            }
        }
        return null;
    }

    private boolean matchesFilter(String name) {
        return filter.isBlank() || name.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT));
    }

    private static String nameOf(String raw) {
        int split = raw.lastIndexOf('|');
        return split < 0 ? raw : raw.substring(0, split);
    }

    private static String roleOf(String raw) {
        int split = raw.lastIndexOf('|');
        return split < 0 ? "MEMBER" : raw.substring(split + 1);
    }

    private static Component roleLabel(String role) {
        return Component.translatable("gui.avaritia.infinity_ring.role." + role.toLowerCase(Locale.ROOT));
    }

    private <T extends Enum<T>> CycleButton<T> addCycle(int w, String optionKey, String valuePrefix,
                                              T[] values, T current, Consumer<T> changed) {
        CycleButton<T> cycle = CycleButton.builder((T value) -> Component.translatable(
                        valuePrefix + value.name().toLowerCase(Locale.ROOT)), current)
                .withValues(values)
                .withTooltip(value -> Tooltip.create(Component.translatable(
                        valuePrefix + value.name().toLowerCase(Locale.ROOT) + ".info")))
                .create(0, 0, w, BTN_H, Component.translatable(optionKey),
                        (ignored, value) -> changed.accept(value));
        if (UiInspector.enabled()) {
            UiInspector.name(cycle, "ring.control." + optionKey.substring(optionKey.lastIndexOf('.') + 1));
        }
        return cycle;
    }

    private final class PlayerList extends PortableSelectionList<PlayerList.PlayerEntry> {
        PlayerList(int width, int height, int y) {
            super(InfinityRingControlScreen.this.minecraft, width, height, y, 16, 4, 6, false);
            this.centerListVertically = false;
            populate();
        }

        void populate() {
            clearEntries();
            boolean exact = false;
            for (String raw : friends) {
                String name = nameOf(raw);
                if (matchesFilter(name)) {
                    PlayerEntry entry = new PlayerEntry(raw, false);
                    addEntry(entry);
                    if (entry.name.equals(selectedName) && !entry.addCandidate) {
                        setSelected(entry);
                    }
                }
                if (!filter.isBlank() && name.equalsIgnoreCase(filter)) {
                    exact = true;
                }
            }
            if (!filter.isBlank() && !exact) {
                addEntry(new PlayerEntry(filter, true));
            }
        }

        private final class PlayerEntry extends ObjectSelectionList.Entry<PlayerEntry> {
            private final String name;
            private final String role;
            private final boolean addCandidate;
            private int lastLeft;
            private int lastTop;

            private PlayerEntry(String raw, boolean addCandidate) {
                this.addCandidate = addCandidate;
                this.name = addCandidate ? raw : nameOf(raw);
                this.role = addCandidate ? "ADD" : roleOf(raw);
            }

            private int menuX() {
                return lastLeft + 8;
            }

            private int menuY() {
                return lastTop + 8;
            }

            @Override
            //? if 26.3 {
            /*public void extractContent(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       boolean hovering, float partialTick) {
            *///?} else {
            public void extractContent(GuiGraphicsExtractor graphics, boolean hovering) {
                int mouseX = graphics.mouseX();
                int mouseY = graphics.mouseY();
                float partialTick = graphics.partialTicks();
            //?}
                lastLeft = getX();
                lastTop = getY();
                int width = getWidth();
                int height = getHeight();
                boolean selected = !addCandidate && name.equals(selectedName);
                PortableUi.row(graphics, lastLeft, lastTop, width, height, hovering, selected);
                if (UiInspector.enabled()) {
                    UiInspector.row("ring.control.players", name.toLowerCase(Locale.ROOT), PlayerList.this.children().indexOf(this),
                            lastLeft, lastTop, width, height, PlayerList.this.getRectangle(), true);
                }
                if (addCandidate) {
                    PortableUi.text(graphics, font,
                            Component.translatable("gui.avaritia.infinity_ring.add_candidate", name),
                            lastLeft + 4, lastTop + 4, Math.max(20, width - 8), PortableUi.TEXT);
                    return;
                }
                int nameW = Math.max(20, width - 8 - font.width(roleLabel(role)) - 6);
                PortableUi.text(graphics, font, Component.literal(name), lastLeft + 4, lastTop + 4, nameW, PortableUi.TEXT);
                PortableUi.text(graphics, font, roleLabel(role),
                        lastLeft + 4 + nameW + 2, lastTop + 4, Math.max(16, width - nameW - 8),
                        "BANNED".equals(role) ? PortableUi.DANGER : PortableUi.MUTED);
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                if (addCandidate) {
                    if (event.button() == InputConstants.MOUSE_BUTTON_LEFT || event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                        addFriend(name);
                        return true;
                    }
                    return false;
                }
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    selectPlayer(this);
                    return true;
                }
                if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                    selectPlayer(this);
                    openPlayerMenu(name, role, event.x(), event.y());
                    return true;
                }
                return false;
            }

            @Override
            public @NotNull Component getNarration() {
                return addCandidate
                        ? Component.translatable("gui.avaritia.infinity_ring.add_candidate", name)
                        : Component.literal(name).append(" ").append(roleLabel(role));
            }
        }
    }
}
