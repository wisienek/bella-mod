package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.AdminActionPacket;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class AdminAbilitySelectionScreen extends Screen {

    private static final int BASE_POPUP_WIDTH = 350;
    private static final int BASE_POPUP_HEIGHT = 250;

    private final Screen parent;
    private final UUID targetPlayerUUID;
    private final int leftPos;
    private final int topPos;
    private final int popupWidth;
    private final int popupHeight;

    private EditBox filterBox;
    private List<AbilityEntry> availableAbilities = new ArrayList<>();
    private final List<Button> abilityButtons = new ArrayList<>();
    private int scrollOffset = 0;
    private int tickCounter = 0;
    private static final int ITEM_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private int listBottom;
    private static final int REFRESH_INTERVAL = 20;

    public AdminAbilitySelectionScreen(Screen parent, UUID targetPlayerUUID) {
        super(Component.translatable("bellamod.admin.ability.selection.title"));
        this.parent = parent;
        this.targetPlayerUUID = targetPlayerUUID;
        this.popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
        this.popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
        this.leftPos = GuiScaleHelper.centerX(popupWidth);
        this.topPos = GuiScaleHelper.centerY(popupHeight);
        this.listBottom = popupHeight - 30;
    }

    @Override
    protected void init() {
        super.init();

        filterBox = new EditBox(Minecraft.getInstance().font, leftPos + 10, topPos + 30, popupWidth - 20, 18,
                Component.translatable("bellamod.ability.selection.filter"));
        filterBox.setMaxLength(256);
        filterBox.setCanLoseFocus(true);
        filterBox.setResponder(text -> {
            scrollOffset = 0;
            updateAbilityButtons();
        });
        addRenderableWidget(filterBox);
        setInitialFocus(filterBox);

        Button closeButton = Button.builder(Component.translatable("bellamod.gui.close"), b -> onClose())
                .bounds(leftPos + popupWidth - 70, topPos + popupHeight - 25, 60, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.close")))
                .build();
        addRenderableWidget(closeButton);

        int buttonY = topPos + popupHeight - 25;
        int buttonSpacing = 5;

        Button createCustomButton = Button
                .builder(Component.translatable("bellamod.admin.ability.create_custom"), b -> {
                    Minecraft.getInstance().setScreen(new CustomAbilityCreationScreen(this, targetPlayerUUID));
                })
                .bounds(leftPos + 10, buttonY, 100, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.admin.ability.create_custom.tooltip")))
                .build();
        addRenderableWidget(createCustomButton);

        Button importButton = Button
                .builder(Component.translatable("bellamod.admin.ability.import"), b -> {
                    net.wisienek.bellamod.network.NetworkHandler.sendToServer(
                            new net.wisienek.bellamod.network.packets.ImportAbilitiesPacket());
                })
                .bounds(leftPos + 10 + 100 + buttonSpacing, buttonY, 100, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.admin.ability.import.tooltip")))
                .build();
        addRenderableWidget(importButton);

        updateAvailableAbilities();
        updateAbilityButtons();
    }

    @Override
    public void tick() {
        super.tick();
        tickCounter++;
        if (tickCounter >= REFRESH_INTERVAL) {
            tickCounter = 0;
            updateAvailableAbilities();
            updateAbilityButtons();
        }
    }

    private void updateAvailableAbilities() {
        availableAbilities.clear();
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        if (data == null) {
            return;
        }

        List<CharacterAbility> playerAbilities = data.getAbilities();
        if (playerAbilities == null)
            playerAbilities = List.of();

        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        Collection<AbilityTemplate> allTemplates = manager.getAll();

        for (AbilityTemplate template : allTemplates) {
            int maxApprovedLevel = playerAbilities.stream()
                    .filter(a -> template.getId().equals(a.getTemplateId()) && a.getStatus() == AbilityStatus.APPROVED)
                    .mapToInt(CharacterAbility::getLevel)
                    .max()
                    .orElse(0);

            if (maxApprovedLevel > 0) {
                if (maxApprovedLevel < 5) {
                    int nextLevel = maxApprovedLevel + 1;
                    int cost = template.calculateCost(nextLevel);
                    availableAbilities.add(new AbilityEntry(template, null, nextLevel, cost, true));
                }
            } else {
                int cost = template.calculateCost(1);
                availableAbilities.add(new AbilityEntry(template, null, 1, cost, false));
            }
        }

        availableAbilities.sort(Comparator
                .comparing(e -> TextSanitizer.stripLegacyFormatting(e.template.getName()).toLowerCase()));
    }

    private void updateAbilityButtons() {
        for (Button btn : abilityButtons) {
            removeWidget(btn);
        }
        abilityButtons.clear();

        String filterText = filterBox.getValue().toLowerCase();
        List<AbilityEntry> filtered = availableAbilities.stream()
                .filter(e -> {
                    if (filterText.isEmpty())
                        return true;
                    String name = TextSanitizer.stripLegacyFormatting(e.template.getName()).toLowerCase();
                    String desc = TextSanitizer.stripLegacyFormatting(e.template.getDescription()).toLowerCase();
                    String levelStr = String.valueOf(e.level);
                    String levelText = "level " + levelStr;
                    return name.contains(filterText) || desc.contains(filterText)
                            || levelStr.contains(filterText) || levelText.contains(filterText);
                })
                .collect(Collectors.toList());

        int filterBoxBottom = topPos + 30 + 18;
        int adjustedListTop = Math.max(LIST_TOP, filterBoxBottom - topPos + 5);
        int y = topPos + adjustedListTop - scrollOffset;
        int buttonWidth = 50;
        int buttonHeight = 14;
        int buttonSpacing = 5;
        int buttonX2 = leftPos + popupWidth - 10 - buttonWidth;
        int buttonX1 = buttonX2 - buttonWidth - buttonSpacing;
        int buttonX3 = buttonX1 - buttonWidth - buttonSpacing;

        for (AbilityEntry entry : filtered) {
            if (y + ITEM_HEIGHT >= topPos + adjustedListTop && y < topPos + listBottom) {
                int buttonY = y + 3;

                Button withCostBtn = Button
                        .builder(Component.translatable("bellamod.admin.ability.add_with_cost_button"),
                                b -> addAbility(entry, false))
                        .bounds(buttonX1, buttonY, buttonWidth, buttonHeight)
                        .tooltip(Tooltip.create(Component.translatable("bellamod.admin.ability.add_with_cost")))
                        .build();
                withCostBtn.setFGColor(0xFF55AAFF);
                addRenderableWidget(withCostBtn);
                abilityButtons.add(withCostBtn);

                Button freeBtn = Button
                        .builder(Component.translatable("bellamod.admin.ability.add_free_button"),
                                b -> addAbility(entry, true))
                        .bounds(buttonX2, buttonY, buttonWidth, buttonHeight)
                        .tooltip(Tooltip.create(Component.translatable("bellamod.admin.ability.add_free")))
                        .build();
                freeBtn.setFGColor(0xFF55FF55);
                addRenderableWidget(freeBtn);
                abilityButtons.add(freeBtn);

                Button editBtn = Button
                        .builder(Component.translatable("bellamod.gui.edit"),
                                b -> openEdit(entry.template))
                        .bounds(buttonX3, buttonY, buttonWidth, buttonHeight)
                        .tooltip(Tooltip.create(Component.translatable("bellamod.admin.ability.edit_custom")))
                        .build();
                editBtn.setFGColor(0xFF55AAFF);
                addRenderableWidget(editBtn);
                abilityButtons.add(editBtn);
            }
            y += ITEM_HEIGHT;
        }
    }

    private void openEdit(AbilityTemplate template) {
        Minecraft.getInstance().setScreen(new CustomAbilityCreationScreen(this, template));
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

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availableAP = data != null ? data.getAvailableSkillPoints() : 0;
        String apText = Component.translatable("bellamod.ability.selection.points_available", availableAP).getString();
        int apTextWidth = font.width(apText);
        g.drawString(font, apText, leftPos + popupWidth - 10 - apTextWidth, topPos + 10, 0xFF55FF55, false);

        String filterText = filterBox.getValue().toLowerCase();
        List<AbilityEntry> filtered = availableAbilities.stream()
                .filter(e -> {
                    if (filterText.isEmpty())
                        return true;
                    String name = TextSanitizer.stripLegacyFormatting(e.template.getName()).toLowerCase();
                    String desc = TextSanitizer.stripLegacyFormatting(e.template.getDescription()).toLowerCase();
                    String levelStr = String.valueOf(e.level);
                    String levelText = "level " + levelStr;
                    return name.contains(filterText) || desc.contains(filterText)
                            || levelStr.contains(filterText) || levelText.contains(filterText);
                })
                .collect(Collectors.toList());

        int filterBoxBottom = topPos + 30 + 18;
        int adjustedListTop = Math.max(LIST_TOP, filterBoxBottom - topPos + 5);
        g.enableScissor(leftPos + 8, topPos + adjustedListTop, leftPos + popupWidth - 8, topPos + listBottom);

        int y = topPos + adjustedListTop - scrollOffset;
        if (filtered.isEmpty()) {
            String message = availableAbilities.isEmpty()
                    ? Component.translatable("bellamod.ability.selection.no_abilities").getString()
                    : Component.translatable("bellamod.ability.selection.no_matches").getString();
            g.drawString(font, message, leftPos + 10, topPos + adjustedListTop + 10, 0xAAAAAA, false);
        } else {
            for (AbilityEntry entry : filtered) {
                if (y + ITEM_HEIGHT >= topPos + adjustedListTop && y < topPos + listBottom) {
                    renderAbilityEntry(g, entry, leftPos + 10, y, mouseX, mouseY);
                }
                y += ITEM_HEIGHT;
            }
        }

        g.disableScissor();

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderAbilityEntry(GuiGraphics g, AbilityEntry entry, int x, int y, int mouseX, int mouseY) {
        AbilityTemplate template = entry.template;
        String resetCode = "§r";
        String name = TextSanitizer.colorizeLegacy(template.getName());
        if (entry.isLevelUp) {
            name += resetCode + " " + Component.translatable("bellamod.ability.level", entry.level).getString();
        }

        int buttonWidth = 50;
        int buttonSpacing = 5;
        int buttonX2 = leftPos + popupWidth - 10 - buttonWidth;
        int buttonX1 = buttonX2 - buttonWidth - buttonSpacing;

        String costText = entry.cost + " AP";
        int costTextWidth = font.width(costText);
        int costX = buttonX1 - costTextWidth - 10;

        int nameMaxWidth = costX - x - 10;

        boolean hovered = mouseX >= x && mouseX < costX && mouseY >= y && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, costX, y + ITEM_HEIGHT, 0x33FFFFFF);
        }

        String displayName = name;
        int nameWidth = font.width(name);
        if (nameWidth > nameMaxWidth) {
            displayName = font.plainSubstrByWidth(name, nameMaxWidth - 10) + "...";
        }
        g.drawString(font, displayName, x, y + 4, 0xFFFFFF, false);

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availablePUs = data != null ? data.getAvailableSkillPoints() : 0;
        int costColor = availablePUs >= entry.cost ? 0xFF55FF55 : 0xFFFF5555;
        g.drawString(font, costText, costX, y + 4, costColor, false);
    }

    private void addAbility(AbilityEntry entry, boolean free) {
        AdminActionPacket packet = new AdminActionPacket(targetPlayerUUID,
                free ? AdminActionPacket.ActionType.ADD_ABILITY_FREE
                        : AdminActionPacket.ActionType.ADD_ABILITY_WITH_COST,
                entry.template.getId(), entry.level, free);
        NetworkHandler.sendToServer(packet);
        onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (filterBox != null && filterBox.isMouseOver(mouseX, mouseY)) {
            return false;
        }

        int filterBoxBottom = topPos + 30 + 18;
        int adjustedListTop = Math.max(LIST_TOP, filterBoxBottom - topPos + 5);

        if (mouseX >= leftPos + 8 && mouseX < leftPos + popupWidth - 8 &&
                mouseY >= topPos + adjustedListTop && mouseY < topPos + listBottom) {
            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = availableAbilities.stream()
                    .filter(e -> {
                        if (filterText.isEmpty())
                            return true;
                        String name = TextSanitizer.stripLegacyFormatting(e.template.getName()).toLowerCase();
                        String desc = TextSanitizer.stripLegacyFormatting(e.template.getDescription()).toLowerCase();
                        String levelStr = String.valueOf(e.level);
                        String levelText = "level " + levelStr;
                        return name.contains(filterText) || desc.contains(filterText)
                                || levelStr.contains(filterText) || levelText.contains(filterText);
                    })
                    .collect(Collectors.toList());

            int maxScroll = Math.max(0, filtered.size() * ITEM_HEIGHT - (listBottom - LIST_TOP));
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * 10));
            updateAbilityButtons();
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

    private static class AbilityEntry {
        final AbilityTemplate template;
        @SuppressWarnings("unused")
        final CharacterAbility existing;
        final int level;
        final int cost;
        final boolean isLevelUp;

        AbilityEntry(AbilityTemplate template, CharacterAbility existing, int level, int cost, boolean isLevelUp) {
            this.template = template;
            this.existing = existing;
            this.level = level;
            this.cost = cost;
            this.isLevelUp = isLevelUp;
        }
    }
}
