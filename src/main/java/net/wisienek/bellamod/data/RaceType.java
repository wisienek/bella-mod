package net.wisienek.bellamod.data;

/**
 * Represents the type of a race.
 * - BASE: A standalone base race (Human, Elf, Dwarf, etc.)
 * - SUB_RACE: A sub-race or specialization variant of a base race
 * - MIXED: A hybrid/mixed race combining two parent races
 */
public enum RaceType {
    BASE,
    SUB_RACE,
    MIXED;

    public static RaceType fromString(String str) {
        if (str == null || str.isEmpty()) {
            return BASE;
        }
        try {
            return valueOf(str.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BASE;
        }
    }
}
