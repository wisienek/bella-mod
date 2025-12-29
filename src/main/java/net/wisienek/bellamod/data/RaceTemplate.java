package net.wisienek.bellamod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-only race template loaded from datapacks (JSON).
 * Contains base stats, specializations, and attributes for a race.
 */
public class RaceTemplate {

    private String id;
    private String name;
    private String description;

    // Base stats (STRICT values from RULE.md)
    private int baseStrength;
    private int baseAgility;
    private int baseIntelligence;

    // Flavor text
    private int averageLifespan; // -1 for infinite (High Elves)
    private String[] heightRange; // [min, max] in cm as strings
    private String[] appearanceTraits;
    private String[] distinguishingFeatures;

    // Specializations (character can choose ONE)
    private List<RaceSpecialization> specializations = new ArrayList<>();

    // Attributes
    private List<RaceAttribute> positiveAttributes = new ArrayList<>();
    private List<RaceAttribute> negativeAttributes = new ArrayList<>();

    // Race type and relationships
    private RaceType raceType = RaceType.BASE;
    private String parentRaceId; // For SUB_RACE: parent base race ID
    private String parentRace1Id; // For MIXED: first parent race ID
    private String parentRace2Id; // For MIXED: second parent race ID

    // Player model integration (for future MorePlayerModels support)
    private String playerModelTemplate; // Template identifier for player model

    private boolean isCustom = false;

    public RaceTemplate() {
        this.id = "";
        this.name = "";
        this.description = "";
        this.baseStrength = 10;
        this.baseAgility = 10;
        this.baseIntelligence = 10;
        this.averageLifespan = 100;
        this.heightRange = new String[] { "165", "180" };
        this.appearanceTraits = new String[0];
        this.distinguishingFeatures = new String[0];
        this.specializations = new ArrayList<>();
        this.positiveAttributes = new ArrayList<>();
        this.negativeAttributes = new ArrayList<>();
        this.raceType = RaceType.BASE;
        this.parentRaceId = "";
        this.parentRace1Id = "";
        this.parentRace2Id = "";
        this.playerModelTemplate = "";
        this.isCustom = false;
    }

    public RaceTemplate(String id, String name, String description, int baseStrength, int baseAgility,
            int baseIntelligence, int averageLifespan, String[] heightRange, String[] appearanceTraits,
            String[] distinguishingFeatures, List<RaceSpecialization> specializations,
            List<RaceAttribute> positiveAttributes, List<RaceAttribute> negativeAttributes) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.baseStrength = baseStrength;
        this.baseAgility = baseAgility;
        this.baseIntelligence = baseIntelligence;
        this.averageLifespan = averageLifespan;
        this.heightRange = heightRange != null ? heightRange : new String[] { "165", "180" };
        this.appearanceTraits = appearanceTraits != null ? appearanceTraits : new String[0];
        this.distinguishingFeatures = distinguishingFeatures != null ? distinguishingFeatures : new String[0];
        this.specializations = specializations != null ? new ArrayList<>(specializations) : new ArrayList<>();
        this.positiveAttributes = positiveAttributes != null ? new ArrayList<>(positiveAttributes)
                : new ArrayList<>();
        this.negativeAttributes = negativeAttributes != null ? new ArrayList<>(negativeAttributes)
                : new ArrayList<>();
        this.isCustom = false;
    }

    public static final Codec<RaceTemplate> CODEC = RecordCodecBuilder.create(instance -> {
        Codec<int[]> baseStatsCodec = RecordCodecBuilder.create(stats -> stats.group(
                Codec.INT.fieldOf("strength").orElse(10).forGetter(i -> i[0]),
                Codec.INT.fieldOf("agility").orElse(10).forGetter(i -> i[1]),
                Codec.INT.fieldOf("intelligence").orElse(10).forGetter(i -> i[2]))
                .apply(stats, (s, d, i) -> new int[] { s, d, i }));

        return instance.group(
                Codec.STRING.fieldOf("id").forGetter(RaceTemplate::getId),
                Codec.STRING.fieldOf("name").forGetter(RaceTemplate::getName),
                Codec.STRING.fieldOf("description").orElse("").forGetter(RaceTemplate::getDescription),
                baseStatsCodec.optionalFieldOf("base_stats", new int[] { 10, 10, 10 })
                        .forGetter((RaceTemplate t) -> new int[] { t.getBaseStrength(), t.getBaseAgility(),
                                t.getBaseIntelligence() }),
                Codec.INT.fieldOf("average_lifespan").orElse(100).forGetter(RaceTemplate::getAverageLifespan),
                Codec.STRING.listOf().optionalFieldOf("height_range", java.util.List.of("165", "180"))
                        .forGetter(RaceTemplate::getHeightRangeList),
                Codec.STRING.listOf().optionalFieldOf("appearance_traits", java.util.List.of())
                        .forGetter(RaceTemplate::getAppearanceTraitsList),
                Codec.STRING.listOf().optionalFieldOf("distinguishing_features", java.util.List.of())
                        .forGetter(RaceTemplate::getDistinguishingFeaturesList),
                RaceSpecialization.CODEC.listOf().optionalFieldOf("specializations", java.util.List.of())
                        .forGetter(RaceTemplate::getSpecializations),
                RaceAttribute.CODEC.listOf().optionalFieldOf("positive_attributes", java.util.List.of())
                        .forGetter(RaceTemplate::getPositiveAttributes),
                RaceAttribute.CODEC.listOf().optionalFieldOf("negative_attributes", java.util.List.of())
                        .forGetter(RaceTemplate::getNegativeAttributes),
                Codec.STRING.optionalFieldOf("race_type", "BASE")
                        .xmap(RaceType::fromString, Enum::name)
                        .forGetter(RaceTemplate::getRaceType),
                Codec.STRING.optionalFieldOf("parent_race_id", "")
                        .forGetter(RaceTemplate::getParentRaceId),
                Codec.STRING.optionalFieldOf("parent_race_1_id", "")
                        .forGetter(RaceTemplate::getParentRace1Id),
                Codec.STRING.optionalFieldOf("parent_race_2_id", "")
                        .forGetter(RaceTemplate::getParentRace2Id),
                Codec.STRING.optionalFieldOf("player_model_template", "")
                        .forGetter(RaceTemplate::getPlayerModelTemplate))
                .apply(instance, (id, name, description, baseStats, averageLifespan, heightRange, appearanceTraits,
                        distinguishingFeatures, specializations, positiveAttributes, negativeAttributes, raceType,
                        parentRaceId, parentRace1Id, parentRace2Id, playerModelTemplate) -> {
                    RaceTemplate template = new RaceTemplate();
                    template.setId(id);
                    template.setName(name);
                    template.setDescription(description);
                    int[] stats = baseStats != null ? baseStats : new int[] { 10, 10, 10 };
                    template.setBaseStrength(stats[0]);
                    template.setBaseAgility(stats[1]);
                    template.setBaseIntelligence(stats[2]);
                    template.setAverageLifespan(averageLifespan);
                    template.setHeightRange(heightRange.toArray(new String[0]));
                    template.setAppearanceTraits(appearanceTraits.toArray(new String[0]));
                    template.setDistinguishingFeatures(distinguishingFeatures.toArray(new String[0]));
                    template.setSpecializations(specializations);
                    template.setPositiveAttributes(positiveAttributes);
                    template.setNegativeAttributes(negativeAttributes);
                    template.setRaceType(raceType);
                    template.setParentRaceId(parentRaceId);
                    template.setParentRace1Id(parentRace1Id);
                    template.setParentRace2Id(parentRace2Id);
                    template.setPlayerModelTemplate(playerModelTemplate);
                    template.setCustom(false); // Custom flag is set separately when creating via admin
                    return template;
                });
    });

    // =========================
    // Getters / setters
    // =========================

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null ? "" : id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? "" : name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public int getBaseStrength() {
        return baseStrength;
    }

    public void setBaseStrength(int baseStrength) {
        this.baseStrength = baseStrength;
    }

    public int getBaseAgility() {
        return baseAgility;
    }

    public void setBaseAgility(int baseAgility) {
        this.baseAgility = baseAgility;
    }

    public int getBaseIntelligence() {
        return baseIntelligence;
    }

    public void setBaseIntelligence(int baseIntelligence) {
        this.baseIntelligence = baseIntelligence;
    }

    public int getAverageLifespan() {
        return averageLifespan;
    }

    public void setAverageLifespan(int averageLifespan) {
        this.averageLifespan = averageLifespan;
    }

    public String[] getHeightRange() {
        return heightRange != null ? heightRange.clone() : new String[] { "165", "180" };
    }

    public void setHeightRange(String[] heightRange) {
        this.heightRange = heightRange != null ? heightRange.clone() : new String[] { "165", "180" };
    }

    public String[] getAppearanceTraits() {
        return appearanceTraits != null ? appearanceTraits.clone() : new String[0];
    }

    public void setAppearanceTraits(String[] appearanceTraits) {
        this.appearanceTraits = appearanceTraits != null ? appearanceTraits.clone() : new String[0];
    }

    public String[] getDistinguishingFeatures() {
        return distinguishingFeatures != null ? distinguishingFeatures.clone() : new String[0];
    }

    public void setDistinguishingFeatures(String[] distinguishingFeatures) {
        this.distinguishingFeatures = distinguishingFeatures != null ? distinguishingFeatures.clone() : new String[0];
    }

    public List<RaceSpecialization> getSpecializations() {
        return new ArrayList<>(specializations);
    }

    public void setSpecializations(List<RaceSpecialization> specializations) {
        this.specializations = specializations != null ? new ArrayList<>(specializations) : new ArrayList<>();
    }

    public List<RaceAttribute> getPositiveAttributes() {
        return new ArrayList<>(positiveAttributes);
    }

    public void setPositiveAttributes(List<RaceAttribute> positiveAttributes) {
        this.positiveAttributes = positiveAttributes != null ? new ArrayList<>(positiveAttributes)
                : new ArrayList<>();
    }

    public List<RaceAttribute> getNegativeAttributes() {
        return new ArrayList<>(negativeAttributes);
    }

    public void setNegativeAttributes(List<RaceAttribute> negativeAttributes) {
        this.negativeAttributes = negativeAttributes != null ? new ArrayList<>(negativeAttributes)
                : new ArrayList<>();
    }

    public boolean isCustom() {
        return isCustom;
    }

    public void setCustom(boolean isCustom) {
        this.isCustom = isCustom;
    }

    public RaceType getRaceType() {
        return raceType;
    }

    public void setRaceType(RaceType raceType) {
        this.raceType = raceType != null ? raceType : RaceType.BASE;
    }

    public String getParentRaceId() {
        return parentRaceId != null ? parentRaceId : "";
    }

    public void setParentRaceId(String parentRaceId) {
        this.parentRaceId = parentRaceId != null ? parentRaceId : "";
    }

    public String getParentRace1Id() {
        return parentRace1Id != null ? parentRace1Id : "";
    }

    public void setParentRace1Id(String parentRace1Id) {
        this.parentRace1Id = parentRace1Id != null ? parentRace1Id : "";
    }

    public String getParentRace2Id() {
        return parentRace2Id != null ? parentRace2Id : "";
    }

    public void setParentRace2Id(String parentRace2Id) {
        this.parentRace2Id = parentRace2Id != null ? parentRace2Id : "";
    }

    public String getPlayerModelTemplate() {
        return playerModelTemplate != null ? playerModelTemplate : "";
    }

    public void setPlayerModelTemplate(String playerModelTemplate) {
        this.playerModelTemplate = playerModelTemplate != null ? playerModelTemplate : "";
    }

    // Helper methods for CODEC
    private java.util.List<String> getHeightRangeList() {
        return java.util.List.of(getHeightRange());
    }

    private java.util.List<String> getAppearanceTraitsList() {
        return java.util.List.of(getAppearanceTraits());
    }

    private java.util.List<String> getDistinguishingFeaturesList() {
        return java.util.List.of(getDistinguishingFeatures());
    }

    @Override
    public String toString() {
        return "RaceTemplate{" + "id='" + id + '\'' + ", name='" + name + '\'' + '}';
    }
}
