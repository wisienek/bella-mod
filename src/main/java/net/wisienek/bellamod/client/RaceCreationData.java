package net.wisienek.bellamod.client;

import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.data.RaceType;
import net.wisienek.bellamod.network.packets.CreateRacePacket;
import net.wisienek.bellamod.network.packets.UpdateRacePacket;
import net.wisienek.bellamod.util.TextSanitizer;

import java.util.ArrayList;
import java.util.List;

/**
 * Data holder for race creation/editing.
 * Contains all fields and validation logic.
 */
public class RaceCreationData {

    private String name = "";
    private String description = "";
    private RaceType raceType = RaceType.BASE;
    private String parentRaceId = "";
    private String parentRace1Id = "";
    private String parentRace2Id = "";
    private String playerModelTemplate = "";
    private String strength = "10";
    private String agility = "10";
    private String intelligence = "10";
    private String lifespan = "100";
    private String heightMin = "165";
    private String heightMax = "180";
    private String appearanceTraits = "";
    private String distinguishingFeatures = "";

    private final List<RaceSpecialization> specializations = new ArrayList<>();
    private final List<RaceAttribute> positiveAttributes = new ArrayList<>();
    private final List<RaceAttribute> negativeAttributes = new ArrayList<>();

    public RaceCreationData(RaceTemplate template) {
        if (template != null) {
            loadFromTemplate(template);
        }
    }

    private void loadFromTemplate(RaceTemplate template) {
        name = template.getName() != null ? template.getName() : "";
        description = template.getDescription() != null ? template.getDescription() : "";
        raceType = template.getRaceType() != null ? template.getRaceType() : RaceType.BASE;
        parentRaceId = template.getParentRaceId() != null ? template.getParentRaceId() : "";
        parentRace1Id = template.getParentRace1Id() != null ? template.getParentRace1Id() : "";
        parentRace2Id = template.getParentRace2Id() != null ? template.getParentRace2Id() : "";
        playerModelTemplate = template.getPlayerModelTemplate() != null ? template.getPlayerModelTemplate() : "";
        strength = String.valueOf(template.getBaseStrength());
        agility = String.valueOf(template.getBaseAgility());
        intelligence = String.valueOf(template.getBaseIntelligence());
        lifespan = template.getAverageLifespan() == -1 ? "Infinite" : String.valueOf(template.getAverageLifespan());

        String[] heightRange = template.getHeightRange();
        if (heightRange != null && heightRange.length >= 2) {
            heightMin = heightRange[0];
            heightMax = heightRange[1];
        }

        String[] appearance = template.getAppearanceTraits();
        appearanceTraits = appearance != null ? String.join("\n", appearance) : "";

        String[] features = template.getDistinguishingFeatures();
        distinguishingFeatures = features != null ? String.join("\n", features) : "";

        specializations.clear();
        specializations.addAll(template.getSpecializations());
        positiveAttributes.clear();
        positiveAttributes.addAll(template.getPositiveAttributes());
        negativeAttributes.clear();
        negativeAttributes.addAll(template.getNegativeAttributes());
    }

    public String validate(boolean isEdit) {
        // Validate name
        if (name.trim().isEmpty()) {
            return Component.translatable("bellamod.admin.race.create.error.no_name").getString();
        }
        if (name.length() > 64) {
            return Component.translatable("bellamod.admin.race.create.error.name_too_long").getString();
        }

        // Validate ID
        String generatedSlug = TextSanitizer.slugify(name);
        if (generatedSlug.isEmpty()) {
            return Component.translatable("bellamod.admin.race.create.error.no_id").getString();
        }
        if (generatedSlug.length() > 64) {
            return Component.translatable("bellamod.admin.race.create.error.id_too_long").getString();
        }
        if (!generatedSlug.matches("^[a-z0-9_-]+$")) {
            return Component.translatable("bellamod.admin.race.create.error.invalid_id_format").getString();
        }

        // Validate description length
        if (description.length() > 512) {
            return Component.translatable("bellamod.admin.race.create.error.description_too_long").getString();
        }

        // Validate base stats
        int str = parseInt(strength, 10);
        int dex = parseInt(agility, 10);
        int intel = parseInt(intelligence, 10);

        if (str < -100 || str > 100) {
            return Component.translatable("bellamod.admin.race.create.error.invalid_base_strength").getString();
        }
        if (dex < -100 || dex > 100) {
            return Component.translatable("bellamod.admin.race.create.error.invalid_base_agility").getString();
        }
        if (intel < -100 || intel > 100) {
            return Component.translatable("bellamod.admin.race.create.error.invalid_base_intelligence").getString();
        }

        // Validate lifespan
        if (!lifespan.trim().isEmpty() && !lifespan.equalsIgnoreCase("infinite")) {
            int lifespanInt = parseInt(lifespan, 100);
            if (lifespanInt < -1 || lifespanInt > 10000) {
                return Component.translatable("bellamod.admin.race.create.error.invalid_average_lifespan").getString();
            }
        }

        // Validate height range
        int heightMinInt = parseInt(heightMin.isEmpty() ? "165" : heightMin, 165);
        int heightMaxInt = parseInt(heightMax.isEmpty() ? "180" : heightMax, 180);

        if (heightMinInt < 50 || heightMinInt > 500) {
            return Component.translatable("bellamod.admin.race.create.error.invalid_height_min").getString();
        }
        if (heightMaxInt < 50 || heightMaxInt > 500) {
            return Component.translatable("bellamod.admin.race.create.error.invalid_height_max").getString();
        }
        if (heightMinInt > heightMaxInt) {
            return Component.translatable("bellamod.admin.race.create.error.height_min_greater_than_max").getString();
        }

        // Validate multiline fields
        if (appearanceTraits.length() > 512) {
            return Component.translatable("bellamod.admin.race.create.error.appearance_traits_too_long").getString();
        }
        if (distinguishingFeatures.length() > 512) {
            return Component.translatable("bellamod.admin.race.create.error.distinguishing_features_too_long")
                    .getString();
        }

        // Validate parent races
        String validatedParentRaceId = raceType == RaceType.SUB_RACE ? parentRaceId : "";
        String validatedParentRace1Id = raceType == RaceType.MIXED ? parentRace1Id : "";
        String validatedParentRace2Id = raceType == RaceType.MIXED ? parentRace2Id : "";

        if (raceType == RaceType.SUB_RACE && !validatedParentRaceId.isEmpty()) {
            RaceTemplate parentRace = RaceTemplateManager.getInstance().get(validatedParentRaceId);
            if (parentRace == null) {
                return Component.translatable("bellamod.admin.race.create.error.parent_race_not_found",
                        validatedParentRaceId).getString();
            }
        }

        if (raceType == RaceType.MIXED) {
            if (!validatedParentRace1Id.isEmpty()) {
                RaceTemplate parent1 = RaceTemplateManager.getInstance().get(validatedParentRace1Id);
                if (parent1 == null) {
                    return Component.translatable("bellamod.admin.race.create.error.parent_race_1_not_found",
                            validatedParentRace1Id).getString();
                }
            }
            if (!validatedParentRace2Id.isEmpty()) {
                RaceTemplate parent2 = RaceTemplateManager.getInstance().get(validatedParentRace2Id);
                if (parent2 == null) {
                    return Component.translatable("bellamod.admin.race.create.error.parent_race_2_not_found",
                            validatedParentRace2Id).getString();
                }
            }
            if (validatedParentRace1Id.equals(validatedParentRace2Id) && !validatedParentRace1Id.isEmpty()) {
                return Component.translatable("bellamod.admin.race.create.error.parent_races_same").getString();
            }
        }

        // Validate player model template length
        if (playerModelTemplate.length() > 128) {
            return Component.translatable("bellamod.admin.race.create.error.player_model_template_too_long")
                    .getString();
        }

        return null;
    }

    public CreateRacePacket createCreatePacket(String id) {
        String coloredName = TextSanitizer.colorizeLegacy(name);
        String coloredDescription = TextSanitizer.colorizeLegacy(description.trim());

        int str = parseInt(strength, 10);
        int dex = parseInt(agility, 10);
        int intel = parseInt(intelligence, 10);

        int lifespanInt = -1;
        if (!lifespan.trim().isEmpty() && !lifespan.equalsIgnoreCase("infinite")) {
            lifespanInt = parseInt(lifespan, 100);
        }

        String hMin = heightMin.isEmpty() ? "165" : heightMin;
        String hMax = heightMax.isEmpty() ? "180" : heightMax;
        String[] heightRange = new String[] { hMin, hMax };

        String[] appearance = appearanceTraits.trim().isEmpty() ? new String[0] : appearanceTraits.split("\n");
        String[] features = distinguishingFeatures.trim().isEmpty() ? new String[0]
                : distinguishingFeatures.split("\n");

        String validatedParentRaceId = raceType == RaceType.SUB_RACE ? parentRaceId : "";
        String validatedParentRace1Id = raceType == RaceType.MIXED ? parentRace1Id : "";
        String validatedParentRace2Id = raceType == RaceType.MIXED ? parentRace2Id : "";

        return new CreateRacePacket(id, coloredName, coloredDescription, str, dex, intel, lifespanInt,
                heightRange, appearance, features, new ArrayList<>(specializations),
                new ArrayList<>(positiveAttributes), new ArrayList<>(negativeAttributes),
                raceType, validatedParentRaceId, validatedParentRace1Id, validatedParentRace2Id,
                playerModelTemplate);
    }

    public UpdateRacePacket createUpdatePacket(String id) {
        String coloredName = TextSanitizer.colorizeLegacy(name);
        String coloredDescription = TextSanitizer.colorizeLegacy(description.trim());

        int str = parseInt(strength, 10);
        int dex = parseInt(agility, 10);
        int intel = parseInt(intelligence, 10);

        int lifespanInt = -1;
        if (!lifespan.trim().isEmpty() && !lifespan.equalsIgnoreCase("infinite")) {
            lifespanInt = parseInt(lifespan, 100);
        }

        String hMin = heightMin.isEmpty() ? "165" : heightMin;
        String hMax = heightMax.isEmpty() ? "180" : heightMax;
        String[] heightRange = new String[] { hMin, hMax };

        String[] appearance = appearanceTraits.trim().isEmpty() ? new String[0] : appearanceTraits.split("\n");
        String[] features = distinguishingFeatures.trim().isEmpty() ? new String[0]
                : distinguishingFeatures.split("\n");

        String validatedParentRaceId = raceType == RaceType.SUB_RACE ? parentRaceId : "";
        String validatedParentRace1Id = raceType == RaceType.MIXED ? parentRace1Id : "";
        String validatedParentRace2Id = raceType == RaceType.MIXED ? parentRace2Id : "";

        return new UpdateRacePacket(id, coloredName, coloredDescription, str, dex, intel, lifespanInt,
                heightRange, appearance, features, new ArrayList<>(specializations),
                new ArrayList<>(positiveAttributes), new ArrayList<>(negativeAttributes),
                raceType, validatedParentRaceId, validatedParentRace1Id, validatedParentRace2Id,
                playerModelTemplate);
    }

    private int parseInt(String value, int defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    // Getters and setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public RaceType getRaceType() {
        return raceType;
    }

    public void setRaceType(RaceType raceType) {
        this.raceType = raceType;
    }

    public String getParentRaceId() {
        return parentRaceId;
    }

    public void setParentRaceId(String parentRaceId) {
        this.parentRaceId = parentRaceId;
    }

    public String getParentRace1Id() {
        return parentRace1Id;
    }

    public void setParentRace1Id(String parentRace1Id) {
        this.parentRace1Id = parentRace1Id;
    }

    public String getParentRace2Id() {
        return parentRace2Id;
    }

    public void setParentRace2Id(String parentRace2Id) {
        this.parentRace2Id = parentRace2Id;
    }

    public String getPlayerModelTemplate() {
        return playerModelTemplate;
    }

    public void setPlayerModelTemplate(String playerModelTemplate) {
        this.playerModelTemplate = playerModelTemplate;
    }

    public String getStrength() {
        return strength;
    }

    public void setStrength(String strength) {
        this.strength = strength;
    }

    public String getAgility() {
        return agility;
    }

    public void setAgility(String agility) {
        this.agility = agility;
    }

    public String getIntelligence() {
        return intelligence;
    }

    public void setIntelligence(String intelligence) {
        this.intelligence = intelligence;
    }

    public String getLifespan() {
        return lifespan;
    }

    public void setLifespan(String lifespan) {
        this.lifespan = lifespan;
    }

    public String getHeightMin() {
        return heightMin;
    }

    public void setHeightMin(String heightMin) {
        this.heightMin = heightMin;
    }

    public String getHeightMax() {
        return heightMax;
    }

    public void setHeightMax(String heightMax) {
        this.heightMax = heightMax;
    }

    public String getAppearanceTraits() {
        return appearanceTraits;
    }

    public void setAppearanceTraits(String appearanceTraits) {
        this.appearanceTraits = appearanceTraits;
    }

    public String getDistinguishingFeatures() {
        return distinguishingFeatures;
    }

    public void setDistinguishingFeatures(String distinguishingFeatures) {
        this.distinguishingFeatures = distinguishingFeatures;
    }

    public List<RaceSpecialization> getSpecializations() {
        return specializations;
    }

    public List<RaceAttribute> getPositiveAttributes() {
        return positiveAttributes;
    }

    public List<RaceAttribute> getNegativeAttributes() {
        return negativeAttributes;
    }
}