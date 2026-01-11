package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SyncRaceTemplatesPacket {

    private final List<RaceTemplate> templates;

    public SyncRaceTemplatesPacket(List<RaceTemplate> templates) {
        this.templates = templates;
    }

    public static void encode(SyncRaceTemplatesPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.templates.size());
        for (RaceTemplate template : packet.templates) {
            // Basic info
            buf.writeUtf(template.getId() != null ? template.getId() : "");
            buf.writeUtf(template.getName() != null ? template.getName() : "");
            buf.writeUtf(template.getDescription() != null ? template.getDescription() : "");

            // Base stats
            buf.writeInt(template.getBaseStrength());
            buf.writeInt(template.getBaseAgility());
            buf.writeInt(template.getBaseIntelligence());

            // Flavor text
            buf.writeInt(template.getAverageLifespan());
            String[] heightRange = template.getHeightRange();
            buf.writeInt(heightRange != null && heightRange.length >= 2 ? 2 : 0);
            if (heightRange != null && heightRange.length >= 2) {
                buf.writeUtf(heightRange[0]);
                buf.writeUtf(heightRange[1]);
            }
            String[] appearanceTraits = template.getAppearanceTraits();
            buf.writeInt(appearanceTraits != null ? appearanceTraits.length : 0);
            if (appearanceTraits != null) {
                for (String trait : appearanceTraits) {
                    buf.writeUtf(trait);
                }
            }
            String[] distinguishingFeatures = template.getDistinguishingFeatures();
            buf.writeInt(distinguishingFeatures != null ? distinguishingFeatures.length : 0);
            if (distinguishingFeatures != null) {
                for (String feature : distinguishingFeatures) {
                    buf.writeUtf(feature);
                }
            }

            // Specializations
            List<RaceSpecialization> specializations = template.getSpecializations();
            buf.writeInt(specializations != null ? specializations.size() : 0);
            if (specializations != null) {
                for (RaceSpecialization spec : specializations) {
                    buf.writeUtf(spec.getId() != null ? spec.getId() : "");
                    buf.writeUtf(spec.getName() != null ? spec.getName() : "");
                    buf.writeUtf(spec.getDescription() != null ? spec.getDescription() : "");
                    buf.writeInt(spec.getPuCost());
                    buf.writeInt(spec.getStrengthBonus());
                    buf.writeInt(spec.getAgilityBonus());
                    buf.writeInt(spec.getIntelligenceBonus());
                    String[] abilities = spec.getAbilities();
                    buf.writeInt(abilities != null ? abilities.length : 0);
                    if (abilities != null) {
                        for (String ability : abilities) {
                            buf.writeUtf(ability);
                        }
                    }
                    String[] restrictions = spec.getRestrictions();
                    buf.writeInt(restrictions != null ? restrictions.length : 0);
                    if (restrictions != null) {
                        for (String restriction : restrictions) {
                            buf.writeUtf(restriction);
                        }
                    }
                }
            }

            // Positive attributes
            List<RaceAttribute> positiveAttrs = template.getPositiveAttributes();
            buf.writeInt(positiveAttrs != null ? positiveAttrs.size() : 0);
            if (positiveAttrs != null) {
                for (RaceAttribute attr : positiveAttrs) {
                    encodeAttribute(buf, attr);
                }
            }

            // Negative attributes
            List<RaceAttribute> negativeAttrs = template.getNegativeAttributes();
            buf.writeInt(negativeAttrs != null ? negativeAttrs.size() : 0);
            if (negativeAttrs != null) {
                for (RaceAttribute attr : negativeAttrs) {
                    encodeAttribute(buf, attr);
                }
            }

            buf.writeBoolean(template.isCustom());
        }
    }

    private static void encodeAttribute(FriendlyByteBuf buf, RaceAttribute attr) {
        buf.writeUtf(attr.getId() != null ? attr.getId() : "");
        buf.writeUtf(attr.getName() != null ? attr.getName() : "");
        buf.writeUtf(attr.getDescription() != null ? attr.getDescription() : "");
        buf.writeBoolean(attr.isPositive());
        buf.writeBoolean(attr.isGenetic());
        buf.writeInt(attr.getPuCost());
        buf.writeInt(attr.getStrengthBonus());
        buf.writeInt(attr.getAgilityBonus());
        buf.writeInt(attr.getIntelligenceBonus());
        String[] prerequisites = attr.getPrerequisites();
        buf.writeInt(prerequisites != null ? prerequisites.length : 0);
        if (prerequisites != null) {
            for (String prereq : prerequisites) {
                buf.writeUtf(prereq);
            }
        }
    }

    public static SyncRaceTemplatesPacket decode(FriendlyByteBuf buf) {
        int count = buf.readInt();
        List<RaceTemplate> templates = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            RaceTemplate template = new RaceTemplate();

            // Basic info
            template.setId(buf.readUtf());
            template.setName(buf.readUtf());
            template.setDescription(buf.readUtf());

            // Base stats
            template.setBaseStrength(buf.readInt());
            template.setBaseAgility(buf.readInt());
            template.setBaseIntelligence(buf.readInt());

            // Flavor text
            template.setAverageLifespan(buf.readInt());
            int heightRangeCount = buf.readInt();
            if (heightRangeCount == 2) {
                template.setHeightRange(new String[] { buf.readUtf(), buf.readUtf() });
            }
            int appearanceCount = buf.readInt();
            String[] appearanceTraits = new String[appearanceCount];
            for (int j = 0; j < appearanceCount; j++) {
                appearanceTraits[j] = buf.readUtf();
            }
            template.setAppearanceTraits(appearanceTraits);
            int featuresCount = buf.readInt();
            String[] distinguishingFeatures = new String[featuresCount];
            for (int j = 0; j < featuresCount; j++) {
                distinguishingFeatures[j] = buf.readUtf();
            }
            template.setDistinguishingFeatures(distinguishingFeatures);

            // Specializations
            int specCount = buf.readInt();
            List<RaceSpecialization> specializations = new ArrayList<>();
            for (int j = 0; j < specCount; j++) {
                RaceSpecialization spec = new RaceSpecialization();
                spec.setId(buf.readUtf());
                spec.setName(buf.readUtf());
                spec.setDescription(buf.readUtf());
                spec.setPuCost(buf.readInt());
                spec.setStrengthBonus(buf.readInt());
                spec.setAgilityBonus(buf.readInt());
                spec.setIntelligenceBonus(buf.readInt());
                int abilitiesCount = buf.readInt();
                String[] abilities = new String[abilitiesCount];
                for (int k = 0; k < abilitiesCount; k++) {
                    abilities[k] = buf.readUtf();
                }
                spec.setAbilities(abilities);
                int restrictionsCount = buf.readInt();
                String[] restrictions = new String[restrictionsCount];
                for (int k = 0; k < restrictionsCount; k++) {
                    restrictions[k] = buf.readUtf();
                }
                spec.setRestrictions(restrictions);
                specializations.add(spec);
            }
            template.setSpecializations(specializations);

            // Positive attributes
            int positiveCount = buf.readInt();
            List<RaceAttribute> positiveAttrs = new ArrayList<>();
            for (int j = 0; j < positiveCount; j++) {
                positiveAttrs.add(decodeAttribute(buf));
            }
            template.setPositiveAttributes(positiveAttrs);

            // Negative attributes
            int negativeCount = buf.readInt();
            List<RaceAttribute> negativeAttrs = new ArrayList<>();
            for (int j = 0; j < negativeCount; j++) {
                negativeAttrs.add(decodeAttribute(buf));
            }
            template.setNegativeAttributes(negativeAttrs);

            template.setCustom(buf.readBoolean());
            templates.add(template);
        }
        return new SyncRaceTemplatesPacket(templates);
    }

    private static RaceAttribute decodeAttribute(FriendlyByteBuf buf) {
        RaceAttribute attr = new RaceAttribute();
        attr.setId(buf.readUtf());
        attr.setName(buf.readUtf());
        attr.setDescription(buf.readUtf());
        attr.setPositive(buf.readBoolean());
        attr.setGenetic(buf.readBoolean());
        attr.setPuCost(buf.readInt());
        attr.setStrengthBonus(buf.readInt());
        attr.setAgilityBonus(buf.readInt());
        attr.setIntelligenceBonus(buf.readInt());
        int prereqCount = buf.readInt();
        String[] prerequisites = new String[prereqCount];
        for (int i = 0; i < prereqCount; i++) {
            prerequisites[i] = buf.readUtf();
        }
        attr.setPrerequisites(prerequisites);
        return attr;
    }

    public static void handle(SyncRaceTemplatesPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            RaceTemplateManager manager = RaceTemplateManager.getInstance();
            manager.clear();
            for (RaceTemplate template : packet.templates) {
                manager.add(template);
            }
            BellaMod.LOGGER.info("Synced {} race templates to client", packet.templates.size());
        }));
        ctx.get().setPacketHandled(true);
    }
}
