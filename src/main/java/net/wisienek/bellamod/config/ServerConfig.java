package net.wisienek.bellamod.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class ServerConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue INITIAL_SKILL_POINTS;

    static {
        BUILDER.push("Character Creation");

        INITIAL_SKILL_POINTS = BUILDER
                .comment("Initial Ability Points (AP) that new characters start with when creating their character")
                .comment("This is the starting amount of AP available during character creation")
                .defineInRange("initialSkillPoints", 35, 0, Integer.MAX_VALUE);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    public static int getInitialSkillPoints() {
        return INITIAL_SKILL_POINTS.get();
    }
}
