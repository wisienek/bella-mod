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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

public class UpdateRacePacket {

    private final String raceId;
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

    public UpdateRacePacket(String raceId, String name, String description, int baseStrength, int baseAgility,
            int baseIntelligence, int averageLifespan, String[] heightRange, String[] appearanceTraits,
            String[] distinguishingFeatures, List<RaceSpecialization> specializations,
            List<RaceAttribute> positiveAttributes, List<RaceAttribute> negativeAttributes, RaceType raceType,
            String parentRaceId, String parentRace1Id, String parentRace2Id, String playerModelTemplate) {
        this.raceId = raceId;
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

    public static void encode(UpdateRacePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.raceId);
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
            CreateRacePacket.encodeSpecialization(buf, spec);
        }
        buf.writeInt(packet.positiveAttributes.size());
        for (RaceAttribute attr : packet.positiveAttributes) {
            CreateRacePacket.encodeAttribute(buf, attr);
        }
        buf.writeInt(packet.negativeAttributes.size());
        for (RaceAttribute attr : packet.negativeAttributes) {
            CreateRacePacket.encodeAttribute(buf, attr);
        }
        buf.writeUtf(packet.raceType.name());
        buf.writeUtf(packet.parentRaceId);
        buf.writeUtf(packet.parentRace1Id);
        buf.writeUtf(packet.parentRace2Id);
        buf.writeUtf(packet.playerModelTemplate);
    }

    public static UpdateRacePacket decode(FriendlyByteBuf buf) {
        String raceId = buf.readUtf();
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
            specializations.add(CreateRacePacket.decodeSpecialization(buf));
        }
        int posAttrCount = buf.readInt();
        List<RaceAttribute> positiveAttributes = new ArrayList<>();
        for (int i = 0; i < posAttrCount; i++) {
            positiveAttributes.add(CreateRacePacket.decodeAttribute(buf));
        }
        int negAttrCount = buf.readInt();
        List<RaceAttribute> negativeAttributes = new ArrayList<>();
        for (int i = 0; i < negAttrCount; i++) {
            negativeAttributes.add(CreateRacePacket.decodeAttribute(buf));
        }
        RaceType raceType = RaceType.fromString(buf.readUtf());
        String parentRaceId = buf.readUtf();
        String parentRace1Id = buf.readUtf();
        String parentRace2Id = buf.readUtf();
        String playerModelTemplate = buf.readUtf();
        return new UpdateRacePacket(raceId, name, description, baseStrength, baseAgility, baseIntelligence,
                averageLifespan, heightRange, appearanceTraits, distinguishingFeatures, specializations,
                positiveAttributes, negativeAttributes, raceType, parentRaceId, parentRace1Id, parentRace2Id,
                playerModelTemplate);
    }

    public static void handle(UpdateRacePacket packet, Supplier<NetworkEvent.Context> ctx) {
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
            RaceTemplate existing = manager.get(packet.raceId);
            if (existing == null) {
                admin.sendSystemMessage(Component.translatable("bellamod.admin.race.not_found", packet.raceId));
                return;
            }

            // Preserve all formatting codes in name/description
            String colorizedName = TextSanitizer.colorizeLegacy(packet.name);
            String colorizedDescription = TextSanitizer.colorizeLegacy(packet.description);

            // Update the template
            existing.setName(colorizedName);
            existing.setDescription(colorizedDescription);
            existing.setBaseStrength(packet.baseStrength);
            existing.setBaseAgility(packet.baseAgility);
            existing.setBaseIntelligence(packet.baseIntelligence);
            existing.setAverageLifespan(packet.averageLifespan);
            existing.setHeightRange(packet.heightRange);
            existing.setAppearanceTraits(packet.appearanceTraits);
            existing.setDistinguishingFeatures(packet.distinguishingFeatures);
            existing.setSpecializations(packet.specializations);
            existing.setPositiveAttributes(packet.positiveAttributes);
            existing.setNegativeAttributes(packet.negativeAttributes);
            existing.setRaceType(packet.raceType);
            existing.setParentRaceId(packet.parentRaceId);
            existing.setParentRace1Id(packet.parentRace1Id);
            existing.setParentRace2Id(packet.parentRace2Id);
            existing.setPlayerModelTemplate(packet.playerModelTemplate);
            existing.setCustom(true);

            RaceTemplateFileManager.saveTemplate(server, existing);

            Collection<RaceTemplate> allTemplates = RaceTemplateManager.getInstance().getAll();
            NetworkHandler.broadcastToAll(server, new SyncRaceTemplatesPacket(new ArrayList<>(allTemplates)));

            admin.sendSystemMessage(Component.translatable("bellamod.admin.race.updated", colorizedName));
            BellaMod.LOGGER.info("Admin {} edited race: {} (ID: {})",
                    admin.getName().getString(), colorizedName, packet.raceId);
        });
        ctx.get().setPacketHandled(true);
    }
}
