package net.wisienek.bellamod.data;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.wisienek.bellamod.BellaMod;

public class ModRegistries {
    public static final ResourceKey<Registry<AbilityTemplate>> ABILITY_TEMPLATES = ResourceKey
            .createRegistryKey(new ResourceLocation(BellaMod.MOD_ID, "ability_templates"));
    public static final ResourceKey<Registry<RaceTemplate>> RACE_TEMPLATES = ResourceKey
            .createRegistryKey(new ResourceLocation(BellaMod.MOD_ID, "race_templates"));
}
