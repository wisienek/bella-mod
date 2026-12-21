package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.AbilityUiText;
import net.wisienek.bellamod.data.AbilityStatus;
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

    private static final int POPUP_WIDTH = 350;
    private static final int POPUP_HEIGHT = 250;

    private final Screen parent;
    private final UUID targetPlayerUUID;
    private final int leftPos;
    private final int topPos;

    private EditBox filterBox;
    private List<AbilityEntry> availableAbilities = new ArrayList<>();
    private final List<Button> abilityButtons = new ArrayList<>();
    private int scrollOffset = 0;
    private int tickCounter = 0;
    private AbilityTemplate hoveredTemplate;
    private int hoveredX;
    private int hoveredY;
    private static final int ITEM_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private static final int LIST_BOTTOM = POPUP_HEIGHT - 30;
    private static final int REFRESH_INTERVAL = 20;

    public AdminAbilitySelectionScreen(Screen parent, UUID targetPlayerUUID) {
        super(Component.translatable("bellamod.admin.ability.selection.title"));
        this.parent = parent;
        this.targetPlayerUUID = targetPlayerUUID;
        Minecraft mc = Minecraft.getInstance();
        this.leftPos = (mc.getWindow().getGuiScaledWidth() - POPUP_WIDTH) / 2;
        this.topPos = (mc.getWindow().getGuiScaledHeight() - POPUP_HEIGHT) / 2;
    }

    @Override
    protected void init() {
        super.init();

        filterBox = new EditBox(Minecraft.getInstance().font, leftPos + 10, topPos + 30, POPUP_WIDTH - 20, 18,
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
                .bounds(leftPos + POPUP_WIDTH - 70, topPos + POPUP_HEIGHT - 25, 60, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.close")))
                .build();
        addRenderableWidget(closeButton);

        int buttonY = topPos + POPUP_HEIGHT - 25;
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
                if (maxApprovedLevel < template.getMaxLevel()) {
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
        int buttonX2 = leftPos + POPUP_WIDTH - 10 - buttonWidth;
        int buttonX1 = buttonX2 - buttonWidth - buttonSpacing;
        int buttonX3 = buttonX1 - buttonWidth - buttonSpacing;

        for (AbilityEntry entry : filtered) {
            if (y + ITEM_HEIGHT >= topPos + adjustedListTop && y < topPos + LIST_BOTTOM) {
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
                leftPos + POPUP_WIDTH + borderThickness, topPos, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos + POPUP_HEIGHT,
                leftPos + POPUP_WIDTH + borderThickness, topPos + POPUP_HEIGHT + borderThickness, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos,
                leftPos, topPos + POPUP_HEIGHT, darkGoldColor);
        g.fill(leftPos + POPUP_WIDTH, topPos,
                leftPos + POPUP_WIDTH + borderThickness, topPos + POPUP_HEIGHT, darkGoldColor);

        g.fill(leftPos - borderThickness + 1, topPos - borderThickness + 1,
                leftPos + POPUP_WIDTH + borderThickness - 1, topPos + 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + POPUP_HEIGHT - 1,
                leftPos + POPUP_WIDTH + borderThickness - 1, topPos + POPUP_HEIGHT + borderThickness - 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + 1,
                leftPos + 1, topPos + POPUP_HEIGHT - 1, goldColor);
        g.fill(leftPos + POPUP_WIDTH - 1, topPos + 1,
                leftPos + POPUP_WIDTH + borderThickness - 1, topPos + POPUP_HEIGHT - 1, goldColor);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + POPUP_WIDTH, topPos + POPUP_HEIGHT, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + POPUP_WIDTH - 1, topPos + POPUP_HEIGHT - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availableAP = data != null ? data.getAvailableSkillPoints() : 0;
        String apText = Component.translatable("bellamod.ability.selection.points_available", availableAP).getString();
        int apTextWidth = font.width(apText);
        g.drawString(font, apText, leftPos + POPUP_WIDTH - 10 - apTextWidth, topPos + 10, 0xFF55FF55, false);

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
        g.enableScissor(leftPos + 8, topPos + adjustedListTop, leftPos + POPUP_WIDTH - 8, topPos + LIST_BOTTOM);

        hoveredTemplate = null;
        int y = topPos + adjustedListTop - scrollOffset;
        if (filtered.isEmpty()) {
            String message = availableAbilities.isEmpty()
                    ? Component.translatable("bellamod.ability.selection.no_abilities").getString()
                    : Component.translatable("bellamod.ability.selection.no_matches").getString();
            g.drawString(font, message, leftPos + 10, topPos + adjustedListTop + 10, 0xAAAAAA, false);
        } else {
            for (AbilityEntry entry : filtered) {
                if (y + ITEM_HEIGHT >= topPos + adjustedListTop && y < topPos + LIST_BOTTOM) {
                    renderAbilityEntry(g, entry, leftPos + 10, y, mouseX, mouseY);
                }
                y += ITEM_HEIGHT;
            }
        }

        g.disableScissor();

        super.render(g, mouseX, mouseY, partialTick);

        if (hoveredTemplate != null) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(hoveredTemplate.getName())));
            if (hoveredTemplate.getDescription() != null && !hoveredTemplate.getDescription().isEmpty()) {
                tooltip.add(Component.literal(" "));
                tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(hoveredTemplate.getDescription())));
            }
            tooltip.addAll(AbilityUiText.ruleLines(hoveredTemplate));
            g.renderTooltip(font, tooltip, java.util.Optional.empty(), hoveredX, hoveredY);
        }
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
        int buttonX2 = leftPos + POPUP_WIDTH - 10 - buttonWidth;
        int buttonX1 = buttonX2 - buttonWidth - buttonSpacing;

        String costText = entry.cost + " "
                + Component.translatable("bellamod.character.creation.points_unit").getString();
        int costTextWidth = font.width(costText);
        int costX = buttonX1 - costTextWidth - 10;

        int nameMaxWidth = costX - x - 10;

        boolean hovered = mouseX >= x && mouseX < costX && mouseY >= y && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, costX, y + ITEM_HEIGHT, 0x33FFFFFF);
            hoveredTemplate = template;
            hoveredX = mouseX;
            hoveredY = mouseY;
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

        if (mouseX >= leftPos + 8 && mouseX < leftPos + POPUP_WIDTH - 8 &&
                mouseY >= topPos + adjustedListTop && mouseY < topPos + LIST_BOTTOM) {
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

            int maxScroll = Math.max(0, filtered.size() * ITEM_HEIGHT - (LIST_BOTTOM - LIST_TOP));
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
