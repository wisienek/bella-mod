package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.ClientKnownPlayersCache;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestKnownPlayersPacket;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

public class WhitelistSelectionScreen extends Screen {

    private static final int WIDTH = 360;
    private static final int HEIGHT = 260;
    private static final int MODE_BUTTON_WIDTH = 140;
    private static final int LABEL_BOTTOM_MARGIN = 8;

    private final Screen parent;
    private final BiConsumer<List<UUID>, Boolean> onDone;
    private final List<UUID> selectedInitial;
    private boolean whitelistModeInitial;
    private final Boolean lockedMode;
    private int panelWidth;
    private int panelHeight;
    private ClientKnownPlayersCache.KnownPlayer hoveredPlayer;

    private EditBox filterField;
    private CycleButton<Boolean> modeButton;
    private IconButton closeButton;
    private IconButton saveButton;

    private List<ClientKnownPlayersCache.KnownPlayer> knownPlayers = new ArrayList<>();
    private List<ClientKnownPlayersCache.KnownPlayer> filteredAvailable = new ArrayList<>();
    private List<ClientKnownPlayersCache.KnownPlayer> filteredSelected = new ArrayList<>();
    private final List<UUID> selectedPlayers = new ArrayList<>();
    private int leftScroll;
    private int rightScroll;
    private boolean whitelistMode;

    public WhitelistSelectionScreen(Screen parent, List<UUID> selected, boolean whitelistMode,
            BiConsumer<List<UUID>, Boolean> onDone) {
        this(parent, selected, whitelistMode, null, onDone);
    }

    public WhitelistSelectionScreen(Screen parent, List<UUID> selected, boolean whitelistMode, Boolean lockedMode,
            BiConsumer<List<UUID>, Boolean> onDone) {
        super(Component.translatable("bellamod.admin.ability.create_custom.open_whitelist"));
        this.parent = parent;
        this.onDone = onDone;
        this.selectedInitial = selected != null ? new ArrayList<>(selected) : new ArrayList<>();
        this.whitelistModeInitial = lockedMode != null ? lockedMode : whitelistMode;
        this.lockedMode = lockedMode;
    }

    @Override
    protected void init() {
        super.init();
        selectedPlayers.clear();
        selectedPlayers.addAll(selectedInitial);
        whitelistMode = whitelistModeInitial;

        panelWidth = Math.min(WIDTH, Math.max(200, width - 8));
        panelHeight = Math.min(HEIGHT, Math.max(160, height - 8));
        int leftPos = Math.max(4, (width - panelWidth) / 2);
        int topPos = Math.max(4, (height - panelHeight) / 2);

        int filterY = topPos + 28;
        int filterWidth = panelWidth - 20 - MODE_BUTTON_WIDTH - 6;
        filterField = new EditBox(Minecraft.getInstance().font, leftPos + 10, filterY, filterWidth, 18,
                Component.translatable("bellamod.admin.ability.create_custom.filter_available"));
        filterField.setResponder(v -> rebuildLists());
        filterField.setHint(Component.translatable("bellamod.admin.ability.create_custom.filter_available"));
        addRenderableWidget(filterField);

        modeButton = CycleButton.<Boolean>builder(val -> val
                ? Component.translatable("bellamod.admin.ability.create_custom.whitelist_mode.whitelist")
                : Component.translatable("bellamod.admin.ability.create_custom.whitelist_mode.blacklist"))
                .withValues(Boolean.TRUE, Boolean.FALSE)
                .withInitialValue(whitelistMode)
                .create(leftPos + panelWidth - MODE_BUTTON_WIDTH - 10, filterY, MODE_BUTTON_WIDTH, 18,
                        Component.translatable("bellamod.admin.ability.create_custom.whitelist_mode"),
                        (btn, val) -> whitelistMode = lockedMode != null ? lockedMode : val);
        modeButton.active = lockedMode == null;
        if (lockedMode != null) {
            modeButton.setTooltip(Tooltip.create(
                    Component.translatable("bellamod.admin.ability.create_custom.whitelist_mode.locked")));
        }
        addRenderableWidget(modeButton);

        int buttonSize = 20;
        int buttonSpacing = 6;
        int buttonsX = leftPos + panelWidth - (buttonSize * 2 + buttonSpacing) - 6;
        int buttonsY = topPos + panelHeight - buttonSize - 8;

        closeButton = new IconButton(buttonsX, buttonsY, buttonSize, buttonSize,
                Component.translatable("bellamod.gui.cancel"),
                this::onClose, new ItemStack(Items.BARRIER));
        addRenderableWidget(closeButton);

        saveButton = new IconButton(buttonsX + buttonSize + buttonSpacing, buttonsY, buttonSize, buttonSize,
                Component.translatable("bellamod.gui.save"),
                () -> {
                    onDone.accept(new ArrayList<>(selectedPlayers), whitelistMode);
                    onClose();
                }, new ItemStack(Items.EMERALD));
        addRenderableWidget(saveButton);

        if (ClientKnownPlayersCache.isEmpty()) {
            NetworkHandler.sendToServer(new RequestKnownPlayersPacket());
        }
        knownPlayers = new ArrayList<>(ClientKnownPlayersCache.get());
        rebuildLists();
    }

    @Override
    public void tick() {
        super.tick();
        if (ClientKnownPlayersCache.get().size() != knownPlayers.size()) {
            knownPlayers = new ArrayList<>(ClientKnownPlayersCache.get());
            rebuildLists();
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int leftPos = (width - panelWidth) / 2;
        int topPos = (height - panelHeight) / 2;

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + panelWidth, topPos + panelHeight, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + panelWidth - 1, topPos + panelHeight - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 6, 0xFFFFFF, false);
        int labelsY = getLabelsY();
        g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.available_players"),
                leftPos + 10, labelsY, 0xA0A0A0, false);
        g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.selected_players"),
                leftPos + panelWidth / 2 + 5, labelsY, 0xA0A0A0, false);

        hoveredPlayer = null;
        renderLists(g, mouseX, mouseY, leftPos, topPos);

        super.render(g, mouseX, mouseY, partialTick);
        if (hoveredPlayer != null) {
            String name = hoveredPlayer.name().isEmpty() ? hoveredPlayer.uuid().toString() : hoveredPlayer.name();
            g.renderTooltip(font, List.of(Component.literal(name), Component.literal(hoveredPlayer.uuid().toString())),
                    Optional.empty(), mouseX, mouseY);
        }
    }

    private void renderLists(GuiGraphics g, int mouseX, int mouseY, int leftPos, int topPos) {
        int listTop = getListTop();
        int listHeight = panelHeight - (listTop - topPos) - 40;
        int itemHeight = 18;
        int halfWidth = (panelWidth - 20 - 10) / 2;
        int leftX = leftPos + 10;
        int rightX = leftX + halfWidth + 10;

        renderColumn(g, leftX, listTop, halfWidth, listHeight, itemHeight, filteredAvailable, leftScroll, mouseX,
                mouseY, true);
        renderColumn(g, rightX, listTop, halfWidth, listHeight, itemHeight, filteredSelected, rightScroll, mouseX,
                mouseY, false);
    }

    private void renderColumn(GuiGraphics g, int x, int y, int width, int height, int itemHeight,
            List<ClientKnownPlayersCache.KnownPlayer> entries, int scroll, int mouseX, int mouseY,
            boolean addOnClick) {
        int startY = y - scroll;
        int clipY1 = y;
        int clipY2 = y + height;
        g.enableScissor(x, clipY1, x + width, clipY2);

        for (ClientKnownPlayersCache.KnownPlayer entry : entries) {
            if (startY + itemHeight >= clipY1 && startY <= clipY2) {
                boolean hovered = mouseX >= x && mouseX <= x + width && mouseY >= startY
                        && mouseY <= startY + itemHeight;
                if (hovered) {
                    g.fill(x, startY, x + width, startY + itemHeight, 0x33FFFFFF);
                    hoveredPlayer = entry;
                }
                g.renderItem(new ItemStack(Items.PLAYER_HEAD), x + 2, startY + 1);
                int textX = x + 22;
                String name = entry.name().isEmpty() ? entry.uuid().toString() : entry.name();
                String line = (entry.online() ? "● " : "○ ") + name;
                int maxTextWidth = Math.max(20, width - 28);
                if (font.width(line) > maxTextWidth) {
                    line = font.plainSubstrByWidth(line, maxTextWidth - 8) + "...";
                }
                int color = entry.online() ? 0xFF55FF55 : 0xFFCCCCCC;
                g.drawString(font, line, textX, startY + 5, color, false);
            }
            startY += itemHeight;
        }
        g.disableScissor();

        int contentHeight = entries.size() * itemHeight;
        int maxScroll = Math.max(0, contentHeight - height);
        if (maxScroll > 0) {
            int barHeight = Math.max(10, (int) (height * (height / (double) contentHeight)));
            int barY = y + (int) ((height - barHeight) * (scroll / (double) maxScroll));
            g.fill(x + width - 3, y, x + width - 1, y + height, 0xFF2A2A2A);
            g.fill(x + width - 3, barY, x + width - 1, barY + barHeight, 0xFFB0B0B0);
        }
    }

    private int getLabelsY() {
        return filterField == null ? 0 : filterField.getY() + filterField.getHeight() + 10;
    }

    private int getListTop() {
        return getLabelsY() + LABEL_BOTTOM_MARGIN;
    }

    private void rebuildLists() {
        String filter = filterField != null ? filterField.getValue().toLowerCase() : "";

        filteredSelected = knownPlayers.stream()
                .filter(p -> selectedPlayers.contains(p.uuid()))
                .filter(p -> filter.isEmpty() || (p.name() != null && p.name().toLowerCase().contains(filter))
                        || p.uuid().toString().toLowerCase().contains(filter))
                .sorted(Comparator.comparing(p -> (p.name() == null ? "" : p.name()).toLowerCase()))
                .toList();

        filteredAvailable = knownPlayers.stream()
                .filter(p -> !selectedPlayers.contains(p.uuid()))
                .filter(p -> filter.isEmpty() || (p.name() != null && p.name().toLowerCase().contains(filter))
                        || p.uuid().toString().toLowerCase().contains(filter))
                .sorted(Comparator.comparing(p -> (p.name() == null ? "" : p.name()).toLowerCase()))
                .toList();

        leftScroll = clampScroll(leftScroll, filteredAvailable.size(), getListHeight());
        rightScroll = clampScroll(rightScroll, filteredSelected.size(), getListHeight());
    }

    private int getListHeight() {
        if (filterField == null) {
            return Math.max(40, panelHeight - 60);
        }
        int topPos = (height - panelHeight) / 2;
        int listTop = getListTop();
        return Math.max(40, panelHeight - (listTop - topPos) - 40);
    }

    private int clampScroll(int scroll, int items, int height) {
        int content = items * 18;
        int max = Math.max(0, content - height);
        return Math.max(0, Math.min(max, scroll));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;
        int leftPos = (width - panelWidth) / 2;
        int listTop = getListTop();
        int listHeight = getListHeight();
        int itemHeight = 18;
        int halfWidth = (panelWidth - 20 - 10) / 2;
        int leftX1 = leftPos + 10;
        int leftX2 = leftX1 + halfWidth;
        int rightX1 = leftX2 + 10;
        int rightX2 = rightX1 + halfWidth;

        if (mouseY < listTop || mouseY > listTop + listHeight) {
            return false;
        }

        if (mouseX >= leftX1 && mouseX <= leftX2) {
            int index = (int) ((mouseY - listTop + leftScroll) / itemHeight);
            if (index >= 0 && index < filteredAvailable.size()) {
                UUID id = filteredAvailable.get(index).uuid();
                selectedPlayers.add(id);
                rebuildLists();
                return true;
            }
        } else if (mouseX >= rightX1 && mouseX <= rightX2) {
            int index = (int) ((mouseY - listTop + rightScroll) / itemHeight);
            if (index >= 0 && index < filteredSelected.size()) {
                UUID id = filteredSelected.get(index).uuid();
                selectedPlayers.remove(id);
                rebuildLists();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int leftPos = (width - panelWidth) / 2;
        int listTop = getListTop();
        int listHeight = getListHeight();
        int halfWidth = (panelWidth - 20 - 10) / 2;
        int leftX1 = leftPos + 10;
        int leftX2 = leftX1 + halfWidth;
        int rightX1 = leftX2 + 10;
        int rightX2 = rightX1 + halfWidth;

        if (mouseY >= listTop && mouseY <= listTop + listHeight) {
            if (mouseX >= leftX1 && mouseX <= leftX2) {
                leftScroll = clampScroll(leftScroll - (int) (delta * 10), filteredAvailable.size(), listHeight);
                return true;
            } else if (mouseX >= rightX1 && mouseX <= rightX2) {
                rightScroll = clampScroll(rightScroll - (int) (delta * 10), filteredSelected.size(), listHeight);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
