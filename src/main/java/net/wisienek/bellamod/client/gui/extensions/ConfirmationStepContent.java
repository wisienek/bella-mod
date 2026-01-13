package net.wisienek.bellamod.client.gui.extensions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.Map;
import java.util.Optional;

public class ConfirmationStepContent {
    private final CharacterCreatorScreen screen;
    private final int leftPos;
    private final int topPos;
    private final int panelWidth;
    private final int panelHeight;

    private int scrollOffset = 0;
    private final List<LinkArea> linkAreas = new ArrayList<>();
    private TooltipInfo pendingTooltip = null;
    private Button backButton;
    private Button confirmButton;

    private final Supplier<String> nameGetter;
    private final Supplier<String> lastnameGetter;
    private final Supplier<String> ageGetter;
    private final Supplier<String> looksAgeGetter;
    private final Supplier<String> dateOfBirthGetter;
    private final Supplier<String> forumUrlGetter;
    private final Supplier<String> descriptionGetter;
    private final Supplier<String> personalityGetter;
    private final Supplier<String> appearanceGetter;
    private final Supplier<String> oocNotesGetter;

    private final Supplier<RaceTemplate> selectedRaceGetter;
    private final Supplier<String> selectedSpecializationIdGetter;
    private final Supplier<Set<String>> selectedAttributeIdsGetter;

    private final Supplier<Map<String, Integer>> selectedAbilitiesGetter;

    private final Function<Integer, Integer> calculateTotalCost;
    private final BiFunction<AbilityTemplate, Integer, Integer> calculateCumulativeAbilityCost;
    private final BiFunction<RaceSpecialization, Void, List<Component>> buildSpecializationTooltip;
    private final BiFunction<RaceAttribute, Void, List<Component>> buildAttributeTooltip;

    private final Runnable previousStepCallback;
    private final Runnable submitCallback;

    public ConfirmationStepContent(CharacterCreatorScreen screen, int leftPos, int topPos, int panelWidth,
            int panelHeight,
            Supplier<String> nameGetter, Supplier<String> lastnameGetter, Supplier<String> ageGetter,
            Supplier<String> looksAgeGetter, Supplier<String> dateOfBirthGetter, Supplier<String> forumUrlGetter,
            Supplier<String> descriptionGetter, Supplier<String> personalityGetter, Supplier<String> appearanceGetter,
            Supplier<String> oocNotesGetter,
            Supplier<RaceTemplate> selectedRaceGetter, Supplier<String> selectedSpecializationIdGetter,
            Supplier<Set<String>> selectedAttributeIdsGetter,
            Supplier<Map<String, Integer>> selectedAbilitiesGetter,
            Function<Integer, Integer> calculateTotalCost,
            BiFunction<AbilityTemplate, Integer, Integer> calculateCumulativeAbilityCost,
            BiFunction<RaceSpecialization, Void, List<Component>> buildSpecializationTooltip,
            BiFunction<RaceAttribute, Void, List<Component>> buildAttributeTooltip,
            Runnable previousStepCallback, Runnable submitCallback) {
        this.screen = screen;
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
        this.nameGetter = nameGetter;
        this.lastnameGetter = lastnameGetter;
        this.ageGetter = ageGetter;
        this.looksAgeGetter = looksAgeGetter;
        this.dateOfBirthGetter = dateOfBirthGetter;
        this.forumUrlGetter = forumUrlGetter;
        this.descriptionGetter = descriptionGetter;
        this.personalityGetter = personalityGetter;
        this.appearanceGetter = appearanceGetter;
        this.oocNotesGetter = oocNotesGetter;
        this.selectedRaceGetter = selectedRaceGetter;
        this.selectedSpecializationIdGetter = selectedSpecializationIdGetter;
        this.selectedAttributeIdsGetter = selectedAttributeIdsGetter;
        this.selectedAbilitiesGetter = selectedAbilitiesGetter;
        this.calculateTotalCost = calculateTotalCost;
        this.calculateCumulativeAbilityCost = calculateCumulativeAbilityCost;
        this.buildSpecializationTooltip = buildSpecializationTooltip;
        this.buildAttributeTooltip = buildAttributeTooltip;
        this.previousStepCallback = previousStepCallback;
        this.submitCallback = submitCallback;
    }

    public void init() {
        scrollOffset = 0;
        linkAreas.clear();

        backButton = Button
                .builder(Component.translatable("bellamod.character.creation.back"), b -> previousStepCallback.run())
                .bounds(leftPos + 20, topPos + panelHeight - 30, 80, 20).build();
        screen.addPublicWidget(backButton);

        confirmButton = Button
                .builder(Component.translatable("bellamod.character.creation.confirm"), b -> submitCallback.run())
                .bounds(leftPos + panelWidth - 100, topPos + panelHeight - 30, 80, 20).build();
        screen.addPublicWidget(confirmButton);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (backButton != null && backButton.isMouseOver(mouseX, mouseY)) {
            return backButton.mouseClicked(mouseX, mouseY, button);
        }
        if (confirmButton != null && confirmButton.isMouseOver(mouseX, mouseY)) {
            return confirmButton.mouseClicked(mouseX, mouseY, button);
        }
        return false;
    }

    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        int scrollAreaTop = topPos + 40;
        int scrollAreaBottom = topPos + panelHeight - 35;

        pendingTooltip = null;

        g.enableScissor(leftPos + 18, scrollAreaTop, leftPos + panelWidth - 18, scrollAreaBottom);

        int infoY = scrollAreaTop - scrollOffset;
        String descText = Component.translatable("bellamod.character.creation.confirmation.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        for (FormattedCharSequence line : descLines) {
            if (infoY >= scrollAreaTop - font.lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, line, leftPos + 20, infoY, 0xFFFF55, false);
            }
            infoY += font.lineHeight + 2;
        }

        infoY += 8;
        int lineHeight = font.lineHeight + 2;
        int sectionSpacing = 6;

        if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
            g.drawString(font, Component.translatable("bellamod.character.creation.step.generic_info"),
                    leftPos + 20, infoY, 0xFFAAAAAA, false);
        }
        infoY += lineHeight + 2;

        String name = nameGetter.get();
        String lastname = lastnameGetter.get();
        String fullName = name + (lastname.isEmpty() ? "" : " " + lastname);
        if (!fullName.trim().isEmpty()) {
            String formattedName = TextSanitizer.applyFormattingCodes(fullName);
            List<FormattedCharSequence> nameLines = font.split(
                    Component.literal(
                            Component.translatable("bellamod.character.creation.name").getString() + ": "
                                    + formattedName),
                    panelWidth - 40);
            for (FormattedCharSequence line : nameLines) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    g.drawString(font, line, leftPos + 30, infoY, 0xFFFFFF, false);
                }
                infoY += lineHeight;
            }
        }

        String ageText = ageGetter.get();
        if (!ageText.isEmpty()) {
            String looksAgeText = looksAgeGetter.get();
            String ageDisplay = ageText;
            if (!looksAgeText.isEmpty() && !looksAgeText.equals(ageText)) {
                ageDisplay += " (" + Component.translatable("bellamod.character.creation.looks_age").getString() + ": "
                        + looksAgeText + ")";
            }
            List<FormattedCharSequence> ageLines = font.split(
                    Component.literal(
                            Component.translatable("bellamod.character.creation.age").getString() + ": " + ageDisplay),
                    panelWidth - 40);
            for (FormattedCharSequence line : ageLines) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    g.drawString(font, line, leftPos + 30, infoY, 0xFFFFFF, false);
                }
                infoY += lineHeight;
            }
        }

        String dateOfBirth = dateOfBirthGetter.get();
        if (!dateOfBirth.isEmpty()) {
            List<FormattedCharSequence> dobLines = font.split(
                    Component.literal(Component.translatable("bellamod.character.creation.date_of_birth").getString()
                            + ": " + dateOfBirth),
                    panelWidth - 40);
            for (FormattedCharSequence line : dobLines) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    g.drawString(font, line, leftPos + 30, infoY, 0xFFFFFF, false);
                }
                infoY += lineHeight;
            }
        }

        String forumUrl = forumUrlGetter.get();
        if (!forumUrl.isEmpty()) {
            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.creation.forum_character_sheet_url"),
                        leftPos + 30, infoY, 0xA0A0A0, false);
            }
            infoY += lineHeight;

            boolean isLink = TextSanitizer.isLikelyUrl(forumUrl);
            String formatted = TextSanitizer.applyFormattingCodes(forumUrl);
            Component urlComp = isLink
                    ? Component.literal(formatted)
                            .withStyle(Style.EMPTY.withUnderlined(true).withColor(ChatFormatting.BLUE))
                    : Component.literal(formatted);
            List<FormattedCharSequence> urlLines = font.split(urlComp, panelWidth - 50);
            for (FormattedCharSequence line : urlLines) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    int lineWidth = font.width(line);
                    int textColor = isLink ? 0xFF0088FF : 0xFFFFFF;
                    g.drawString(font, line, leftPos + 40, infoY, textColor, false);

                    if (isLink) {
                        int iconSize = 16;
                        int iconX = leftPos + 40 + lineWidth + 4;
                        int iconY = infoY + (lineHeight - iconSize) / 2;
                        ItemStack linkIcon = new ItemStack(Items.PAPER);
                        g.renderItem(linkIcon, iconX, iconY);
                        g.renderItemDecorations(font, linkIcon, iconX, iconY);
                        linkAreas.add(new LinkArea(leftPos + 40, infoY, iconX + iconSize + 4,
                                infoY + lineHeight, forumUrl.trim()));
                    }
                }
                infoY += lineHeight;
            }
        }

        String description = descriptionGetter.get();
        if (!description.trim().isEmpty()) {
            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.profile.label.description"),
                        leftPos + 30, infoY, 0xA0A0A0, false);
            }
            infoY += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(description);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    paraLines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
                }
                for (FormattedCharSequence line : paraLines) {
                    if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                        g.drawString(font, line, leftPos + 40, infoY, 0xFFFFFF, false);
                    }
                    infoY += lineHeight;
                }
            }
        }

        String personality = personalityGetter.get();
        if (!personality.trim().isEmpty()) {
            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.profile.label.personality"),
                        leftPos + 30, infoY, 0xA0A0A0, false);
            }
            infoY += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(personality);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    paraLines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
                }
                for (FormattedCharSequence line : paraLines) {
                    if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                        g.drawString(font, line, leftPos + 40, infoY, 0xFFFFFF, false);
                    }
                    infoY += lineHeight;
                }
            }
        }

        String appearance = appearanceGetter.get();
        if (!appearance.trim().isEmpty()) {
            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.profile.label.appearance"),
                        leftPos + 30, infoY, 0xA0A0A0, false);
            }
            infoY += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(appearance);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    paraLines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
                }
                for (FormattedCharSequence line : paraLines) {
                    if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                        g.drawString(font, line, leftPos + 40, infoY, 0xFFFFFF, false);
                    }
                    infoY += lineHeight;
                }
            }
        }

        String oocNotes = oocNotesGetter.get();
        if (!oocNotes.trim().isEmpty()) {
            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.profile.label.ooc_notes"),
                        leftPos + 30, infoY, 0xA0A0A0, false);
            }
            infoY += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(oocNotes);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    paraLines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
                }
                for (FormattedCharSequence line : paraLines) {
                    if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                        g.drawString(font, line, leftPos + 40, infoY, 0xFFFFFF, false);
                    }
                    infoY += lineHeight;
                }
            }
        }

        infoY += sectionSpacing;

        RaceTemplate selectedRace = selectedRaceGetter.get();
        if (selectedRace != null) {
            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.creation.step.race_selection"),
                        leftPos + 20, infoY, 0xFFAAAAAA, false);
            }
            infoY += lineHeight + 2;

            String raceName = TextSanitizer.stripLegacyFormatting(selectedRace.getName());
            List<FormattedCharSequence> raceLines = font.split(
                    Component.literal(
                            Component.translatable("bellamod.character.creation.race").getString() + ": " + raceName),
                    panelWidth - 50);
            for (FormattedCharSequence line : raceLines) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    boolean isHovered = mouseX >= leftPos + 30 && mouseX < leftPos + panelWidth - 20 &&
                            mouseY >= infoY && mouseY < infoY + lineHeight;
                    if (isHovered && pendingTooltip == null) {
                        List<Component> tooltip = new ArrayList<>();
                        String desc = TextSanitizer.colorizeLegacy(selectedRace.getDescription());
                        if (!desc.isEmpty()) {
                            tooltip.add(Component.literal(desc));
                        }
                        pendingTooltip = new TooltipInfo(tooltip, mouseX, mouseY);
                    }
                    g.drawString(font, line, leftPos + 30, infoY, 0xFFFFFF, false);
                }
                infoY += lineHeight;
            }

            String specId = selectedSpecializationIdGetter.get();
            if (specId != null && !specId.isEmpty()) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    g.drawString(font, Component.translatable("bellamod.character.creation.specializations"),
                            leftPos + 30, infoY, 0xAAAAAA, false);
                }
                infoY += lineHeight;
                for (RaceSpecialization spec : selectedRace.getSpecializations()) {
                    if (spec.getId().equals(specId)) {
                        String specText = "- " + TextSanitizer.stripLegacyFormatting(spec.getName()) +
                                " "
                                + Component.translatable("bellamod.character.creation.cost_format", spec.getPuCost())
                                        .getString();
                        List<FormattedCharSequence> specLines = font.split(Component.literal(specText),
                                panelWidth - 50);
                        for (FormattedCharSequence line : specLines) {
                            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                                boolean isHovered = mouseX >= leftPos + 30 && mouseX < leftPos + panelWidth - 20 &&
                                        mouseY >= infoY && mouseY < infoY + lineHeight;
                                if (isHovered && pendingTooltip == null) {
                                    List<Component> tooltip = buildSpecializationTooltip.apply(spec, null);
                                    pendingTooltip = new TooltipInfo(tooltip, mouseX, mouseY);
                                }
                                g.drawString(font, line, leftPos + 40, infoY, 0xFFFFFF, false);
                            }
                            infoY += lineHeight;
                        }
                        break;
                    }
                }
            }

            List<RaceAttribute> posAttrs = selectedRace.getPositiveAttributes();
            List<RaceAttribute> selectedPosAttrs = new ArrayList<>();
            Set<String> selectedAttributeIds = selectedAttributeIdsGetter.get();
            for (RaceAttribute attr : posAttrs) {
                if (selectedAttributeIds.contains(attr.getId())) {
                    selectedPosAttrs.add(attr);
                }
            }
            if (!selectedPosAttrs.isEmpty()) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    g.drawString(font, Component.translatable("bellamod.character.creation.positive_attributes"),
                            leftPos + 30, infoY, 0x55FF55, false);
                }
                infoY += lineHeight;
                for (RaceAttribute attr : selectedPosAttrs) {
                    String attrText = "- " + TextSanitizer.stripLegacyFormatting(attr.getName()) +
                            " " + Component.translatable("bellamod.character.creation.cost_format", attr.getPuCost())
                                    .getString();
                    List<FormattedCharSequence> attrLines = font.split(Component.literal(attrText), panelWidth - 50);
                    for (FormattedCharSequence line : attrLines) {
                        if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                            boolean isHovered = mouseX >= leftPos + 30 && mouseX < leftPos + panelWidth - 20 &&
                                    mouseY >= infoY && mouseY < infoY + lineHeight;
                            if (isHovered && pendingTooltip == null) {
                                List<Component> tooltip = buildAttributeTooltip.apply(attr, null);
                                pendingTooltip = new TooltipInfo(tooltip, mouseX, mouseY);
                            }
                            g.drawString(font, line, leftPos + 40, infoY, 0x55FF55, false);
                        }
                        infoY += lineHeight;
                    }
                }
            }

            List<RaceAttribute> negAttrs = selectedRace.getNegativeAttributes();
            if (!negAttrs.isEmpty()) {
                if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                    g.drawString(font, Component.translatable("bellamod.character.creation.negative_attributes"),
                            leftPos + 30, infoY, 0xFF5555, false);
                }
                infoY += lineHeight;
                for (RaceAttribute attr : negAttrs) {
                    String attrText = "- " + TextSanitizer.stripLegacyFormatting(attr.getName()) +
                            " " + Component.translatable("bellamod.character.creation.mandatory_label").getString();
                    List<FormattedCharSequence> attrLines = font.split(Component.literal(attrText), panelWidth - 50);
                    for (FormattedCharSequence line : attrLines) {
                        if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                            boolean isHovered = mouseX >= leftPos + 30 && mouseX < leftPos + panelWidth - 20 &&
                                    mouseY >= infoY && mouseY < infoY + lineHeight;
                            if (isHovered && pendingTooltip == null) {
                                List<Component> tooltip = buildAttributeTooltip.apply(attr, null);
                                pendingTooltip = new TooltipInfo(tooltip, mouseX, mouseY);
                            }
                            g.drawString(font, line, leftPos + 40, infoY, 0xFF5555, false);
                        }
                        infoY += lineHeight;
                    }
                }
            }
        }

        infoY += sectionSpacing;

        Map<String, Integer> selectedAbilities = selectedAbilitiesGetter.get();
        if (!selectedAbilities.isEmpty()) {
            if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                g.drawString(font, Component.translatable("bellamod.character.creation.step.abilities"),
                        leftPos + 20, infoY, 0xFFAAAAAA, false);
            }
            infoY += lineHeight + 2;

            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            for (Map.Entry<String, Integer> entry : selectedAbilities.entrySet()) {
                AbilityTemplate ability = manager.get(entry.getKey());
                if (ability != null) {
                    String abilityName = TextSanitizer.stripLegacyFormatting(ability.getName());
                    int level = entry.getValue();
                    int cost = calculateCumulativeAbilityCost.apply(ability, level);
                    String abilityText = "- " + abilityName + " "
                            + Component.translatable("bellamod.ability.level", level).getString() +
                            " " + Component.translatable("bellamod.character.creation.cost_format", cost).getString();
                    List<FormattedCharSequence> abilityLines = font.split(Component.literal(abilityText),
                            panelWidth - 50);
                    for (FormattedCharSequence line : abilityLines) {
                        if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
                            boolean isHovered = mouseX >= leftPos + 30 && mouseX < leftPos + panelWidth - 20 &&
                                    mouseY >= infoY && mouseY < infoY + lineHeight;
                            if (isHovered && pendingTooltip == null) {
                                List<Component> tooltip = new ArrayList<>();
                                String desc = TextSanitizer.colorizeLegacy(ability.getDescription());
                                if (!desc.isEmpty()) {
                                    tooltip.add(Component.literal(desc));
                                }
                                int strength = ability.calculateStrength(level);
                                int agility = ability.calculateAgility(level);
                                int intelligence = ability.calculateIntelligence(level);
                                if (strength != 0 || agility != 0 || intelligence != 0) {
                                    tooltip.add(
                                            Component.translatable("bellamod.character.creation.tooltip.stat_bonuses"));
                                    if (strength != 0) {
                                        tooltip.add(
                                                Component.translatable("bellamod.character.creation.tooltip.stat_value",
                                                        Component.translatable("bellamod.character.creation.strength")
                                                                .getString(),
                                                        strength > 0 ? "+" : "", strength));
                                    }
                                    if (agility != 0) {
                                        tooltip.add(
                                                Component.translatable("bellamod.character.creation.tooltip.stat_value",
                                                        Component.translatable("bellamod.character.creation.agility")
                                                                .getString(),
                                                        agility > 0 ? "+" : "", agility));
                                    }
                                    if (intelligence != 0) {
                                        tooltip.add(Component.translatable(
                                                "bellamod.character.creation.tooltip.stat_value",
                                                Component.translatable("bellamod.character.creation.intelligence")
                                                        .getString(),
                                                intelligence > 0 ? "+" : "", intelligence));
                                    }
                                }
                                pendingTooltip = new TooltipInfo(tooltip, mouseX, mouseY);
                            }
                            g.drawString(font, line, leftPos + 40, infoY, 0xFFFFFF, false);
                        }
                        infoY += lineHeight;
                    }
                }
            }
        }

        infoY += sectionSpacing;

        int totalCost = calculateTotalCost.apply(0);
        String costText = Component.translatable("bellamod.character.creation.total_cost", totalCost).getString();
        if (infoY >= scrollAreaTop - lineHeight && infoY < scrollAreaBottom) {
            g.drawString(font, costText, leftPos + 20, infoY, 0x55FF55, false);
        }
        infoY += lineHeight;

        g.disableScissor();

        if (pendingTooltip != null) {
            g.renderTooltip(font, pendingTooltip.tooltip, Optional.empty(), pendingTooltip.mouseX,
                    pendingTooltip.mouseY);
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int scrollAreaTop = topPos + 40;
        int scrollAreaBottom = topPos + panelHeight - 35;
        if (mouseX >= leftPos + 18 && mouseX < leftPos + panelWidth - 18 &&
                mouseY >= scrollAreaTop && mouseY < scrollAreaBottom) {
            int totalHeight = calculateConfirmationHeight();
            int maxScroll = Math.max(0, totalHeight - (scrollAreaBottom - scrollAreaTop));
            scrollOffset = (int) Math.max(0,
                    Math.min(maxScroll, scrollOffset - delta * 10));
            return true;
        }
        return false;
    }

    private int calculateConfirmationHeight() {
        Font font = Minecraft.getInstance().font;
        int height = 40;

        String descText = Component.translatable("bellamod.character.creation.confirmation.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        height += descLines.size() * (font.lineHeight + 2);

        height += 8;
        int lineHeight = font.lineHeight + 2;
        int sectionSpacing = 6;

        height += lineHeight + 2;

        String name = nameGetter.get();
        String lastname = lastnameGetter.get();
        String fullName = name + (lastname.isEmpty() ? "" : " " + lastname);
        if (!fullName.trim().isEmpty()) {
            String formattedName = TextSanitizer.applyFormattingCodes(fullName);
            List<FormattedCharSequence> nameLines = font.split(
                    Component.literal(Component.translatable("bellamod.character.creation.name").getString() + ": "
                            + formattedName),
                    panelWidth - 40);
            height += nameLines.size() * lineHeight;
        }

        String ageText = ageGetter.get();
        if (!ageText.isEmpty()) {
            String looksAgeText = looksAgeGetter.get();
            String ageDisplay = ageText;
            if (!looksAgeText.isEmpty() && !looksAgeText.equals(ageText)) {
                ageDisplay += " (" + Component.translatable("bellamod.character.creation.looks_age").getString() + ": "
                        + looksAgeText + ")";
            }
            List<FormattedCharSequence> ageLines = font.split(
                    Component.literal(
                            Component.translatable("bellamod.character.creation.age").getString() + ": " + ageDisplay),
                    panelWidth - 40);
            height += ageLines.size() * lineHeight;
        }

        String dateOfBirth = dateOfBirthGetter.get();
        if (!dateOfBirth.isEmpty()) {
            List<FormattedCharSequence> dobLines = font.split(
                    Component.literal(Component.translatable("bellamod.character.creation.date_of_birth").getString()
                            + ": " + dateOfBirth),
                    panelWidth - 40);
            height += dobLines.size() * lineHeight;
        }

        // Forum URL
        String forumUrl = forumUrlGetter.get();
        if (!forumUrl.isEmpty()) {
            height += lineHeight; // Label
            boolean isLink = TextSanitizer.isLikelyUrl(forumUrl);
            String formatted = TextSanitizer.applyFormattingCodes(forumUrl);
            Component urlComp = isLink
                    ? Component.literal(formatted)
                            .withStyle(Style.EMPTY.withUnderlined(true).withColor(ChatFormatting.BLUE))
                    : Component.literal(formatted);
            List<FormattedCharSequence> urlLines = font.split(urlComp, panelWidth - 50);
            height += urlLines.size() * lineHeight;
        }

        String description = descriptionGetter.get();
        if (!description.trim().isEmpty()) {
            height += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(description);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    height += lineHeight;
                } else {
                    height += paraLines.size() * lineHeight;
                }
            }
        }

        String personality = personalityGetter.get();
        if (!personality.trim().isEmpty()) {
            height += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(personality);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    height += lineHeight;
                } else {
                    height += paraLines.size() * lineHeight;
                }
            }
        }

        String appearance = appearanceGetter.get();
        if (!appearance.trim().isEmpty()) {
            height += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(appearance);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    height += lineHeight;
                } else {
                    height += paraLines.size() * lineHeight;
                }
            }
        }

        String oocNotes = oocNotesGetter.get();
        if (!oocNotes.trim().isEmpty()) {
            height += lineHeight;
            String[] paragraphs = TextSanitizer.processMultilineText(oocNotes);
            for (String para : paragraphs) {
                List<FormattedCharSequence> paraLines = font.split(Component.literal(para), panelWidth - 50);
                if (paraLines.isEmpty()) {
                    height += lineHeight;
                } else {
                    height += paraLines.size() * lineHeight;
                }
            }
        }

        height += sectionSpacing;

        RaceTemplate selectedRace = selectedRaceGetter.get();
        if (selectedRace != null) {
            height += lineHeight + 2;

            String raceName = TextSanitizer.stripLegacyFormatting(selectedRace.getName());
            List<FormattedCharSequence> raceLines = font.split(
                    Component.literal(
                            Component.translatable("bellamod.character.creation.race").getString() + ": " + raceName),
                    panelWidth - 50);
            height += raceLines.size() * lineHeight;

            String specId = selectedSpecializationIdGetter.get();
            if (specId != null && !specId.isEmpty()) {
                height += lineHeight;
                for (RaceSpecialization spec : selectedRace.getSpecializations()) {
                    if (spec.getId().equals(specId)) {
                        String specText = "- " + TextSanitizer.stripLegacyFormatting(spec.getName()) +
                                " "
                                + Component.translatable("bellamod.character.creation.cost_format", spec.getPuCost())
                                        .getString();
                        List<FormattedCharSequence> specLines = font.split(Component.literal(specText),
                                panelWidth - 50);
                        height += specLines.size() * lineHeight;
                        break;
                    }
                }
            }

            List<RaceAttribute> posAttrs = selectedRace.getPositiveAttributes();
            Set<String> selectedAttributeIds = selectedAttributeIdsGetter.get();
            List<RaceAttribute> selectedPosAttrs = new ArrayList<>();
            for (RaceAttribute attr : posAttrs) {
                if (selectedAttributeIds.contains(attr.getId())) {
                    selectedPosAttrs.add(attr);
                }
            }
            if (!selectedPosAttrs.isEmpty()) {
                height += lineHeight;
                for (RaceAttribute attr : selectedPosAttrs) {
                    String attrText = "- " + TextSanitizer.stripLegacyFormatting(attr.getName()) +
                            " " + Component.translatable("bellamod.character.creation.cost_format", attr.getPuCost())
                                    .getString();
                    List<FormattedCharSequence> attrLines = font.split(Component.literal(attrText), panelWidth - 50);
                    height += attrLines.size() * lineHeight;
                }
            }

            List<RaceAttribute> negAttrs = selectedRace.getNegativeAttributes();
            if (!negAttrs.isEmpty()) {
                height += lineHeight;
                for (RaceAttribute attr : negAttrs) {
                    String attrText = "- " + TextSanitizer.stripLegacyFormatting(attr.getName()) +
                            " " + Component.translatable("bellamod.character.creation.mandatory_label").getString();
                    List<FormattedCharSequence> attrLines = font.split(Component.literal(attrText), panelWidth - 50);
                    height += attrLines.size() * lineHeight;
                }
            }
        }

        height += sectionSpacing;

        Map<String, Integer> selectedAbilities = selectedAbilitiesGetter.get();
        if (!selectedAbilities.isEmpty()) {
            height += lineHeight + 2;
            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            for (Map.Entry<String, Integer> entry : selectedAbilities.entrySet()) {
                AbilityTemplate ability = manager.get(entry.getKey());
                if (ability != null) {
                    String abilityName = TextSanitizer.stripLegacyFormatting(ability.getName());
                    int level = entry.getValue();
                    int cost = calculateCumulativeAbilityCost.apply(ability, level);
                    String abilityText = "- " + abilityName + " " +
                            Component.translatable("bellamod.ability.level", level).getString() +
                            " " + Component.translatable("bellamod.character.creation.cost_format", cost).getString();
                    List<FormattedCharSequence> abilityLines = font.split(Component.literal(abilityText),
                            panelWidth - 50);
                    height += abilityLines.size() * lineHeight;
                }
            }
        }

        height += sectionSpacing;
        height += lineHeight;

        return height;
    }

    private static class LinkArea {
        final int x1, y1, x2, y2;
        final String url;

        LinkArea(int x1, int y1, int x2, int y2, String url) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.url = url;
        }
    }

    private static class TooltipInfo {
        final List<Component> tooltip;
        final int mouseX;
        final int mouseY;

        TooltipInfo(List<Component> tooltip, int mouseX, int mouseY) {
            this.tooltip = tooltip;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
        }
    }
}
