package net.wisienek.bellamod.client.gui.extensions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class AbilitiesStepContent {
    private final CharacterCreatorScreen screen;
    private final int leftPos;
    private final int topPos;
    private final int panelWidth;
    private final int panelHeight;

    private EditBox abilityFilterBox;
    private int scrollOffset = 0;
    private static final int ABILITY_ITEM_HEIGHT = 20;
    private AbilityTemplate hoveredAbility = null;

    private final Supplier<Map<String, Integer>> selectedAbilitiesGetter;
    private final Supplier<Integer> availablePointsGetter;
    private final Function<Integer, Integer> calculateTotalCost;
    private final BiFunction<AbilityTemplate, Integer, Integer> calculateCumulativeAbilityCost;
    private final Consumer<String> showErrorMessage;

    private final Runnable previousStepCallback;
    private final Runnable nextStepCallback;

    public AbilitiesStepContent(CharacterCreatorScreen screen, int leftPos, int topPos, int panelWidth,
            int panelHeight,
            Supplier<Map<String, Integer>> selectedAbilitiesGetter,
            Supplier<Integer> availablePointsGetter,
            Function<Integer, Integer> calculateTotalCost,
            BiFunction<AbilityTemplate, Integer, Integer> calculateCumulativeAbilityCost,
            Consumer<String> showErrorMessage,
            Runnable previousStepCallback, Runnable nextStepCallback) {
        this.screen = screen;
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
        this.selectedAbilitiesGetter = selectedAbilitiesGetter;
        this.availablePointsGetter = availablePointsGetter;
        this.calculateTotalCost = calculateTotalCost;
        this.calculateCumulativeAbilityCost = calculateCumulativeAbilityCost;
        this.showErrorMessage = showErrorMessage;
        this.previousStepCallback = previousStepCallback;
        this.nextStepCallback = nextStepCallback;
    }

    public void init() {
        scrollOffset = 0;
        Font font = Minecraft.getInstance().font;
        abilityFilterBox = new EditBox(font, leftPos + 20, topPos + 84, panelWidth - 40, 18,
                Component.translatable("bellamod.ability.selection.filter"));
        abilityFilterBox.setMaxLength(256);
        abilityFilterBox.setResponder(text -> {
            scrollOffset = 0;
        });
        screen.addPublicWidget(abilityFilterBox);

        Button backButton = Button
                .builder(Component.translatable("bellamod.character.creation.back"), b -> previousStepCallback.run())
                .bounds(leftPos + 20, topPos + panelHeight - 30, 80, 20).build();
        screen.addPublicWidget(backButton);

        Button nextButton = Button.builder(Component.translatable("bellamod.character.creation.next"),
                b -> nextStepCallback.run())
                .bounds(leftPos + panelWidth - 100, topPos + panelHeight - 30, 80, 20).build();
        screen.addPublicWidget(nextButton);
    }

    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        int infoY = topPos + 35;
        String descText = Component.translatable("bellamod.character.creation.abilities.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        for (FormattedCharSequence line : descLines) {
            g.drawString(font, line, leftPos + 20, infoY, 0xAAAAAA, false);
            infoY += font.lineHeight + 2;
        }

        String availablePointsText = Component
                .translatable("bellamod.character.creation.available_points", availablePointsGetter.get())
                .getString();
        g.drawString(font, availablePointsText, leftPos + 20, infoY + 4, 0xAAAAAA, false);
        infoY += font.lineHeight + 2;

        int remainingPoints = availablePointsGetter.get() - calculateTotalCost.apply(0);
        String pointsText = Component.translatable("bellamod.character.creation.remaining_points", remainingPoints)
                .getString();
        int pointsTextWidth = font.width(pointsText);
        g.drawString(font, pointsText, leftPos + panelWidth - 20 - pointsTextWidth, infoY + 4, 0x55FF55, false);
        infoY += 20;

        int listStartY = infoY + 29;
        int listBottom = topPos + panelHeight - 32;

        g.enableScissor(leftPos + 18, listStartY, leftPos + panelWidth - 18,
                listBottom);

        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        LocalPlayer player = Minecraft.getInstance().player;
        UUID playerUUID = player != null ? player.getUUID() : null;
        Collection<AbilityTemplate> abilities = manager.getAllForPlayer(playerUUID);
        List<AbilityTemplate> abilityList = new ArrayList<>(abilities);
        abilityList.removeIf(a -> !a.isAvailableAtCreation());

        String filterText = abilityFilterBox != null ? abilityFilterBox.getValue() : "";
        if (!filterText.isEmpty()) {
            String lowerFilter = filterText.toLowerCase();
            abilityList.removeIf(a -> {
                String name = TextSanitizer.stripLegacyFormatting(a.getName());
                String desc = TextSanitizer.stripLegacyFormatting(a.getDescription());
                return !name.toLowerCase().contains(lowerFilter) && !desc.toLowerCase().contains(lowerFilter);
            });
        }

        abilityList.sort(Comparator.comparing(a -> TextSanitizer.stripLegacyFormatting(a.getName()).toLowerCase()));

        Map<String, Integer> selectedAbilities = selectedAbilitiesGetter.get();
        hoveredAbility = null;
        int y = listStartY - scrollOffset;
        int index = 0;
        for (AbilityTemplate ability : abilityList) {
            if (y + ABILITY_ITEM_HEIGHT >= listStartY && y < listBottom) {
                boolean hasSelection = selectedAbilities.containsKey(ability.getId());
                int selectedLevel = selectedAbilities.getOrDefault(ability.getId(), 1);
                boolean isHovered = mouseX >= leftPos + 20 && mouseX < leftPos + panelWidth - 20 &&
                        mouseY >= y && mouseY < y + ABILITY_ITEM_HEIGHT;

                if (index % 2 == 0) {
                    g.fill(leftPos + 20, y, leftPos + panelWidth - 20, y + ABILITY_ITEM_HEIGHT, 0x1AFFFFFF);
                }

                if (isHovered) {
                    g.fill(leftPos + 20, y, leftPos + panelWidth - 20, y + ABILITY_ITEM_HEIGHT, 0x33FFFFFF);
                    hoveredAbility = ability;
                }

                if (hasSelection) {
                    g.fill(leftPos + 20, y, leftPos + panelWidth - 20, y + ABILITY_ITEM_HEIGHT, 0x335555FF);
                }

                String abilityName = TextSanitizer.stripLegacyFormatting(ability.getName());
                if (hasSelection) {
                    abilityName = Component.translatable("bellamod.ability.level", selectedLevel).getString() + " "
                            + abilityName;
                }
                int cost = hasSelection ? calculateCumulativeAbilityCost.apply(ability, selectedLevel)
                        : ability.calculateCost(1);
                int remaining = availablePointsGetter.get() - calculateTotalCost.apply(0);
                boolean canAfford = remaining >= cost;
                int nameColor = hasSelection ? 0xFF5555FF : (canAfford ? 0xFFFFFF : 0xFFAAAAAA);
                String costText = Component.translatable("bellamod.character.creation.cost_format", cost).getString();
                int costColor = canAfford ? 0xFF55FF55 : 0xFFFF5555;
                int costX = leftPos + panelWidth - 20 - font.width(costText);
                int nameMaxWidth = costX - (leftPos + 25) - 8;
                if (font.width(abilityName) > nameMaxWidth) {
                    abilityName = font.plainSubstrByWidth(abilityName, Math.max(12, nameMaxWidth - 8)) + "...";
                }
                g.drawString(font, abilityName, leftPos + 25, y + 4, nameColor, false);
                g.drawString(font, costText, costX, y + 4, costColor, false);
            }
            y += ABILITY_ITEM_HEIGHT;
            index++;
        }

        g.disableScissor();

        if (hoveredAbility != null) {
            List<Component> tooltip = new ArrayList<>();
            String desc = TextSanitizer.colorizeLegacy(hoveredAbility.getDescription());
            if (!desc.isEmpty()) {
                for (String line : desc.split("\n")) {
                    tooltip.add(Component.literal(line));
                }
            }

            Map<String, Integer> selectedAbilitiesMap = selectedAbilitiesGetter.get();
            int displayLevel = selectedAbilitiesMap.containsKey(hoveredAbility.getId())
                    ? selectedAbilitiesMap.get(hoveredAbility.getId())
                    : 1;

            int strength = hoveredAbility.calculateStrength(displayLevel);
            int agility = hoveredAbility.calculateAgility(displayLevel);
            int intelligence = hoveredAbility.calculateIntelligence(displayLevel);
            tooltip.addAll(net.wisienek.bellamod.client.gui.AbilityUiText.ruleLines(hoveredAbility));

            if (strength != 0 || agility != 0 || intelligence != 0) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_bonuses"));
                if (strength != 0) {
                    tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                            Component.translatable("bellamod.character.creation.strength").getString(),
                            strength > 0 ? "+" : "", strength));
                }
                if (agility != 0) {
                    tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                            Component.translatable("bellamod.character.creation.agility").getString(),
                            agility > 0 ? "+" : "", agility));
                }
                if (intelligence != 0) {
                    tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                            Component.translatable("bellamod.character.creation.intelligence").getString(),
                            intelligence > 0 ? "+" : "", intelligence));
                }
            }

            if (selectedAbilitiesMap.containsKey(hoveredAbility.getId())) {
                int level = selectedAbilitiesMap.get(hoveredAbility.getId());
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.selected_level", level));
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.click_to_change_level",
                        hoveredAbility.getCreationMaxLevel()));
                if (hoveredAbility.needsApproval(level)) {
                    tooltip.add(Component.translatable("bellamod.ability.access.request"));
                }
            } else {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.click_to_select"));
                if (hoveredAbility.needsApproval(1)) {
                    tooltip.add(Component.translatable("bellamod.ability.access.request"));
                }
            }
            g.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            Font font = Minecraft.getInstance().font;
            int infoY = topPos + 35;
            String descText = Component.translatable("bellamod.character.creation.abilities.description")
                    .getString();
            List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
            for (@SuppressWarnings("unused")
            FormattedCharSequence line : descLines) {
                infoY += font.lineHeight + 2;
            }
            infoY += font.lineHeight + 2;
            infoY += 20;
            int listStartY = infoY + 29;

            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            LocalPlayer player = Minecraft.getInstance().player;
            UUID playerUUID = player != null ? player.getUUID() : null;
            Collection<AbilityTemplate> abilities = manager.getAllForPlayer(playerUUID);
            List<AbilityTemplate> abilityList = new ArrayList<>(abilities);
            abilityList.removeIf(a -> !a.isAvailableAtCreation());

            String filterText = abilityFilterBox != null ? abilityFilterBox.getValue().toLowerCase() : "";
            if (!filterText.isEmpty()) {
                abilityList.removeIf(a -> {
                    String name = TextSanitizer.stripLegacyFormatting(a.getName()).toLowerCase();
                    String desc = TextSanitizer.stripLegacyFormatting(a.getDescription()).toLowerCase();
                    return !name.contains(filterText) && !desc.contains(filterText);
                });
            }

            abilityList.sort(
                    Comparator.comparing(a -> TextSanitizer.stripLegacyFormatting(a.getName()).toLowerCase()));

            Map<String, Integer> selectedAbilities = selectedAbilitiesGetter.get();
            int y = listStartY - scrollOffset;
            for (AbilityTemplate ability : abilityList) {
                if (mouseY >= y && mouseY < y + ABILITY_ITEM_HEIGHT) {
                    if (mouseX >= leftPos + 20 && mouseX < leftPos + panelWidth - 20) {
                        if (selectedAbilities.containsKey(ability.getId())) {
                            int currentLevel = selectedAbilities.get(ability.getId());
                            int creationMax = ability.getCreationMaxLevel();
                            int nextLevel = currentLevel < creationMax ? currentLevel + 1 : 1;
                            int cost = calculateCumulativeAbilityCost.apply(ability, nextLevel);
                            int remainingPoints = availablePointsGetter.get() - calculateTotalCost.apply(0);

                            int oldCost = calculateCumulativeAbilityCost.apply(ability, currentLevel);
                            int newRemaining = remainingPoints + oldCost;

                            if (newRemaining >= cost) {
                                selectedAbilities.put(ability.getId(), nextLevel);
                            } else {
                                selectedAbilities.remove(ability.getId());
                            }
                        } else {
                            int cost = calculateCumulativeAbilityCost.apply(ability, 1);
                            int remainingPoints = availablePointsGetter.get() - calculateTotalCost.apply(0);
                            if (remainingPoints >= cost) {
                                selectedAbilities.put(ability.getId(), 1);
                            } else {
                                showErrorMessage.accept(
                                        Component.translatable("bellamod.character.creation.insufficient_points")
                                                .getString());
                            }
                        }
                        return true;
                    }
                }
                y += ABILITY_ITEM_HEIGHT;
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        Font font = Minecraft.getInstance().font;
        int infoY = topPos + 35;
        String descText = Component.translatable("bellamod.character.creation.abilities.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        for (@SuppressWarnings("unused")
        FormattedCharSequence line : descLines) {
            infoY += font.lineHeight + 2;
        }
        int listStartY = infoY + 29;
        int listBottom = topPos + panelHeight - 32;

        if (mouseX >= leftPos + 18 && mouseX < leftPos + panelWidth - 18 &&
                mouseY >= listStartY && mouseY < listBottom) {
            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            LocalPlayer player = Minecraft.getInstance().player;
            UUID playerUUID = player != null ? player.getUUID() : null;
            Collection<AbilityTemplate> abilities = manager.getAllForPlayer(playerUUID);
            List<AbilityTemplate> abilityList = new ArrayList<>(abilities);
            abilityList.removeIf(a -> !a.isAvailableAtCreation());

            String filterText = abilityFilterBox != null ? abilityFilterBox.getValue().toLowerCase() : "";
            if (!filterText.isEmpty()) {
                abilityList.removeIf(a -> {
                    String name = TextSanitizer.stripLegacyFormatting(a.getName()).toLowerCase();
                    String desc = TextSanitizer.stripLegacyFormatting(a.getDescription()).toLowerCase();
                    return !name.contains(filterText) && !desc.contains(filterText);
                });
            }

            int maxScroll = Math.max(0,
                    abilityList.size() * ABILITY_ITEM_HEIGHT - (listBottom - listStartY));
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * 10));
            return true;
        }
        return false;
    }
}
