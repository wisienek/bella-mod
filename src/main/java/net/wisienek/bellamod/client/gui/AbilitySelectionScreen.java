package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.player.LocalPlayer;
import net.wisienek.bellamod.client.AbilityRequestCache;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestAbilityPacket;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AbilitySelectionScreen extends Screen {

    private static final int POPUP_WIDTH = 300;
    private static final int POPUP_HEIGHT = 200;

    private final Screen parent;
    private final int leftPos;
    private final int topPos;

    private EditBox filterBox;
    private List<AbilityEntry> availableAbilities = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ITEM_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private static final int LIST_BOTTOM = POPUP_HEIGHT - 30;
    private AbilityEntry hoveredEntry = null;
    private int hoveredX = 0;
    private int hoveredY = 0;
    private String errorMessage = null;
    private int errorMessageTimer = 0;
    private Integer hoveredLegendColor = null;
    private int hoveredLegendX = 0;
    private int hoveredLegendY = 0;

    private static final int LEGEND_SQUARE_SIZE = 12;
    private static final int LEGEND_SQUARE_SPACING = 14;
    private static final int LEGEND_MARGIN = 5;

    public AbilitySelectionScreen(Screen parent) {
        super(Component.translatable("bellamod.ability.selection.title"));
        this.parent = parent;
        Minecraft mc = Minecraft.getInstance();
        this.leftPos = (mc.getWindow().getGuiScaledWidth() - POPUP_WIDTH) / 2;
        this.topPos = (mc.getWindow().getGuiScaledHeight() - POPUP_HEIGHT) / 2;
    }

    @Override
    protected void init() {
        super.init();

        AbilityRequestCache.getInstance().clearExpired();

        filterBox = new EditBox(Minecraft.getInstance().font, leftPos + 10, topPos + 30, POPUP_WIDTH - 20, 18,
                Component.translatable("bellamod.ability.selection.filter"));
        filterBox.setMaxLength(256);
        filterBox.setResponder(text -> {
            scrollOffset = 0;
            updateFilteredAbilities();
        });
        addRenderableWidget(filterBox);

        Button closeButton = Button.builder(Component.translatable("bellamod.gui.close"), b -> onClose())
                .bounds(leftPos + POPUP_WIDTH - 70, topPos + POPUP_HEIGHT - 25, 60, 18).build();
        addRenderableWidget(closeButton);

        updateAvailableAbilities();
        updateFilteredAbilities();
    }

    private void updateAvailableAbilities() {
        availableAbilities.clear();
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        if (data == null) {
            net.wisienek.bellamod.BellaMod.LOGGER.warn("No character data available for ability selection");
            return;
        }

        List<CharacterAbility> playerAbilities = data.getAbilities();
        if (playerAbilities == null)
            playerAbilities = List.of();

        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        Collection<AbilityTemplate> allTemplates = manager.getAll();

        net.wisienek.bellamod.BellaMod.LOGGER.info("Loading abilities: {} templates found", allTemplates.size());

        if (allTemplates.isEmpty()) {
            net.wisienek.bellamod.BellaMod.LOGGER
                    .warn("No ability templates loaded! Check if datapacks are loaded correctly.");
            return;
        }

        for (AbilityTemplate template : allTemplates) {
            CharacterAbility existing = playerAbilities.stream()
                    .filter(a -> template.getId().equals(getTemplateId(a)))
                    .findFirst()
                    .orElse(null);

            if (existing != null) {
                int currentLevel = getLevel(existing);
                if (currentLevel < 5) {
                    int nextLevel = currentLevel + 1;
                    int cost = template.calculateCost(nextLevel);
                    availableAbilities.add(new AbilityEntry(template, existing, nextLevel, cost, true));
                }
            } else {
                int cost = template.calculateCost(1);
                availableAbilities.add(new AbilityEntry(template, null, 1, cost, false));
            }
        }

        availableAbilities.sort(Comparator.comparing(e -> e.template.getName().toLowerCase()));
        net.wisienek.bellamod.BellaMod.LOGGER.info("Available abilities: {} entries", availableAbilities.size());
    }

    private void updateFilteredAbilities() {
    }

    private String getTemplateId(CharacterAbility ability) {
        try {
            return (String) ability.getClass().getMethod("getTemplateId").invoke(ability);
        } catch (Exception e) {
            return "";
        }
    }

    private int getLevel(CharacterAbility ability) {
        try {
            return (int) ability.getClass().getMethod("getLevel").invoke(ability);
        } catch (Exception e) {
            return 1;
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + POPUP_WIDTH, topPos + POPUP_HEIGHT, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + POPUP_WIDTH - 1, topPos + POPUP_HEIGHT - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availablePoints = data != null ? data.getAvailableSkillPoints() : 0;
        String pointsText = Component.translatable("bellamod.ability.selection.points_available", availablePoints)
                .getString();
        int pointsTextX = leftPos + POPUP_WIDTH - font.width(pointsText) - 10;
        g.drawString(font, pointsText, pointsTextX, topPos + 10, 0xFFFFFF, false);

        String filterText = filterBox.getValue().toLowerCase();
        List<AbilityEntry> filtered = availableAbilities.stream()
                .filter(e -> {
                    if (filterText.isEmpty())
                        return true;
                    String name = e.template.getName().toLowerCase();
                    String desc = e.template.getDescription().toLowerCase();
                    return name.contains(filterText) || desc.contains(filterText);
                })
                .collect(Collectors.toList());

        hoveredEntry = null;

        g.enableScissor(leftPos + 8, topPos + LIST_TOP, leftPos + POPUP_WIDTH - 8, topPos + LIST_BOTTOM);

        int y = topPos + LIST_TOP - scrollOffset;
        if (filtered.isEmpty()) {
            String message = availableAbilities.isEmpty()
                    ? Component.translatable("bellamod.ability.selection.no_abilities").getString()
                    : Component.translatable("bellamod.ability.selection.no_matches").getString();
            g.drawString(font, message, leftPos + 10, topPos + LIST_TOP + 10, 0xAAAAAA, false);
        } else {
            for (AbilityEntry entry : filtered) {
                if (y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + LIST_BOTTOM) {
                    renderAbilityEntry(g, entry, leftPos + 10, y, mouseX, mouseY);
                }
                y += ITEM_HEIGHT;
            }
        }

        g.disableScissor();

        renderLegend(g, mouseX, mouseY);

        // Render error message if any
        if (errorMessage != null && errorMessageTimer > 0) {
            int errorY = topPos + POPUP_HEIGHT - 45;
            int errorWidth = font.width(errorMessage);
            int errorX = leftPos + (POPUP_WIDTH - errorWidth) / 2;
            g.fill(errorX - 2, errorY - 1, errorX + errorWidth + 2, errorY + 9, 0xCC000000);
            g.drawString(font, errorMessage, errorX, errorY, 0xFFFF5555, false);
            errorMessageTimer--;
            if (errorMessageTimer <= 0) {
                errorMessage = null;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);

        if (hoveredEntry != null) {
            List<Component> tooltip = new ArrayList<>();
            String description = hoveredEntry.template.getDescription();
            if (!description.isEmpty()) {
                List<Component> wrappedLines = wrapTooltipText(description);
                tooltip.addAll(wrappedLines);
            }
            if (hoveredEntry.isLevelUp) {
                tooltip.add(Component.translatable("bellamod.ability.selection.level_up"));
            }
            g.renderTooltip(font, tooltip, java.util.Optional.empty(), hoveredX, hoveredY);
        }

        if (hoveredLegendColor != null) {
            Component tooltipText = getLegendTooltip(hoveredLegendColor);
            if (tooltipText != null) {
                List<Component> tooltip = wrapTooltipText(tooltipText.getString());
                g.renderTooltip(font, tooltip, java.util.Optional.empty(), hoveredLegendX, hoveredLegendY);
            }
        }
    }

    private void renderAbilityEntry(GuiGraphics g, AbilityEntry entry, int x, int y, int mouseX, int mouseY) {
        AbilityTemplate template = entry.template;
        boolean isLevelUp = entry.isLevelUp;
        int level = entry.level;
        int cost = entry.cost;

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availablePoints = data != null ? data.getAvailableSkillPoints() : 0;
        boolean canAfford = availablePoints >= cost;

        AbilityStatus status = getAbilityStatus(entry);
        int nameColor = getAbilityNameColor(entry, status, canAfford);

        boolean hovered = mouseX >= x && mouseX < x + POPUP_WIDTH - 20 && mouseY >= y && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, x + POPUP_WIDTH - 20, y + ITEM_HEIGHT, 0x33FFFFFF);
            if (!template.getDescription().isEmpty()) {
                hoveredEntry = entry;
                hoveredX = mouseX;
                hoveredY = mouseY;
            }
        }

        String name = template.getName();
        if (isLevelUp) {
            name += " (Level " + level + ")";
        }
        g.drawString(font, name, x, y + 4, nameColor, false);

        String costText = cost + " PU";
        int costX = x + POPUP_WIDTH - 80;
        int costColor = canAfford ? 0xFF55FF55 : 0xFFFF5555;
        g.drawString(font, costText, costX, y + 4, costColor, false);
    }

    private AbilityStatus getAbilityStatus(AbilityEntry entry) {
        if (entry.existing != null) {
            try {
                return (AbilityStatus) entry.existing.getClass().getMethod("getStatus").invoke(entry.existing);
            } catch (Exception e) {
                return net.wisienek.bellamod.data.AbilityStatus.PENDING;
            }
        }
        return null;
    }

    private int getAbilityNameColor(AbilityEntry entry, AbilityStatus status, boolean canAfford) {
        // First check if player already has this ability (approved)
        if (status == net.wisienek.bellamod.data.AbilityStatus.APPROVED) {
            return 0xFF5555FF; // Blue - already have
        }

        // Check if it's awaiting approval (pending)
        if (status == net.wisienek.bellamod.data.AbilityStatus.PENDING) {
            return 0xFFFFFF55; // Yellow - awaiting approval
        }

        // Check if player cannot afford it
        if (!canAfford) {
            return 0xFF888888; // Gray - cannot afford
        }

        // Check if it was recently requested
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            AbilityRequestCache cache = AbilityRequestCache.getInstance();
            if (cache.hasRecentRequest(player.getUUID(), entry.template.getId())) {
                return 0xFFFFFF55; // Yellow - recently requested
            }
        }

        // Default - available and affordable
        return 0xFFFFFF; // White - default/available
    }

    private void renderLegend(GuiGraphics g, int mouseX, int mouseY) {
        int legendX = leftPos - LEGEND_SQUARE_SIZE - LEGEND_MARGIN;
        int legendStartY = topPos + LIST_TOP;

        LegendEntry[] legendEntries = {
                new LegendEntry(0xFFFFFF), // White - Available
                new LegendEntry(0xFF5555FF), // Blue - Already have
                new LegendEntry(0xFFFFFF55), // Yellow - Awaiting/Recently requested
                new LegendEntry(0xFF888888) // Gray - Cannot afford
        };

        hoveredLegendColor = null;

        for (int i = 0; i < legendEntries.length; i++) {
            int squareY = legendStartY + i * LEGEND_SQUARE_SPACING;
            int squareX = legendX;

            g.fill(squareX, squareY, squareX + LEGEND_SQUARE_SIZE, squareY + LEGEND_SQUARE_SIZE, 0xFF000000);
            g.fill(squareX + 1, squareY + 1, squareX + LEGEND_SQUARE_SIZE - 1, squareY + LEGEND_SQUARE_SIZE - 1,
                    legendEntries[i].color | 0xFF000000);

            if (mouseX >= squareX && mouseX < squareX + LEGEND_SQUARE_SIZE &&
                    mouseY >= squareY && mouseY < squareY + LEGEND_SQUARE_SIZE) {
                hoveredLegendColor = legendEntries[i].color;
                hoveredLegendX = mouseX;
                hoveredLegendY = mouseY;
            }
        }
    }

    private Component getLegendTooltip(int color) {
        if (color == 0xFFFFFF) {
            return Component.translatable("bellamod.ability.selection.legend.white");
        } else if (color == 0xFF5555FF) {
            return Component.translatable("bellamod.ability.selection.legend.blue");
        } else if (color == 0xFFFFFF55) {
            return Component.translatable("bellamod.ability.selection.legend.yellow");
        } else if (color == 0xFF888888) {
            return Component.translatable("bellamod.ability.selection.legend.gray");
        }
        return null;
    }

    private List<Component> wrapTooltipText(String text) {
        List<Component> lines = new ArrayList<>();
        int maxWidth = 200;

        if (text == null || text.isEmpty()) {
            return lines;
        }

        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            int wordWidth = font.width(word);
            if (wordWidth > maxWidth) {
                if (!currentLine.isEmpty()) {
                    lines.add(Component.literal(currentLine.toString()));
                    currentLine = new StringBuilder();
                }
                String remainingWord = word;
                while (!remainingWord.isEmpty()) {
                    StringBuilder wordLine = new StringBuilder();
                    for (int i = 0; i < remainingWord.length(); i++) {
                        char c = remainingWord.charAt(i);
                        String testChar = wordLine.toString() + c;
                        if (font.width(testChar) > maxWidth && !wordLine.isEmpty()) {
                            lines.add(Component.literal(wordLine.toString()));
                            remainingWord = remainingWord.substring(i);
                            wordLine = new StringBuilder();
                            i = -1;
                        } else {
                            wordLine.append(c);
                        }
                    }
                    if (!wordLine.isEmpty()) {
                        currentLine = wordLine;
                        remainingWord = "";
                    }
                }
            } else {
                String testLine = currentLine.isEmpty() ? word : currentLine + " " + word;
                int width = font.width(testLine);

                if (width > maxWidth && !currentLine.isEmpty()) {
                    lines.add(Component.literal(currentLine.toString()));
                    currentLine = new StringBuilder(word);
                } else {
                    currentLine = new StringBuilder(testLine);
                }
            }
        }

        if (!currentLine.isEmpty()) {
            lines.add(Component.literal(currentLine.toString()));
        }

        return lines;
    }

    private static class LegendEntry {
        final int color;

        LegendEntry(int color) {
            this.color = color;
        }
    }

    private void showErrorMessage(String message) {
        this.errorMessage = message;
        this.errorMessageTimer = 100;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;

        if (button == 0) {
            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = availableAbilities.stream()
                    .filter(e -> {
                        if (filterText.isEmpty())
                            return true;
                        String name = e.template.getName().toLowerCase();
                        String desc = e.template.getDescription().toLowerCase();
                        return name.contains(filterText) || desc.contains(filterText);
                    })
                    .collect(Collectors.toList());

            int y = topPos + LIST_TOP - scrollOffset;
            for (AbilityEntry entry : filtered) {
                if (mouseY >= y && mouseY < y + ITEM_HEIGHT) {
                    if (mouseX >= leftPos + 10 && mouseX < leftPos + POPUP_WIDTH - 10) {
                        requestAbility(entry);
                        return true;
                    }
                }
                y += ITEM_HEIGHT;
            }
        }

        return false;
    }

    private void requestAbility(AbilityEntry entry) {
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        if (data == null)
            return;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return;

        int availablePoints = data.getAvailableSkillPoints();
        if (availablePoints < entry.cost) {
            showErrorMessage(Component.translatable("bellamod.ability.selection.error.insufficient_points",
                    entry.cost, availablePoints).getString());
            return;
        }

        AbilityRequestCache cache = AbilityRequestCache.getInstance();
        if (cache.hasRecentRequest(player.getUUID(), entry.template.getId())) {
            showErrorMessage(Component.translatable("bellamod.ability.selection.error.recently_requested").getString());
            return;
        }

        NetworkHandler.sendToServer(
                new RequestAbilityPacket(entry.template.getId(), entry.level, entry.isLevelUp));

        cache.addRequest(player.getUUID(), entry.template.getId(), entry.level, entry.isLevelUp);

        onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= leftPos + 8 && mouseX < leftPos + POPUP_WIDTH - 8 &&
                mouseY >= topPos + LIST_TOP && mouseY < topPos + LIST_BOTTOM) {
            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = availableAbilities.stream()
                    .filter(e -> {
                        if (filterText.isEmpty())
                            return true;
                        String name = e.template.getName().toLowerCase();
                        String desc = e.template.getDescription().toLowerCase();
                        return name.contains(filterText) || desc.contains(filterText);
                    })
                    .collect(Collectors.toList());

            int maxScroll = Math.max(0, filtered.size() * ITEM_HEIGHT - (LIST_BOTTOM - LIST_TOP));
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * 10));
            return true;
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

    private static class AbilityEntry {
        final AbilityTemplate template;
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
