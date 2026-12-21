package net.wisienek.bellamod.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Manages ability template files in the server data folder.
 * Handles copying default templates and detecting deleted files.
 */
public class AbilityTemplateFileManager {

    private static final String RESOURCE_PATH = "data/bellamod/ability_templates/";
    private static final String SERVER_DATA_PATH = "data/bellamod/ability_templates/";

    public static Path getServerAbilitiesDir(MinecraftServer server) {
        return server.getServerDirectory().toPath().resolve(SERVER_DATA_PATH);
    }

    public static void loadCustomTemplates(MinecraftServer server) {
        Path abilitiesDir = getServerAbilitiesDir(server);
        if (!Files.isDirectory(abilitiesDir)) {
            return;
        }
        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        int loaded = 0;
        try (var files = Files.list(abilitiesDir)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json")).toList()) {
                try {
                    JsonElement json = com.google.gson.JsonParser.parseString(Files.readString(file));
                    var parsed = AbilityTemplate.CODEC.parse(JsonOps.INSTANCE, json);
                    if (parsed.result().isEmpty()) {
                        BellaMod.LOGGER.warn("Failed to read ability template {}: {}", file.getFileName(),
                                parsed.error());
                        continue;
                    }
                    AbilityTemplate template = parsed.result().get();
                    if (!template.isCustom()) {
                        continue;
                    }
                    if (template.getId() == null || template.getId().isBlank()) {
                        String name = file.getFileName().toString();
                        template.setId(name.substring(0, name.length() - 5));
                    }
                    manager.add(template);
                    loaded++;
                } catch (Exception e) {
                    BellaMod.LOGGER.warn("Failed to load ability template {}", file.getFileName(), e);
                }
            }
        } catch (IOException e) {
            BellaMod.LOGGER.error("Error loading custom ability templates", e);
        }
        if (loaded > 0) {
            BellaMod.LOGGER.info("Loaded {} custom ability templates from server data", loaded);
        }
    }

    public static Path saveTemplate(MinecraftServer server, AbilityTemplate template) {
        Path abilitiesDir = getServerAbilitiesDir(server);
        try {
            Files.createDirectories(abilitiesDir);
            var result = AbilityTemplate.CODEC.encodeStart(JsonOps.INSTANCE, template);
            if (result.result().isEmpty()) {
                BellaMod.LOGGER.warn("Failed to encode ability template {}: {}", template.getId(), result.error());
                return null;
            }
            JsonElement json = result.result().get();
            String pretty = new GsonBuilder().setPrettyPrinting().create().toJson(json);
            Path targetFile = abilitiesDir.resolve(template.getId() + ".json");
            Files.writeString(targetFile, pretty, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return targetFile;
        } catch (Exception e) {
            BellaMod.LOGGER.error("Error saving ability template {}", template.getId(), e);
            return null;
        }
    }

    /**
     * Copy default ability templates from mod resources to server data folder.
     * Only copies files that don't already exist in the server folder.
     */
    public static void copyDefaultTemplates(MinecraftServer server) {
        Path serverDir = server.getServerDirectory().toPath();
        Path abilitiesDir = serverDir.resolve(SERVER_DATA_PATH);

        try {
            Files.createDirectories(abilitiesDir);

            String[] defaultTemplates = {
                    "adaptation_climbing.json", "adaptation_lockpicking.json", "adaptation_pickpocket.json",
                    "adaptation_riding.json", "adaptation_stealth.json", "adaptation_survival.json",
                    "adaptation_swimming.json", "adaptation_tracking.json", "craft_alchemy.json",
                    "craft_blacksmithing.json", "craft_cooking.json", "craft_enchanting.json",
                    "craft_jewelry.json", "craft_leatherworking.json", "craft_tailoring.json",
                    "craft_woodworking.json", "defensive_armor_heavy.json", "defensive_armor_light.json",
                    "defensive_block.json", "defensive_dodge.json", "defensive_shield.json",
                    "magic_alteration.json", "magic_conjuration.json", "magic_destruction.json",
                    "magic_healing.json", "magic_illusion.json", "magic_knowledge.json",
                    "magic_protection.json", "magic_rejection.json", "magic_telekinesis.json",
                    "offensive_axe.json", "offensive_bow.json", "offensive_crossbow.json",
                    "offensive_dagger.json", "offensive_mace.json", "offensive_spear.json",
                    "offensive_sword_one_handed.json", "offensive_sword_two_handed.json",
                    "offensive_unarmed.json", "science_astronomy.json", "science_engineering.json",
                    "science_herbalism.json", "science_history.json", "science_linguistics.json",
                    "science_mathematics.json", "science_medicine.json"
            };

            int copied = 0;
            for (String filename : defaultTemplates) {
                Path targetFile = abilitiesDir.resolve(filename);

                if (!Files.exists(targetFile)) {
                    String resourcePath = "/" + RESOURCE_PATH + filename;
                    try (InputStream is = AbilityTemplateFileManager.class.getResourceAsStream(resourcePath)) {
                        if (is == null) {
                            BellaMod.LOGGER.warn("Resource not found in mod jar: {}", resourcePath);
                            continue;
                        }
                        Files.copy(is, targetFile, StandardCopyOption.REPLACE_EXISTING);
                        copied++;
                        BellaMod.LOGGER.info("Copied default template: {}", filename);
                    } catch (Exception e) {
                        BellaMod.LOGGER.warn("Failed to copy template {}: {}", filename, e.getMessage());
                    }
                }
            }

            if (copied > 0) {
                BellaMod.LOGGER.info("Copied {} default ability templates to server data folder", copied);
            }
        } catch (IOException e) {
            BellaMod.LOGGER.error("Error copying default templates", e);
        }
    }

    public static void handleDeletedAbilities(MinecraftServer server) {
        Path serverDir = server.getServerDirectory().toPath();
        Path abilitiesDir = serverDir.resolve(SERVER_DATA_PATH);

        if (!Files.exists(abilitiesDir)) {
            return;
        }

        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        Collection<AbilityTemplate> allTemplates = manager.getAll();
        Set<String> fileTemplateIds = getTemplateIdsFromFiles(server);

        List<String> deletedTemplateIds = new ArrayList<>();
        for (AbilityTemplate template : allTemplates) {
            if (!fileTemplateIds.contains(template.getId())) {
                deletedTemplateIds.add(template.getId());
            }
        }

        CharacterDataManager dataManager = CharacterDataManager.getInstance();
        final int[] totalRefunded = { 0 };
        final int[] playersAffected = { 0 };

        Path characterDataDir = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                .resolve("bellamod_characters");

        if (!Files.exists(characterDataDir)) {
            BellaMod.LOGGER.warn("Character data directory not found: {}", characterDataDir);
        } else try {
            Files.walk(characterDataDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        return name.endsWith(".json") || name.endsWith(".dat");
                    })
                    .forEach(playerFile -> {
                        try {
                            String filename = playerFile.getFileName().toString();
                            boolean json = filename.endsWith(".json");
                            String uuidStr = filename.substring(0, filename.length() - (json ? 5 : 4));
                            UUID playerUUID = UUID.fromString(uuidStr);

                            PlayerCharacterData playerData = dataManager.getData(playerUUID);
                            if (playerData == null) {
                                try {
                                    if (json) {
                                        playerData = PlayerCharacterData.fromJSONString(Files.readString(playerFile),
                                                playerUUID);
                                    } else {
                                        CompoundTag tag = NbtIo.readCompressed(playerFile.toFile());
                                        playerData = new PlayerCharacterData(playerUUID);
                                        playerData.deserializeNBT(tag);
                                    }
                                } catch (Exception e) {
                                    BellaMod.LOGGER.warn("Failed to load player data from {}: {}", playerFile,
                                            e.getMessage());
                                    return;
                                }
                            }

                            boolean playerAffected = false;
                            int refundedForPlayer = 0;

                            List<CharacterAbility> abilitiesToRemove = new ArrayList<>();
                            for (CharacterAbility ability : playerData.getAbilities()) {
                                String templateId = ability.getTemplateId();
                                if (templateId != null && !templateId.isBlank()
                                        && !fileTemplateIds.contains(templateId)) {
                                    abilitiesToRemove.add(ability);
                                    refundedForPlayer += ability.getCost();
                                    playerAffected = true;
                                }
                            }

                            if (playerAffected) {
                                for (CharacterAbility ability : abilitiesToRemove) {
                                    playerData.removeAbility(ability.getId());
                                }

                                playerData.setAvailableSkillPoints(
                                        playerData.getAvailableSkillPoints() + refundedForPlayer);
                                playerData.recalculateStats();
                                dataManager.setData(playerUUID, playerData);
                                dataManager.saveData(playerUUID);

                                var online = server.getPlayerList().getPlayer(playerUUID);
                                if (online != null) {
                                    NetworkHandler.sendToClient(online, new SyncCharacterDataPacket(playerData));
                                }

                                totalRefunded[0] += refundedForPlayer;
                                playersAffected[0]++;

                                BellaMod.LOGGER.info(
                                        "Removed deleted abilities from player {} and refunded {} skill points",
                                        playerUUID, refundedForPlayer);
                            }
                        } catch (Exception e) {
                            BellaMod.LOGGER.warn("Error processing player file {}: {}", playerFile, e.getMessage());
                        }
                    });
        } catch (IOException e) {
            BellaMod.LOGGER.error("Error scanning character data directory", e);
        }

        if (!deletedTemplateIds.isEmpty()) {
            BellaMod.LOGGER.info("Detected {} deleted ability templates: {}", deletedTemplateIds.size(),
                    deletedTemplateIds);
        }

        if (playersAffected[0] > 0) {
            BellaMod.LOGGER.info("Handled deleted abilities: {} players affected, {} total skill points refunded",
                    playersAffected[0], totalRefunded[0]);
        }

        for (String deletedId : deletedTemplateIds) {
            manager.remove(deletedId);
            BellaMod.LOGGER.info("Removed deleted template from manager: {}", deletedId);
        }
    }

    /**
     * Get all template IDs from files in the server data folder.
     * Parses JSON files to extract the actual template ID.
     */
    public static Set<String> getTemplateIdsFromFiles(MinecraftServer server) {
        Path serverDir = server.getServerDirectory().toPath();
        Path abilitiesDir = serverDir.resolve(SERVER_DATA_PATH);
        Set<String> templateIds = new HashSet<>();

        if (!Files.exists(abilitiesDir)) {
            return templateIds;
        }

        try {
            Files.walk(abilitiesDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .forEach(jsonFile -> {
                        try {
                            String content = Files.readString(jsonFile);
                            JsonElement json = new Gson().fromJson(content, JsonElement.class);

                            if (json.isJsonObject()) {
                                JsonObject obj = json.getAsJsonObject();
                                if (obj.has("id")) {
                                    String templateId = obj.get("id").getAsString();
                                    templateIds.add(templateId);
                                } else {
                                    String filename = jsonFile.getFileName().toString();
                                    String templateId = filename.substring(0, filename.length() - 5);
                                    templateIds.add(templateId);
                                    BellaMod.LOGGER.warn("Template file {} missing 'id' field, using filename: {}",
                                            jsonFile, templateId);
                                }
                            }
                        } catch (Exception e) {
                            String filename = jsonFile.getFileName().toString();
                            String templateId = filename.substring(0, filename.length() - 5);
                            templateIds.add(templateId);
                            BellaMod.LOGGER.warn("Error parsing template file {}, using filename: {}", jsonFile,
                                    templateId);
                        }
                    });
        } catch (IOException e) {
            BellaMod.LOGGER.error("Error scanning template files", e);
        }

        return templateIds;
    }
}
