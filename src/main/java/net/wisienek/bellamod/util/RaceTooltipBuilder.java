package net.wisienek.bellamod.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds tooltips for race-related elements.
 * Provides consistent tooltip formatting across the mod.
 */
public class RaceTooltipBuilder {

    /**
     * Builds a detailed tooltip for a race template.
     * Shows description, base stats, lifespan, height range, and selected
     * specialization/attributes.
     */
    public static List<Component> buildRaceTooltip(RaceTemplate race, PlayerCharacterData data) {
        List<Component> tooltip = new ArrayList<>();
        if (race == null) {
            return tooltip;
        }

        // Race name
        tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(race.getName())));

        // Description
        if (race.getDescription() != null && !race.getDescription().isEmpty()) {
            tooltip.add(Component.literal(" "));
            String[] descLines = race.getDescription().split("\n");
            for (String line : descLines) {
                tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(line)));
            }
        }

        tooltip.add(Component.literal(" "));

        // Base stats
        tooltip.add(Component.translatable("bellamod.admin.race.create.base_stats"));
        tooltip.add(Component.literal("  " +
                Component.translatable("bellamod.admin.race.create.base_strength").getString() + ": " +
                race.getBaseStrength()));
        tooltip.add(Component.literal("  " +
                Component.translatable("bellamod.admin.race.create.base_agility").getString() + ": " +
                race.getBaseAgility()));
        tooltip.add(Component.literal("  " +
                Component.translatable("bellamod.admin.race.create.base_intelligence").getString() + ": " +
                race.getBaseIntelligence()));

        // Lifespan
        tooltip.add(Component.literal(" "));
        String lifespanText;
        if (race.getAverageLifespan() == -1) {
            lifespanText = Component.translatable("bellamod.admin.race.create.average_lifespan").getString() + ": " +
                    Component.translatable("bellamod.admin.race.create.average_lifespan.infinite").getString();
        } else {
            lifespanText = Component.translatable("bellamod.admin.race.create.average_lifespan").getString() + ": " +
                    race.getAverageLifespan() + " years";
        }
        tooltip.add(Component.literal(lifespanText));

        // Height range
        String[] heightRange = race.getHeightRange();
        if (heightRange != null && heightRange.length >= 2) {
            tooltip.add(Component.literal(
                    Component.translatable("bellamod.admin.race.create.height_min").getString() + ": " +
                            heightRange[0] + "cm, " +
                            Component.translatable("bellamod.admin.race.create.height_max").getString() + ": " +
                            heightRange[1] + "cm"));
        }

        // Selected specialization
        if (data != null) {
            String selectedSpecId = data.getRaceSpecialization();
            if (selectedSpecId != null && !selectedSpecId.isEmpty()) {
                for (RaceSpecialization spec : race.getSpecializations()) {
                    if (spec.getId().equals(selectedSpecId)) {
                        tooltip.add(Component.literal(" "));
                        tooltip.add(Component.translatable("bellamod.character.creation.specializations"));
                        String specName = TextSanitizer.stripLegacyFormatting(spec.getName());
                        tooltip.add(Component.literal("  - " + specName));
                        if (spec.getDescription() != null && !spec.getDescription().isEmpty()) {
                            String specDesc = TextSanitizer.colorizeLegacy(spec.getDescription());
                            String[] specDescLines = specDesc.split("\n");
                            for (String line : specDescLines) {
                                tooltip.add(Component.literal("    " + line).withStyle(ChatFormatting.GRAY));
                            }
                        }
                        break;
                    }
                }
            }

            // Selected positive attributes
            List<String> selectedAttributeIds = data.getSelectedAttributeIds();
            List<RaceAttribute> selectedPosAttrs = new ArrayList<>();
            for (RaceAttribute attr : race.getPositiveAttributes()) {
                if (selectedAttributeIds.contains(attr.getId())) {
                    selectedPosAttrs.add(attr);
                }
            }
            if (!selectedPosAttrs.isEmpty()) {
                tooltip.add(Component.literal(" "));
                tooltip.add(Component.translatable("bellamod.character.creation.positive_attributes")
                        .withStyle(ChatFormatting.GREEN));
                for (RaceAttribute attr : selectedPosAttrs) {
                    String attrName = TextSanitizer.stripLegacyFormatting(attr.getName());
                    tooltip.add(Component.literal("  - " + attrName).withStyle(ChatFormatting.GREEN));
                }
            }

            // Negative attributes (always present)
            List<RaceAttribute> negAttrs = race.getNegativeAttributes();
            if (!negAttrs.isEmpty()) {
                tooltip.add(Component.literal(" "));
                tooltip.add(Component.translatable("bellamod.character.creation.negative_attributes")
                        .withStyle(ChatFormatting.RED));
                for (RaceAttribute attr : negAttrs) {
                    String attrName = TextSanitizer.stripLegacyFormatting(attr.getName());
                    tooltip.add(Component.literal("  - " + attrName).withStyle(ChatFormatting.RED));
                }
            }
        }

        return tooltip;
    }

    /**
     * Builds a tooltip for a race specialization.
     * Shows name, description, cost, stat bonuses, abilities, and restrictions.
     */
    public static List<Component> buildSpecializationTooltip(RaceSpecialization spec) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(spec.getName()))
                .withStyle(Style.EMPTY.withBold(true)));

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

    /**
     * Builds a tooltip for a race attribute.
     * Shows name, type, description, cost (or mandatory), stat bonuses, and
     * prerequisites.
     */
    public static List<Component> buildAttributeTooltip(RaceAttribute attr) {
        List<Component> tooltip = new ArrayList<>();
        Component typeLabel = attr.isPositive()
                ? Component.translatable("bellamod.character.creation.tooltip.positive")
                : Component.translatable("bellamod.character.creation.tooltip.negative");
        tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(attr.getName()))
                .append(" (").append(typeLabel).append(")")
                .withStyle(Style.EMPTY.withBold(true)));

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