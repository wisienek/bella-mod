package net.wisienek.bellamod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Represents a race specialization.
 * Each race can have multiple specializations, but a character can only have
 * ONE.
 */
public class RaceSpecialization {
    private String id;
    private String name;
    private String description;
    private int puCost; // Cost in PU to acquire
    private int strengthBonus;
    private int agilityBonus;
    private int intelligenceBonus;
    private String[] abilities; // List of special abilities granted
    private String[] restrictions; // List of restrictions/penalties

    public RaceSpecialization() {
        this.id = "";
        this.name = "";
        this.description = "";
        this.puCost = 0;
        this.strengthBonus = 0;
        this.agilityBonus = 0;
        this.intelligenceBonus = 0;
        this.abilities = new String[0];
        this.restrictions = new String[0];
    }

    public RaceSpecialization(String id, String name, String description, int puCost, int strengthBonus,
            int agilityBonus, int intelligenceBonus, String[] abilities, String[] restrictions) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.puCost = puCost;
        this.strengthBonus = strengthBonus;
        this.agilityBonus = agilityBonus;
        this.intelligenceBonus = intelligenceBonus;
        this.abilities = abilities != null ? abilities : new String[0];
        this.restrictions = restrictions != null ? restrictions : new String[0];
    }

    public static final Codec<RaceSpecialization> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(RaceSpecialization::getId),
            Codec.STRING.fieldOf("name").forGetter(RaceSpecialization::getName),
            Codec.STRING.fieldOf("description").orElse("").forGetter(RaceSpecialization::getDescription),
            Codec.INT.fieldOf("pu_cost").orElse(0).forGetter(RaceSpecialization::getPuCost),
            Codec.INT.fieldOf("strength_bonus").orElse(0).forGetter(RaceSpecialization::getStrengthBonus),
            Codec.INT.fieldOf("agility_bonus").orElse(0).forGetter(RaceSpecialization::getAgilityBonus),
            Codec.INT.fieldOf("intelligence_bonus").orElse(0).forGetter(RaceSpecialization::getIntelligenceBonus),
            Codec.STRING.listOf().optionalFieldOf("abilities", java.util.List.of())
                    .forGetter(s -> java.util.List.of(s.getAbilities())),
            Codec.STRING.listOf().optionalFieldOf("restrictions", java.util.List.of())
                    .forGetter(s -> java.util.List.of(s.getRestrictions())))
            .apply(instance, (id, name, description, puCost, strengthBonus, agilityBonus, intelligenceBonus,
                    abilities, restrictions) -> {
                RaceSpecialization spec = new RaceSpecialization();
                spec.setId(id);
                spec.setName(name);
                spec.setDescription(description);
                spec.setPuCost(puCost);
                spec.setStrengthBonus(strengthBonus);
                spec.setAgilityBonus(agilityBonus);
                spec.setIntelligenceBonus(intelligenceBonus);
                spec.setAbilities(abilities.toArray(new String[0]));
                spec.setRestrictions(restrictions.toArray(new String[0]));
                return spec;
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

    public String[] getAbilities() {
        return abilities != null ? abilities.clone() : new String[0];
    }

    public void setAbilities(String[] abilities) {
        this.abilities = abilities != null ? abilities.clone() : new String[0];
    }

    public String[] getRestrictions() {
        return restrictions != null ? restrictions.clone() : new String[0];
    }

    public void setRestrictions(String[] restrictions) {
        this.restrictions = restrictions != null ? restrictions.clone() : new String[0];
    }
}
