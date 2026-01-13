package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.DeleteRacePacket;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AdminRaceListScreen extends Screen {

    private static final int BASE_POPUP_WIDTH = 500;
    private static final int BASE_POPUP_HEIGHT = 350;

    private final Screen parent;
    private int leftPos;
    private int topPos;
    private int popupWidth;
    private int popupHeight;

    private EditBox filterBox;
    private List<RaceTemplate> availableRaces = new ArrayList<>();
    private final List<Button> raceButtons = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ITEM_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private RaceTemplate pendingDelete = null;

    public AdminRaceListScreen(Screen parent) {
        super(Component.translatable("bellamod.admin.race.list.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
        popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
        leftPos = GuiScaleHelper.centerX(popupWidth);
        topPos = GuiScaleHelper.centerY(popupHeight);

        filterBox = new EditBox(Minecraft.getInstance().font, leftPos + 10, topPos + 30, popupWidth - 20, 18,
                Component.translatable("bellamod.race.selection.filter"));
        filterBox.setMaxLength(256);
        filterBox.setCanLoseFocus(true);
        filterBox.setResponder(text -> {
            scrollOffset = 0;
            updateRaceButtons();
        });
        addRenderableWidget(filterBox);
        setInitialFocus(filterBox);

        // Create Race button
        Button createRaceBtn = Button.builder(
                Component.translatable("bellamod.admin.race.create"),
                b -> Minecraft.getInstance().setScreen(new RaceCreationScreen(this, null)))
                .bounds(leftPos + 10, topPos + popupHeight - 25, 100, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.admin.race.create.tooltip")))
                .build();
        addRenderableWidget(createRaceBtn);

        Button closeButton = Button.builder(Component.translatable("bellamod.gui.close"), b -> onClose())
                .bounds(leftPos + popupWidth - 70, topPos + popupHeight - 25, 60, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.close")))
                .build();
        addRenderableWidget(closeButton);

        updateAvailableRaces();
        updateRaceButtons();
    }

    public void refreshRaces() {
        updateAvailableRaces();
        updateRaceButtons();
    }

    private void updateAvailableRaces() {
        availableRaces.clear();
        RaceTemplateManager manager = RaceTemplateManager.getInstance();
        Collection<RaceTemplate> allTemplates = manager.getAll();
        availableRaces.addAll(allTemplates);
        availableRaces.sort(Comparator
                .comparing(e -> TextSanitizer.stripLegacyFormatting(e.getName()).toLowerCase()));
    }

    private void updateRaceButtons() {
        for (Button btn : raceButtons) {
            removeWidget(btn);
        }
        raceButtons.clear();

        String filterText = filterBox.getValue().toLowerCase();
        List<RaceTemplate> filtered = availableRaces.stream()
                .filter(e -> {
                    if (filterText.isEmpty())
                        return true;
                    String name = TextSanitizer.stripLegacyFormatting(e.getName()).toLowerCase();
                    String desc = TextSanitizer.stripLegacyFormatting(e.getDescription()).toLowerCase();
                    return name.contains(filterText) || desc.contains(filterText);
                })
                .collect(Collectors.toList());

        int buttonWidth = 50;
        int buttonHeight = 14;
        int buttonSpacing = 5;
        int buttonX = leftPos + popupWidth - 10 - buttonWidth;
        int deleteButtonX = buttonX - buttonWidth - buttonSpacing;
        int listBottom = popupHeight - 30;

        int y = topPos + LIST_TOP - scrollOffset;
        for (RaceTemplate template : filtered) {
            if (y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + listBottom) {
                int buttonY = y + 3;

                Button editBtn = Button
                        .builder(Component.translatable("bellamod.gui.edit"),
                                b -> openEdit(template))
                        .bounds(buttonX, buttonY, buttonWidth, buttonHeight)
                        .tooltip(Tooltip.create(Component.translatable("bellamod.admin.race.edit")))
                        .build();
                editBtn.setFGColor(0xFF55AAFF);
                addRenderableWidget(editBtn);
                raceButtons.add(editBtn);

                if (template.isCustom()) {
                    Button deleteBtn = Button
                            .builder(Component.translatable("bellamod.gui.delete"),
                                    b -> confirmDelete(template))
                            .bounds(deleteButtonX, buttonY, buttonWidth, buttonHeight)
                            .tooltip(Tooltip.create(Component.translatable("bellamod.admin.race.delete.tooltip")))
                            .build();
                    deleteBtn.setFGColor(0xFFFF5555);
                    addRenderableWidget(deleteBtn);
                    raceButtons.add(deleteBtn);
                }
            }
            y += ITEM_HEIGHT;
        }
    }

    private void openEdit(RaceTemplate template) {
        Minecraft.getInstance().setScreen(new RaceCreationScreen(this, template));
    }

    private void confirmDelete(RaceTemplate template) {
        pendingDelete = template;
        Minecraft.getInstance().setScreen(new ConfirmationScreen(this,
                Component.translatable("bellamod.admin.race.delete.confirm.title"),
                Component.translatable("bellamod.admin.race.delete.confirm.message", template.getName()),
                () -> {
                    NetworkHandler.sendToServer(new DeleteRacePacket(template.getId()));
                    pendingDelete = null;
                },
                () -> pendingDelete = null));
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int borderThickness = 3;
        int goldColor = 0xFFFFD700;
        int darkGoldColor = 0xFFB8860B;

        g.fill(leftPos - borderThickness, topPos - borderThickness,
                leftPos + popupWidth + borderThickness, topPos, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos + popupHeight,
                leftPos + popupWidth + borderThickness, topPos + popupHeight + borderThickness, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos,
                leftPos, topPos + popupHeight, darkGoldColor);
        g.fill(leftPos + popupWidth, topPos,
                leftPos + popupWidth + borderThickness, topPos + popupHeight, darkGoldColor);

        g.fill(leftPos - borderThickness + 1, topPos - borderThickness + 1,
                leftPos + popupWidth + borderThickness - 1, topPos + 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + popupHeight - 1,
                leftPos + popupWidth + borderThickness - 1, topPos + popupHeight + borderThickness - 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + 1,
                leftPos + 1, topPos + popupHeight - 1, goldColor);
        g.fill(leftPos + popupWidth - 1, topPos + 1,
                leftPos + popupWidth + borderThickness - 1, topPos + popupHeight - 1, goldColor);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + popupWidth, topPos + popupHeight, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + popupWidth - 1, topPos + popupHeight - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        String filterText = filterBox.getValue().toLowerCase();
        List<RaceTemplate> filtered = availableRaces.stream()
                .filter(e -> {
                    if (filterText.isEmpty())
                        return true;
                    String name = TextSanitizer.stripLegacyFormatting(e.getName()).toLowerCase();
                    String desc = TextSanitizer.stripLegacyFormatting(e.getDescription()).toLowerCase();
                    return name.contains(filterText) || desc.contains(filterText);
                })
                .collect(Collectors.toList());

        int listBottom = popupHeight - 30;
        g.enableScissor(leftPos + 8, topPos + LIST_TOP, leftPos + popupWidth - 8, topPos + listBottom);

        int y = topPos + LIST_TOP - scrollOffset;
        int buttonWidth = 50;
        int buttonSpacing = 5;
        int buttonX = leftPos + popupWidth - 10 - buttonWidth;
        int nameMaxWidth = buttonX - leftPos - 20 - (buttonWidth + buttonSpacing);

        RaceTemplate hoveredTemplate = null;

        if (filtered.isEmpty()) {
            String message = availableRaces.isEmpty()
                    ? Component.translatable("bellamod.race.selection.no_races").getString()
                    : Component.translatable("bellamod.race.selection.no_matches").getString();
            g.drawString(font, message, leftPos + 10, topPos + LIST_TOP + 10, 0xAAAAAA, false);
        } else {
            for (RaceTemplate template : filtered) {
                if (y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + listBottom) {
                    boolean hovered = renderRaceEntry(g, template, leftPos + 10, y, mouseX, mouseY, nameMaxWidth);
                    if (hovered) {
                        hoveredTemplate = template;
                    }
                }
                y += ITEM_HEIGHT;
            }
        }

        g.disableScissor();

        super.render(g, mouseX, mouseY, partialTick);

        if (hoveredTemplate != null) {
            renderRaceTooltip(g, hoveredTemplate, mouseX, mouseY);
        }
    }

    private void renderRaceTooltip(GuiGraphics g, RaceTemplate template, int mouseX, int mouseY) {
        List<Component> tooltip = new ArrayList<>();
        String name = TextSanitizer.colorizeLegacy(template.getName());
        tooltip.add(Component.literal(name));

        if (template.getDescription() != null && !template.getDescription().isEmpty()) {
            tooltip.add(Component.literal(" "));
            for (String line : template.getDescription().split("\n")) {
                tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(line)));
            }
        }

        tooltip.add(Component.literal(" "));
        tooltip.add(Component.translatable("bellamod.admin.race.tooltip.base_stats",
                template.getBaseStrength(), template.getBaseAgility(), template.getBaseIntelligence()));
        String lifespanText = template.getAverageLifespan() == -1
                ? Component.translatable("bellamod.admin.race.tooltip.lifespan.infinite").getString()
                : Component.translatable("bellamod.admin.race.tooltip.lifespan.years", template.getAverageLifespan())
                        .getString();
        tooltip.add(Component.translatable("bellamod.admin.race.tooltip.lifespan", lifespanText));
        tooltip.add(Component.translatable("bellamod.admin.race.tooltip.specializations",
                template.getSpecializations().size()));
        tooltip.add(Component.translatable("bellamod.admin.race.tooltip.positive_attributes",
                template.getPositiveAttributes().size()));
        tooltip.add(Component.translatable("bellamod.admin.race.tooltip.negative_attributes",
                template.getNegativeAttributes().size()));

        g.renderTooltip(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
    }

    private boolean renderRaceEntry(GuiGraphics g, RaceTemplate template, int x, int y, int mouseX, int mouseY,
            int nameMaxWidth) {
        String name = TextSanitizer.colorizeLegacy(template.getName());

        boolean hovered = mouseX >= x && mouseX < x + nameMaxWidth && mouseY >= y && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, x + nameMaxWidth, y + ITEM_HEIGHT, 0x33FFFFFF);
        }

        String displayName = name;
        int nameWidth = font.width(name);
        if (nameWidth > nameMaxWidth) {
            displayName = font.plainSubstrByWidth(name, nameMaxWidth - 10) + "...";
        }
        g.drawString(font, displayName, x, y + 4, 0xFFFFFF, false);

        return hovered;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (filterBox != null && filterBox.isMouseOver(mouseX, mouseY)) {
            return false;
        }

        int listBottom = popupHeight - 30;
        if (mouseX >= leftPos + 8 && mouseX < leftPos + popupWidth - 8 &&
                mouseY >= topPos + LIST_TOP && mouseY < topPos + listBottom) {
            String filterText = filterBox.getValue().toLowerCase();
            List<RaceTemplate> filtered = availableRaces.stream()
                    .filter(e -> {
                        if (filterText.isEmpty())
                            return true;
                        String name = TextSanitizer.stripLegacyFormatting(e.getName()).toLowerCase();
                        String desc = TextSanitizer.stripLegacyFormatting(e.getDescription()).toLowerCase();
                        return name.contains(filterText) || desc.contains(filterText);
                    })
                    .collect(Collectors.toList());

            int maxScroll = Math.max(0, filtered.size() * ITEM_HEIGHT - (listBottom - LIST_TOP));
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * 10));
            updateRaceButtons();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (filterBox != null) {
            if (filterBox.mouseClicked(mouseX, mouseY, button)) {
                setFocused(filterBox);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (filterBox != null && filterBox.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (filterBox != null && filterBox.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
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
