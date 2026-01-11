package net.wisienek.bellamod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Represents a race attribute (positive or negative).
 * Positive attributes must be purchased with PU.
 * Negative attributes are automatically acquired.
 */
public class RaceAttribute {
    private String id;
    private String name;
    private String description;
    private boolean isPositive; // true = positive (purchasable), false = negative (mandatory)
    private boolean isGenetic; // true = genetic-based, false = can be learned/acquired
    private int puCost; // Cost in PU (only for positive attributes)
    private int strengthBonus;
    private int agilityBonus;
    private int intelligenceBonus;
    private String[] prerequisites; // Prerequisites for purchasing (e.g., "Survived 2 category IV injuries")

    public RaceAttribute() {
        this.id = "";
        this.name = "";
        this.description = "";
        this.isPositive = true;
        this.isGenetic = false;
        this.puCost = 0;
        this.strengthBonus = 0;
        this.agilityBonus = 0;
        this.intelligenceBonus = 0;
        this.prerequisites = new String[0];
    }

    public RaceAttribute(String id, String name, String description, boolean isPositive, boolean isGenetic,
            int puCost, int strengthBonus, int agilityBonus, int intelligenceBonus, String[] prerequisites) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.isPositive = isPositive;
        this.isGenetic = isGenetic;
        this.puCost = puCost;
        this.strengthBonus = strengthBonus;
        this.agilityBonus = agilityBonus;
        this.intelligenceBonus = intelligenceBonus;
        this.prerequisites = prerequisites != null ? prerequisites : new String[0];
    }

    public static final Codec<RaceAttribute> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(RaceAttribute::getId),
            Codec.STRING.fieldOf("name").forGetter(RaceAttribute::getName),
            Codec.STRING.fieldOf("description").orElse("").forGetter(RaceAttribute::getDescription),
            Codec.BOOL.fieldOf("is_positive").forGetter(RaceAttribute::isPositive),
            Codec.BOOL.fieldOf("is_genetic").orElse(false).forGetter(RaceAttribute::isGenetic),
            Codec.INT.fieldOf("pu_cost").orElse(0).forGetter(RaceAttribute::getPuCost),
            Codec.INT.fieldOf("strength_bonus").orElse(0).forGetter(RaceAttribute::getStrengthBonus),
            Codec.INT.fieldOf("agility_bonus").orElse(0).forGetter(RaceAttribute::getAgilityBonus),
            Codec.INT.fieldOf("intelligence_bonus").orElse(0).forGetter(RaceAttribute::getIntelligenceBonus),
            Codec.STRING.listOf().optionalFieldOf("prerequisites", java.util.List.of())
                    .forGetter(a -> java.util.List.of(a.getPrerequisites())))
            .apply(instance, (id, name, description, isPositive, isGenetic, puCost, strengthBonus, agilityBonus,
                    intelligenceBonus, prerequisites) -> {
                RaceAttribute attr = new RaceAttribute();
                attr.setId(id);
                attr.setName(name);
                attr.setDescription(description);
                attr.setPositive(isPositive);
                attr.setGenetic(isGenetic);
                attr.setPuCost(puCost);
                attr.setStrengthBonus(strengthBonus);
                attr.setAgilityBonus(agilityBonus);
                attr.setIntelligenceBonus(intelligenceBonus);
                attr.setPrerequisites(prerequisites.toArray(new String[0]));
                return attr;
            }));

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id : "";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description != null ? description : "";
    }

    public boolean isPositive() {
        return isPositive;
    }

    public void setPositive(boolean isPositive) {
        this.isPositive = isPositive;
    }

    public boolean isGenetic() {
        return isGenetic;
    }

    public void setGenetic(boolean isGenetic) {
        this.isGenetic = isGenetic;
    }

    public int getPuCost() {
        return puCost;
    }

    public void setPuCost(int puCost) {
        this.puCost = puCost;
    }

    public int getStrengthBonus() {
        return strengthBonus;
    }

    public void setStrengthBonus(int strengthBonus) {
        this.strengthBonus = strengthBonus;
    }

    public int getAgilityBonus() {
        return agilityBonus;
    }

    public void setAgilityBonus(int agilityBonus) {
        this.agilityBonus = agilityBonus;
    }

    public int getIntelligenceBonus() {
        return intelligenceBonus;
    }

    public void setIntelligenceBonus(int intelligenceBonus) {
        this.intelligenceBonus = intelligenceBonus;
    }

    public String[] getPrerequisites() {
        return prerequisites != null ? prerequisites.clone() : new String[0];
    }

    public void setPrerequisites(String[] prerequisites) {
        this.prerequisites = prerequisites != null ? prerequisites.clone() : new String[0];
    }
}
