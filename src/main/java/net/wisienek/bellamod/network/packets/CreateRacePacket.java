package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.data.RaceType;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;
import net.wisienek.bellamod.util.RaceTemplateFileManager;
import net.wisienek.bellamod.util.TextSanitizer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

public class CreateRacePacket {

    private final String id;
    private final String name;
    private final String description;
    private final int baseStrength;
    private final int baseAgility;
    private final int baseIntelligence;
    private final int averageLifespan;
    private final String[] heightRange;
    private final String[] appearanceTraits;
    private final String[] distinguishingFeatures;
    private final List<RaceSpecialization> specializations;
    private final List<RaceAttribute> positiveAttributes;
    private final List<RaceAttribute> negativeAttributes;
    private final RaceType raceType;
    private final String parentRaceId;
    private final String parentRace1Id;
    private final String parentRace2Id;
    private final String playerModelTemplate;

    public CreateRacePacket(String id, String name, String description, int baseStrength, int baseAgility,
            int baseIntelligence, int averageLifespan, String[] heightRange, String[] appearanceTraits,
            String[] distinguishingFeatures, List<RaceSpecialization> specializations,
            List<RaceAttribute> positiveAttributes, List<RaceAttribute> negativeAttributes, RaceType raceType,
            String parentRaceId, String parentRace1Id, String parentRace2Id, String playerModelTemplate) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.baseStrength = baseStrength;
        this.baseAgility = baseAgility;
        this.baseIntelligence = baseIntelligence;
        this.averageLifespan = averageLifespan;
        this.heightRange = heightRange != null ? heightRange.clone() : new String[] { "165", "180" };
        this.appearanceTraits = appearanceTraits != null ? appearanceTraits.clone() : new String[0];
        this.distinguishingFeatures = distinguishingFeatures != null ? distinguishingFeatures.clone() : new String[0];
        this.specializations = specializations != null ? new ArrayList<>(specializations) : new ArrayList<>();
        this.positiveAttributes = positiveAttributes != null ? new ArrayList<>(positiveAttributes)
                : new ArrayList<>();
        this.negativeAttributes = negativeAttributes != null ? new ArrayList<>(negativeAttributes)
                : new ArrayList<>();
        this.raceType = raceType != null ? raceType : RaceType.BASE;
        this.parentRaceId = parentRaceId != null ? parentRaceId : "";
        this.parentRace1Id = parentRace1Id != null ? parentRace1Id : "";
        this.parentRace2Id = parentRace2Id != null ? parentRace2Id : "";
        this.playerModelTemplate = playerModelTemplate != null ? playerModelTemplate : "";
    }

    public static void encode(CreateRacePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.id);
        buf.writeUtf(packet.name);
        buf.writeUtf(packet.description);
        buf.writeInt(packet.baseStrength);
        buf.writeInt(packet.baseAgility);
        buf.writeInt(packet.baseIntelligence);
        buf.writeInt(packet.averageLifespan);
        buf.writeInt(packet.heightRange.length);
        for (String h : packet.heightRange) {
            buf.writeUtf(h);
        }
        buf.writeInt(packet.appearanceTraits.length);
        for (String trait : packet.appearanceTraits) {
            buf.writeUtf(trait);
        }
        buf.writeInt(packet.distinguishingFeatures.length);
        for (String feature : packet.distinguishingFeatures) {
            buf.writeUtf(feature);
        }
        buf.writeInt(packet.specializations.size());
        for (RaceSpecialization spec : packet.specializations) {
            encodeSpecialization(buf, spec);
        }
        buf.writeInt(packet.positiveAttributes.size());
        for (RaceAttribute attr : packet.positiveAttributes) {
            encodeAttribute(buf, attr);
        }
        buf.writeInt(packet.negativeAttributes.size());
        for (RaceAttribute attr : packet.negativeAttributes) {
            encodeAttribute(buf, attr);
        }
        buf.writeUtf(packet.raceType.name());
        buf.writeUtf(packet.parentRaceId);
        buf.writeUtf(packet.parentRace1Id);
        buf.writeUtf(packet.parentRace2Id);
        buf.writeUtf(packet.playerModelTemplate);
    }

    public static void encodeSpecialization(FriendlyByteBuf buf, RaceSpecialization spec) {
        buf.writeUtf(spec.getId());
        buf.writeUtf(spec.getName());
        buf.writeUtf(spec.getDescription());
        buf.writeInt(spec.getPuCost());
        buf.writeInt(spec.getStrengthBonus());
        buf.writeInt(spec.getAgilityBonus());
        buf.writeInt(spec.getIntelligenceBonus());
        String[] abilities = spec.getAbilities();
        buf.writeInt(abilities.length);
        for (String ability : abilities) {
            buf.writeUtf(ability);
        }
        String[] restrictions = spec.getRestrictions();
        buf.writeInt(restrictions.length);
        for (String restriction : restrictions) {
            buf.writeUtf(restriction);
        }
    }

    public static void encodeAttribute(FriendlyByteBuf buf, RaceAttribute attr) {
        buf.writeUtf(attr.getId());
        buf.writeUtf(attr.getName());
        buf.writeUtf(attr.getDescription());
        buf.writeBoolean(attr.isPositive());
        buf.writeBoolean(attr.isGenetic());
        buf.writeInt(attr.getPuCost());
        buf.writeInt(attr.getStrengthBonus());
        buf.writeInt(attr.getAgilityBonus());
        buf.writeInt(attr.getIntelligenceBonus());
        String[] prerequisites = attr.getPrerequisites();
        buf.writeInt(prerequisites.length);
        for (String prereq : prerequisites) {
            buf.writeUtf(prereq);
        }
    }

    public static CreateRacePacket decode(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String name = buf.readUtf();
        String description = buf.readUtf();
        int baseStrength = buf.readInt();
        int baseAgility = buf.readInt();
        int baseIntelligence = buf.readInt();
        int averageLifespan = buf.readInt();
        int heightCount = buf.readInt();
        String[] heightRange = new String[heightCount];
        for (int i = 0; i < heightCount; i++) {
            heightRange[i] = buf.readUtf();
        }
        int traitsCount = buf.readInt();
        String[] appearanceTraits = new String[traitsCount];
        for (int i = 0; i < traitsCount; i++) {
            appearanceTraits[i] = buf.readUtf();
        }
        int featuresCount = buf.readInt();
        String[] distinguishingFeatures = new String[featuresCount];
        for (int i = 0; i < featuresCount; i++) {
            distinguishingFeatures[i] = buf.readUtf();
        }
        int specCount = buf.readInt();
        List<RaceSpecialization> specializations = new ArrayList<>();
        for (int i = 0; i < specCount; i++) {
            specializations.add(decodeSpecialization(buf));
        }
        int posAttrCount = buf.readInt();
        List<RaceAttribute> positiveAttributes = new ArrayList<>();
        for (int i = 0; i < posAttrCount; i++) {
            positiveAttributes.add(decodeAttribute(buf));
        }
        int negAttrCount = buf.readInt();
        List<RaceAttribute> negativeAttributes = new ArrayList<>();
        for (int i = 0; i < negAttrCount; i++) {
            negativeAttributes.add(decodeAttribute(buf));
        }
        RaceType raceType = RaceType.fromString(buf.readUtf());
        String parentRaceId = buf.readUtf();
        String parentRace1Id = buf.readUtf();
        String parentRace2Id = buf.readUtf();
        String playerModelTemplate = buf.readUtf();
        return new CreateRacePacket(id, name, description, baseStrength, baseAgility, baseIntelligence,
                averageLifespan, heightRange, appearanceTraits, distinguishingFeatures, specializations,
                positiveAttributes, negativeAttributes, raceType, parentRaceId, parentRace1Id, parentRace2Id,
                playerModelTemplate);
    }

    public static RaceSpecialization decodeSpecialization(FriendlyByteBuf buf) {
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
        for (int i = 0; i < abilitiesCount; i++) {
            abilities[i] = buf.readUtf();
        }
        spec.setAbilities(abilities);
        int restrictionsCount = buf.readInt();
        String[] restrictions = new String[restrictionsCount];
        for (int i = 0; i < restrictionsCount; i++) {
            restrictions[i] = buf.readUtf();
        }
        spec.setRestrictions(restrictions);
        return spec;
    }

    public static RaceAttribute decodeAttribute(FriendlyByteBuf buf) {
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

    public static void handle(CreateRacePacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer admin = ctx.get().getSender();
            if (admin == null)
                return;

            if (!PermissionHandler.canEditAllProfiles(admin)) {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            MinecraftServer server = admin.getServer();
            if (server == null) {
                return;
            }

            RaceTemplateManager manager = RaceTemplateManager.getInstance();

            // Preserve all formatting codes in name/description
            String colorizedName = TextSanitizer.colorizeLegacy(packet.name);
            String colorizedDescription = TextSanitizer.colorizeLegacy(packet.description);

            // Ensure unique ID
            String baseSlug = TextSanitizer.slugify(packet.name);
            if (baseSlug.isBlank()) {
                baseSlug = "custom-race";
            }
            Path racesDir = RaceTemplateFileManager.getServerRacesDir(server);
            String uniqueSlug = ensureUniqueSlug(baseSlug, manager, racesDir);

            RaceTemplate template = new RaceTemplate();
            template.setId(uniqueSlug);
            template.setName(colorizedName);
            template.setDescription(colorizedDescription);
            template.setBaseStrength(packet.baseStrength);
            template.setBaseAgility(packet.baseAgility);
            template.setBaseIntelligence(packet.baseIntelligence);
            template.setAverageLifespan(packet.averageLifespan);
            template.setHeightRange(packet.heightRange);
            template.setAppearanceTraits(packet.appearanceTraits);
            template.setDistinguishingFeatures(packet.distinguishingFeatures);
            template.setSpecializations(packet.specializations);
            template.setPositiveAttributes(packet.positiveAttributes);
            template.setNegativeAttributes(packet.negativeAttributes);
            template.setRaceType(packet.raceType);
            template.setParentRaceId(packet.parentRaceId);
            template.setParentRace1Id(packet.parentRace1Id);
            template.setParentRace2Id(packet.parentRace2Id);
            template.setPlayerModelTemplate(packet.playerModelTemplate);
            template.setCustom(true);

            manager.add(template);
            RaceTemplateFileManager.saveTemplate(server, template);

            Collection<RaceTemplate> allTemplates = RaceTemplateManager.getInstance().getAll();
            NetworkHandler.broadcastToAll(server, new SyncRaceTemplatesPacket(new ArrayList<>(allTemplates)));

            admin.sendSystemMessage(Component.translatable("bellamod.admin.race.created", colorizedName));
            BellaMod.LOGGER.info("Admin {} created race: {} (ID: {})",
                    admin.getName().getString(), colorizedName, uniqueSlug);
        });
        ctx.get().setPacketHandled(true);
    }

    private static String ensureUniqueSlug(String baseSlug, RaceTemplateManager manager, Path racesDir) {
        String candidate = baseSlug.isBlank() ? "custom-race" : baseSlug;
        int suffix = 2;
        while (manager.has(candidate) || Files.exists(racesDir.resolve(candidate + ".json"))) {
            candidate = baseSlug + "-" + suffix;
            suffix++;
        }
        return candidate;
    }
}
