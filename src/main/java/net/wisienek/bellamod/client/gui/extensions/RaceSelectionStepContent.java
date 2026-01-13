package net.wisienek.bellamod.client.gui.extensions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class RaceSelectionStepContent {
    private final CharacterCreatorScreen screen;
    private final int leftPos;
    private final int topPos;
    private final int panelWidth;
    private final int panelHeight;

    private CycleButton<String> raceSelectionButton;
    private int scrollOffset = 0;
    private Button backButton;
    private Button nextButton;

    // State references
    private final Supplier<RaceTemplate> selectedRaceGetter;
    private final Consumer<RaceTemplate> selectedRaceSetter;
    private final Supplier<String> selectedRaceIdGetter;
    private final Consumer<String> selectedRaceIdSetter;
    private final Supplier<String> selectedSpecializationIdGetter;
    private final Consumer<String> selectedSpecializationIdSetter;
    private final Supplier<Set<String>> selectedAttributeIdsGetter;
    private final Supplier<Integer> availablePointsGetter;
    private final Function<Integer, Integer> calculateTotalCost;
    private final Consumer<String> showErrorMessage;

    private RaceSpecialization hoveredSpecialization = null;
    private RaceAttribute hoveredAttribute = null;

    private final Runnable previousStepCallback;
    private final Runnable nextStepCallback;

    public RaceSelectionStepContent(CharacterCreatorScreen screen, int leftPos, int topPos, int panelWidth,
            int panelHeight,
            Supplier<RaceTemplate> selectedRaceGetter, Consumer<RaceTemplate> selectedRaceSetter,
            Supplier<String> selectedRaceIdGetter, Consumer<String> selectedRaceIdSetter,
            Supplier<String> selectedSpecializationIdGetter, Consumer<String> selectedSpecializationIdSetter,
            Supplier<Set<String>> selectedAttributeIdsGetter,
            Supplier<Integer> availablePointsGetter,
            Function<Integer, Integer> calculateTotalCost,
            Consumer<String> showErrorMessage,
            Runnable previousStepCallback, Runnable nextStepCallback) {
        this.screen = screen;
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
        this.selectedRaceGetter = selectedRaceGetter;
        this.selectedRaceSetter = selectedRaceSetter;
        this.selectedRaceIdGetter = selectedRaceIdGetter;
        this.selectedRaceIdSetter = selectedRaceIdSetter;
        this.selectedSpecializationIdGetter = selectedSpecializationIdGetter;
        this.selectedSpecializationIdSetter = selectedSpecializationIdSetter;
        this.selectedAttributeIdsGetter = selectedAttributeIdsGetter;
        this.availablePointsGetter = availablePointsGetter;
        this.calculateTotalCost = calculateTotalCost;
        this.showErrorMessage = showErrorMessage;
        this.previousStepCallback = previousStepCallback;
        this.nextStepCallback = nextStepCallback;
    }

    public void init() {
        scrollOffset = 0;

        RaceTemplateManager manager = RaceTemplateManager.getInstance();
        Collection<RaceTemplate> races = manager.getAll();
        List<String> availableRaceIds = new ArrayList<>();
        List<RaceTemplate> raceList = new ArrayList<>(races);
        raceList.sort(Comparator.comparing(r -> TextSanitizer.stripLegacyFormatting(r.getName()).toLowerCase()));
        for (RaceTemplate race : raceList) {
            availableRaceIds.add(race.getId());
        }

        if (!availableRaceIds.isEmpty()) {
            availableRaceIds.add(0, "");
        }

        String currentRaceId = selectedRaceIdGetter.get() != null ? selectedRaceIdGetter.get() : "";
        if (!availableRaceIds.contains(currentRaceId)) {
            currentRaceId = "";
        }

        raceSelectionButton = CycleButton.<String>builder(raceId -> {
            if (raceId == null || raceId.isEmpty()) {
                return Component.translatable("bellamod.character.creation.race.none");
            }
            RaceTemplate race = manager.get(raceId);
            return race != null ? Component.literal(TextSanitizer.stripLegacyFormatting(race.getName()))
                    : Component.literal(raceId);
        })
                .withValues(availableRaceIds)
                .withInitialValue(currentRaceId)
                .create(leftPos + 20, topPos + 70, panelWidth - 40, 20,
                        Component.translatable("bellamod.character.creation.race"),
                        (button, raceId) -> {
                            if (raceId == null || raceId.isEmpty()) {
                                selectedRaceSetter.accept(null);
                                selectedRaceIdSetter.accept(null);
                                selectedSpecializationIdSetter.accept(null);
                                selectedAttributeIdsGetter.get().clear();
                            } else {
                                RaceTemplate race = manager.get(raceId);
                                if (race != null) {
                                    selectedRaceSetter.accept(race);
                                    selectedRaceIdSetter.accept(raceId);
                                    selectedSpecializationIdSetter.accept(null);
                                    selectedAttributeIdsGetter.get().clear();
                                    for (RaceAttribute negAttr : race.getNegativeAttributes()) {
                                        selectedAttributeIdsGetter.get().add(negAttr.getId());
                                    }
                                }
                            }
                            scrollOffset = 0;
                        });
        screen.addPublicWidget(raceSelectionButton);

        backButton = Button
                .builder(Component.translatable("bellamod.character.creation.back"), b -> previousStepCallback.run())
                .bounds(leftPos + 20, topPos + panelHeight - 30, 80, 20).build();
        screen.addPublicWidget(backButton);

        nextButton = Button.builder(Component.translatable("bellamod.character.creation.next"),
                b -> nextStepCallback.run())
                .bounds(leftPos + panelWidth - 100, topPos + panelHeight - 30, 80, 20).build();
        screen.addPublicWidget(nextButton);
    }

    public boolean handleButtonClick(double mouseX, double mouseY, int button) {
        if (backButton != null && backButton.isMouseOver(mouseX, mouseY)) {
            return backButton.mouseClicked(mouseX, mouseY, button);
        }
        if (nextButton != null && nextButton.isMouseOver(mouseX, mouseY)) {
            return nextButton.mouseClicked(mouseX, mouseY, button);
        }
        return false;
    }

    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        int infoY = topPos + 35;
        String descText = Component.translatable("bellamod.character.creation.race_selection.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        for (FormattedCharSequence line : descLines) {
            g.drawString(font, line, leftPos + 20, infoY, 0xAAAAAA, false);
            infoY += font.lineHeight + 2;
        }

        int remainingPoints = availablePointsGetter.get() - calculateTotalCost.apply(0);
        String pointsText = Component.translatable("bellamod.character.creation.remaining_points", remainingPoints)
                .getString();
        g.drawString(font, pointsText, leftPos + 20, infoY + 4, 0x55FF55, false);
        int detailAreaTop = infoY + 50;

        RaceTemplate selectedRace = selectedRaceGetter.get();
        if (selectedRace != null) {
            int detailAreaBottom = topPos + panelHeight - 35;

            g.enableScissor(leftPos + 18, detailAreaTop, leftPos + panelWidth - 18, detailAreaBottom);

            hoveredSpecialization = null;
            hoveredAttribute = null;

            int y = detailAreaTop - scrollOffset;

            if (y >= detailAreaTop - 12 && y < detailAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.creation.base_stats"),
                        leftPos + 20, y, 0xAAAAAA, false);
            }
            y += 12;

            if (y >= detailAreaTop - 12 && y < detailAreaBottom) {
                g.drawString(font,
                        Component.translatable("bellamod.character.creation.strength").getString() + ": "
                                + selectedRace.getBaseStrength(),
                        leftPos + 30, y, 0xFFFFFF, false);
                g.drawString(font,
                        Component.translatable("bellamod.character.creation.agility").getString() + ": "
                                + selectedRace.getBaseAgility(),
                        leftPos + 120, y, 0xFFFFFF, false);
                g.drawString(font,
                        Component.translatable("bellamod.character.creation.intelligence").getString() + ": "
                                + selectedRace.getBaseIntelligence(),
                        leftPos + 210, y, 0xFFFFFF, false);
            }
            y += 20;

            List<RaceSpecialization> specs = selectedRace.getSpecializations();
            if (!specs.isEmpty()) {
                if (y >= detailAreaTop - 12 && y < detailAreaBottom) {
                    g.drawString(font, Component.translatable("bellamod.character.creation.specializations"),
                            leftPos + 20, y, 0xAAAAAA, false);
                }
                y += 12;
                for (RaceSpecialization spec : specs) {
                    boolean isSelected = spec.getId().equals(selectedSpecializationIdGetter.get());
                    boolean isVisible = y >= detailAreaTop && y < detailAreaBottom;
                    boolean isHovered = isVisible && mouseX >= leftPos + 20 && mouseX < leftPos + panelWidth - 20 &&
                            mouseY >= y && mouseY < y + 14;

                    if (isHovered) {
                        hoveredSpecialization = spec;
                        if (y >= detailAreaTop && y + 12 < detailAreaBottom) {
                            g.fill(leftPos + 20, y - 2, leftPos + panelWidth - 20, y + 12, 0x33FFFFFF);
                        }
                    }

                    if (y >= detailAreaTop - 14 && y < detailAreaBottom) {
                        int specColor = isSelected ? 0xFF55FF55 : 0xFFFFFF;
                        String indicator = isSelected
                                ? Component.translatable("bellamod.character.creation.indicator.selected").getString()
                                : Component.translatable("bellamod.character.creation.indicator.unselected")
                                        .getString();
                        String specText = indicator + TextSanitizer.stripLegacyFormatting(spec.getName()) +
                                " "
                                + Component.translatable("bellamod.character.creation.cost_format", spec.getPuCost())
                                        .getString();
                        g.drawString(font, specText, leftPos + 30, y, specColor, false);
                    }
                    y += 14;
                }
            }

            // Positive attributes
            List<RaceAttribute> posAttrs = selectedRace.getPositiveAttributes();
            if (!posAttrs.isEmpty()) {
                y += 5;
                if (y >= detailAreaTop - 12 && y < detailAreaBottom) {
                    g.drawString(font, Component.translatable("bellamod.character.creation.positive_attributes"),
                            leftPos + 20, y, 0x55FF55, false);
                }
                y += 12;
                Set<String> selectedAttributeIds = selectedAttributeIdsGetter.get();
                for (RaceAttribute attr : posAttrs) {
                    boolean isSelected = selectedAttributeIds.contains(attr.getId());
                    boolean isVisible = y >= detailAreaTop && y < detailAreaBottom;
                    boolean isHovered = isVisible && mouseX >= leftPos + 20 && mouseX < leftPos + panelWidth - 20 &&
                            mouseY >= y && mouseY < y + 14;

                    if (isHovered) {
                        hoveredAttribute = attr;
                        if (y >= detailAreaTop && y + 12 < detailAreaBottom) {
                            g.fill(leftPos + 20, y - 2, leftPos + panelWidth - 20, y + 12, 0x33FFFFFF);
                        }
                    }

                    if (y >= detailAreaTop - 14 && y < detailAreaBottom) {
                        int attrColor = isSelected ? 0xFF55FF55 : 0xFFFFFF;
                        String indicator = isSelected
                                ? Component.translatable("bellamod.character.creation.indicator.selected").getString()
                                : Component.translatable("bellamod.character.creation.indicator.unselected")
                                        .getString();
                        String attrText = indicator + TextSanitizer.stripLegacyFormatting(attr.getName()) +
                                " "
                                + Component.translatable("bellamod.character.creation.cost_format", attr.getPuCost())
                                        .getString();
                        g.drawString(font, attrText, leftPos + 30, y, attrColor, false);
                    }
                    y += 14;
                }
            }

            // Negative attributes
            List<RaceAttribute> negAttrs = selectedRace.getNegativeAttributes();
            if (!negAttrs.isEmpty()) {
                y += 5;
                if (y >= detailAreaTop - 12 && y < detailAreaBottom) {
                    g.drawString(font, Component.translatable("bellamod.character.creation.negative_attributes"),
                            leftPos + 20, y, 0xFF5555, false);
                }
                y += 12;
                for (RaceAttribute attr : negAttrs) {
                    boolean isVisible = y >= detailAreaTop && y < detailAreaBottom;
                    boolean isHovered = isVisible && mouseX >= leftPos + 20 && mouseX < leftPos + panelWidth - 20 &&
                            mouseY >= y && mouseY < y + 14;

                    if (isHovered) {
                        hoveredAttribute = attr;
                        if (y >= detailAreaTop && y + 12 < detailAreaBottom) {
                            g.fill(leftPos + 20, y - 2, leftPos + panelWidth - 20, y + 12, 0x33FFFFFF);
                        }
                    }

                    if (y >= detailAreaTop - 14 && y < detailAreaBottom) {
                        String indicator = Component.translatable("bellamod.character.creation.indicator.selected")
                                .getString();
                        String attrText = indicator + TextSanitizer.stripLegacyFormatting(attr.getName()) +
                                " " + Component.translatable("bellamod.character.creation.mandatory_label").getString();
                        g.drawString(font, attrText, leftPos + 30, y, 0xFF5555, false);
                    }
                    y += 14;
                }
            }

            g.disableScissor();
        }

        if (hoveredSpecialization != null) {
            List<Component> tooltip = buildSpecializationTooltip(hoveredSpecialization);
            g.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
        }
        if (hoveredAttribute != null && hoveredSpecialization == null) {
            List<Component> tooltip = buildAttributeTooltip(hoveredAttribute);
            g.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            RaceTemplate selectedRace = selectedRaceGetter.get();
            if (selectedRace != null) {
                Font font = Minecraft.getInstance().font;
                int infoY = topPos + 35;
                String descText = Component.translatable("bellamod.character.creation.race_selection.description")
                        .getString();
                List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
                for (@SuppressWarnings("unused")
                FormattedCharSequence line : descLines) {
                    infoY += font.lineHeight + 2;
                }
                int detailAreaTop = infoY + 50;
                int detailAreaBottom = topPos + panelHeight - 35;

                if (mouseX < leftPos + 20 || mouseX >= leftPos + panelWidth - 20 ||
                        mouseY < detailAreaTop || mouseY >= detailAreaBottom) {
                    return false;
                }

                int y = detailAreaTop - scrollOffset;

                // Skip base stats (label + values)
                y += 12;
                y += 20;

                // Check specializations
                List<RaceSpecialization> specs = selectedRace.getSpecializations();
                if (!specs.isEmpty()) {
                    y += 12; // Skip label
                    for (RaceSpecialization spec : specs) {
                        if (mouseY >= y && mouseY < y + 14) {
                            String currentSpecId = selectedSpecializationIdGetter.get();
                            if (spec.getId().equals(currentSpecId)) {
                                selectedSpecializationIdSetter.accept(null);
                            } else {
                                int currentCost = calculateTotalCost.apply(0);
                                int newCost = currentCost;
                                if (currentSpecId != null) {
                                    for (RaceSpecialization oldSpec : specs) {
                                        if (oldSpec.getId().equals(currentSpecId)) {
                                            newCost -= oldSpec.getPuCost();
                                            break;
                                        }
                                    }
                                }
                                newCost += spec.getPuCost();
                                if (newCost <= availablePointsGetter.get()) {
                                    selectedSpecializationIdSetter.accept(spec.getId());
                                } else {
                                    showErrorMessage.accept(Component
                                            .translatable("bellamod.character.creation.insufficient_points")
                                            .getString());
                                }
                            }
                            return true;
                        }
                        y += 14;
                    }
                }

                // Check positive attributes
                List<RaceAttribute> posAttrs = selectedRace.getPositiveAttributes();
                if (!posAttrs.isEmpty()) {
                    y += 5; // Spacing
                    y += 12; // Skip label
                    Set<String> selectedAttributeIds = selectedAttributeIdsGetter.get();
                    for (RaceAttribute attr : posAttrs) {
                        if (mouseY >= y && mouseY < y + 14) {
                            if (selectedAttributeIds.contains(attr.getId())) {
                                selectedAttributeIds.remove(attr.getId());
                            } else {
                                int currentCost = calculateTotalCost.apply(0);
                                int newCost = currentCost + attr.getPuCost();
                                if (newCost <= availablePointsGetter.get()) {
                                    selectedAttributeIds.add(attr.getId());
                                } else {
                                    showErrorMessage.accept(Component
                                            .translatable("bellamod.character.creation.insufficient_points")
                                            .getString());
                                }
                            }
                            return true;
                        }
                        y += 14;
                    }
                }
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        Font font = Minecraft.getInstance().font;
        if (selectedRaceGetter.get() != null) {
            int infoY = topPos + 35;
            String descText = Component.translatable("bellamod.character.creation.race_selection.description")
                    .getString();
            List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
            for (@SuppressWarnings("unused")
            FormattedCharSequence line : descLines) {
                infoY += font.lineHeight + 2;
            }
            int detailAreaTop = infoY + 50;
            int detailAreaBottom = topPos + panelHeight - 35;

            if (mouseX >= leftPos + 18 && mouseX < leftPos + panelWidth - 18 &&
                    mouseY >= detailAreaTop && mouseY < detailAreaBottom) {
                int maxDetailScroll = Math.max(0, calculateRaceDetailHeight() - (detailAreaBottom - detailAreaTop));
                scrollOffset = (int) Math.max(0,
                        Math.min(maxDetailScroll, scrollOffset - delta * 10));
                return true;
            }
        }
        return false;
    }

    private int calculateRaceDetailHeight() {
        RaceTemplate selectedRace = selectedRaceGetter.get();
        if (selectedRace == null)
            return 0;

        int height = 15;
        height += 12;
        height += 12;
        height += 20;

        List<RaceSpecialization> specs = selectedRace.getSpecializations();
        if (!specs.isEmpty()) {
            height += 12;
            height += specs.size() * 14;
        }

        List<RaceAttribute> posAttrs = selectedRace.getPositiveAttributes();
        if (!posAttrs.isEmpty()) {
            height += 5;
            height += 12;
            height += posAttrs.size() * 14;
        }

        List<RaceAttribute> negAttrs = selectedRace.getNegativeAttributes();
        if (!negAttrs.isEmpty()) {
            height += 5;
            height += 12;
            height += negAttrs.size() * 14;
        }

        return height;
    }

    public boolean validate() {
        return selectedRaceGetter.get() != null;
    }

    public List<Component> buildSpecializationTooltip(RaceSpecialization spec) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(spec.getName()))
                .withStyle(style -> style.withBold(true)));

        String desc = TextSanitizer.colorizeLegacy(spec.getDescription());
        if (!desc.isEmpty()) {
            tooltip.add(Component.literal(desc));
        }

        tooltip.add(Component.translatable("bellamod.character.creation.tooltip.cost", spec.getPuCost()));

        if (spec.getStrengthBonus() != 0 || spec.getAgilityBonus() != 0 || spec.getIntelligenceBonus() != 0) {
            tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_bonuses"));
            if (spec.getStrengthBonus() != 0) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                        Component.translatable("bellamod.character.creation.strength").getString(),
                        spec.getStrengthBonus() > 0 ? "+" : "", spec.getStrengthBonus()));
            }
            if (spec.getAgilityBonus() != 0) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                        Component.translatable("bellamod.character.creation.agility").getString(),
                        spec.getAgilityBonus() > 0 ? "+" : "", spec.getAgilityBonus()));
            }
            if (spec.getIntelligenceBonus() != 0) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                        Component.translatable("bellamod.character.creation.intelligence").getString(),
                        spec.getIntelligenceBonus() > 0 ? "+" : "", spec.getIntelligenceBonus()));
            }
        }

        if (spec.getAbilities() != null && spec.getAbilities().length > 0) {
            tooltip.add(Component.translatable("bellamod.character.creation.tooltip.abilities"));
            for (String ability : spec.getAbilities()) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.bullet_item", ability));
            }
        }

        if (spec.getRestrictions() != null && spec.getRestrictions().length > 0) {
            tooltip.add(Component.translatable("bellamod.character.creation.tooltip.restrictions"));
            for (String restriction : spec.getRestrictions()) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.bullet_item", restriction));
            }
        }

        return tooltip;
    }

    public List<Component> buildAttributeTooltip(RaceAttribute attr) {
        List<Component> tooltip = new ArrayList<>();
        Component typeLabel = attr.isPositive()
                ? Component.translatable("bellamod.character.creation.tooltip.positive")
                : Component.translatable("bellamod.character.creation.tooltip.negative");
        tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(attr.getName()))
                .append(" (").append(typeLabel).append(")")
                .withStyle(style -> style.withBold(true)));

        String desc = TextSanitizer.colorizeLegacy(attr.getDescription());
        if (!desc.isEmpty()) {
            tooltip.add(Component.literal(desc));
        }

        if (attr.isPositive()) {
            tooltip.add(Component.translatable("bellamod.character.creation.tooltip.cost", attr.getPuCost()));
        } else {
            tooltip.add(Component.translatable("bellamod.character.creation.tooltip.mandatory"));
        }

        if (attr.getStrengthBonus() != 0 || attr.getAgilityBonus() != 0 || attr.getIntelligenceBonus() != 0) {
            tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_bonuses"));
            if (attr.getStrengthBonus() != 0) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                        Component.translatable("bellamod.character.creation.strength").getString(),
                        attr.getStrengthBonus() > 0 ? "+" : "", attr.getStrengthBonus()));
            }
            if (attr.getAgilityBonus() != 0) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                        Component.translatable("bellamod.character.creation.agility").getString(),
                        attr.getAgilityBonus() > 0 ? "+" : "", attr.getAgilityBonus()));
            }
            if (attr.getIntelligenceBonus() != 0) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.stat_value",
                        Component.translatable("bellamod.character.creation.intelligence").getString(),
                        attr.getIntelligenceBonus() > 0 ? "+" : "", attr.getIntelligenceBonus()));
            }
        }

        if (attr.getPrerequisites() != null && attr.getPrerequisites().length > 0) {
            tooltip.add(Component.translatable("bellamod.character.creation.tooltip.prerequisites"));
            for (String prereq : attr.getPrerequisites()) {
                tooltip.add(Component.translatable("bellamod.character.creation.tooltip.bullet_item", prereq));
            }
        }

        return tooltip;
    }
}
