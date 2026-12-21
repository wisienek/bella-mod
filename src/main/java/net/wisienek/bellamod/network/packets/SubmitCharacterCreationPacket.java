package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SubmitCharacterCreationPacket {

    private final String characterName;
    private final String characterLastname;
    private final int age;
    private final int looksAge;
    private final String dateOfBirth;
    private final String forumCharacterSheetUrl;
    private final String description;
    private final String personality;
    private final String appearance;
    private final String oocNotes;
    private final String raceId;
    private final String raceSpecialization;
    private final List<String> selectedAttributeIds;
    private final List<String> selectedAbilityTemplateIds;

    public SubmitCharacterCreationPacket(
            String characterName, String characterLastname, int age, int looksAge, String dateOfBirth,
            String forumCharacterSheetUrl, String description, String personality, String appearance, String oocNotes,
            String raceId, String raceSpecialization, List<String> selectedAttributeIds,
            List<String> selectedAbilityTemplateIds) {
        this.characterName = characterName;
        this.characterLastname = characterLastname;
        this.age = age;
        this.looksAge = looksAge;
        this.dateOfBirth = dateOfBirth;
        this.forumCharacterSheetUrl = forumCharacterSheetUrl != null ? forumCharacterSheetUrl : "";
        this.description = description != null ? description : "";
        this.personality = personality != null ? personality : "";
        this.appearance = appearance != null ? appearance : "";
        this.oocNotes = oocNotes != null ? oocNotes : "";
        this.raceId = raceId;
        this.raceSpecialization = raceSpecialization;
        this.selectedAttributeIds = selectedAttributeIds != null ? new ArrayList<>(selectedAttributeIds)
                : new ArrayList<>();
        this.selectedAbilityTemplateIds = selectedAbilityTemplateIds != null
                ? new ArrayList<>(selectedAbilityTemplateIds)
                : new ArrayList<>();
    }

    public static void encode(SubmitCharacterCreationPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.characterName);
        buf.writeUtf(packet.characterLastname);
        buf.writeInt(packet.age);
        buf.writeInt(packet.looksAge);
        buf.writeUtf(packet.dateOfBirth);
        buf.writeUtf(packet.forumCharacterSheetUrl);
        buf.writeUtf(packet.description);
        buf.writeUtf(packet.personality);
        buf.writeUtf(packet.appearance);
        buf.writeUtf(packet.oocNotes);
        buf.writeUtf(packet.raceId);
        buf.writeUtf(packet.raceSpecialization != null ? packet.raceSpecialization : "");
        buf.writeInt(packet.selectedAttributeIds.size());
        for (String attrId : packet.selectedAttributeIds) {
            buf.writeUtf(attrId);
        }
        buf.writeInt(packet.selectedAbilityTemplateIds.size());
        for (String abilityId : packet.selectedAbilityTemplateIds) {
            buf.writeUtf(abilityId);
        }
    }

    public static SubmitCharacterCreationPacket decode(FriendlyByteBuf buf) {
        String characterName = buf.readUtf();
        String characterLastname = buf.readUtf();
        int age = buf.readInt();
        int looksAge = buf.readInt();
        String dateOfBirth = buf.readUtf();
        String forumCharacterSheetUrl = buf.readUtf();
        String description = buf.readUtf();
        String personality = buf.readUtf();
        String appearance = buf.readUtf();
        String oocNotes = buf.readUtf();
        String raceId = buf.readUtf();
        String raceSpecialization = buf.readUtf();
        int attrCount = buf.readInt();
        List<String> selectedAttributeIds = new ArrayList<>();
        for (int i = 0; i < attrCount; i++) {
            selectedAttributeIds.add(buf.readUtf());
        }
        int abilityCount = buf.readInt();
        List<String> selectedAbilityTemplateIds = new ArrayList<>();
        for (int i = 0; i < abilityCount; i++) {
            selectedAbilityTemplateIds.add(buf.readUtf());
        }
        return new SubmitCharacterCreationPacket(characterName, characterLastname, age, looksAge, dateOfBirth,
                forumCharacterSheetUrl, description, personality, appearance, oocNotes,
                raceId, raceSpecialization, selectedAttributeIds, selectedAbilityTemplateIds);
    }

    public static void handle(SubmitCharacterCreationPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;
            if (!PermissionHandler.canEditOwnProfile(player))
                return;

            PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());

            // Check if character is already created (has raceId)
            if (data.getRaceId() != null && !data.getRaceId().isEmpty()) {
                player.sendSystemMessage(Component.translatable("bellamod.character.creation.already_created"));
                return;
            }

            // Validate race exists
            RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(packet.raceId);
            if (raceTemplate == null) {
                player.sendSystemMessage(Component.translatable("bellamod.character.creation.invalid_race"));
                return;
            }

            AbilityTemplateManager abilityManager = AbilityTemplateManager.getInstance();
            int pendingLimit = ServerConfig.getMaxPendingAbilities();
            int pendingToAdd = 0;
            for (String abilityEntry : packet.selectedAbilityTemplateIds) {
                String abilityId;
                int level = 1;
                if (abilityEntry.contains(":")) {
                    String[] parts = abilityEntry.split(":", 2);
                    abilityId = parts[0];
                    try {
                        level = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException e) {
                        level = 1;
                    }
                } else {
                    abilityId = abilityEntry;
                }
                AbilityTemplate ability = abilityManager.get(abilityId);
                if (ability != null && ability.isAvailableAtCreation() && ability.isWhitelisted(player.getUUID())) {
                    level = Math.max(1, Math.min(ability.getCreationMaxLevel(), level));
                    if (ability.needsApproval(level)) {
                        pendingToAdd++;
                    }
                }
            }
            if (pendingLimit >= 0 && data.getPendingAbilityCount() + pendingToAdd > pendingLimit) {
                player.sendSystemMessage(Component.translatable(
                        "bellamod.ability.selection.error.pending_limit_reached", pendingLimit));
                return;
            }

            // Set basic character info
            data.setName(packet.characterName);
            data.setLastname(packet.characterLastname);
            data.setAge(packet.age);
            data.setLooksAge(packet.looksAge);
            data.setDateOfBirth(packet.dateOfBirth);
            data.setForumCharacterSheetUrl(packet.forumCharacterSheetUrl);
            data.setDescription(packet.description);
            data.setPersonality(packet.personality);
            data.setAppearance(packet.appearance);
            data.setOocNotes(packet.oocNotes);
            data.setRace(raceTemplate.getName());
            data.setRaceId(packet.raceId);
            data.setRaceSpecialization(packet.raceSpecialization);
            data.setSelectedAttributeIds(packet.selectedAttributeIds);

            // Get initial skill points from server config
            int initialSkillPoints = ServerConfig.getInitialSkillPoints();

            // Server-side cost validation - recalculate to prevent cheating
            int totalCost = 0;

            // Calculate specialization cost
            if (packet.raceSpecialization != null && !packet.raceSpecialization.isEmpty()) {
                for (RaceSpecialization spec : raceTemplate.getSpecializations()) {
                    if (spec.getId().equals(packet.raceSpecialization)) {
                        totalCost += spec.getPuCost();
                        break;
                    }
                }
            }

            // Calculate positive attributes cost
            for (RaceAttribute attr : raceTemplate.getPositiveAttributes()) {
                if (packet.selectedAttributeIds.contains(attr.getId())) {
                    totalCost += attr.getPuCost();
                }
            }

            for (String abilityEntry : packet.selectedAbilityTemplateIds) {
                String abilityId;
                int level = 1;

                if (abilityEntry.contains(":")) {
                    String[] parts = abilityEntry.split(":", 2);
                    abilityId = parts[0];
                    try {
                        level = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException e) {
                        level = 1;
                    }
                } else {
                    abilityId = abilityEntry;
                }

                AbilityTemplate ability = abilityManager.get(abilityId);
                if (ability != null && ability.isAvailableAtCreation() && ability.isWhitelisted(player.getUUID())) {
                    level = Math.max(1, Math.min(ability.getCreationMaxLevel(), level));
                    int cumulativeCost = 0;
                    for (int i = 1; i <= level; i++) {
                        cumulativeCost += ability.calculateCost(i);
                    }
                    totalCost += cumulativeCost;
                }
            }

            if (totalCost > initialSkillPoints) {
                player.sendSystemMessage(Component.translatable(
                        "bellamod.character.creation.error.insufficient_points_server",
                        totalCost, initialSkillPoints));
                return;
            }

            data.setAvailableSkillPoints(initialSkillPoints - totalCost);

            for (String abilityEntry : packet.selectedAbilityTemplateIds) {
                String abilityId;
                int level = 1;

                if (abilityEntry.contains(":")) {
                    String[] parts = abilityEntry.split(":", 2);
                    abilityId = parts[0];
                    try {
                        level = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException e) {
                        level = 1;
                    }
                } else {
                    abilityId = abilityEntry;
                }

                AbilityTemplate ability = abilityManager.get(abilityId);
                if (ability != null && ability.isAvailableAtCreation() && ability.isWhitelisted(player.getUUID())) {
                    level = Math.max(1, Math.min(ability.getCreationMaxLevel(), level));
                    CharacterAbility characterAbility = ability.createAbility(level);

                    int cumulativeCost = 0;
                    for (int i = 1; i <= level; i++) {
                        cumulativeCost += ability.calculateCost(i);
                    }
                    characterAbility.setCost(cumulativeCost);

                    AbilityStatus status = ability.needsApproval(level) ? AbilityStatus.PENDING : AbilityStatus.APPROVED;
                    characterAbility.setStatus(status);

                    data.addAbility(characterAbility);
                }
            }

            data.recalculateStats();

            CharacterDataManager.getInstance().saveData(player.getUUID());

            NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));

            player.sendSystemMessage(Component.translatable("bellamod.character.creation.success"));
        });
        ctx.get().setPacketHandled(true);
    }
}
