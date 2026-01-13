package net.wisienek.bellamod.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.server.MinecraftServer;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.RaceTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Set;

/**
 * Manages race template files in the server data folder.
 * Handles copying default templates and detecting deleted files.
 */
public class RaceTemplateFileManager {

    private static final String RESOURCE_PATH = "data/bellamod/bellamod/race_templates/";
    private static final String SERVER_DATA_PATH = "data/bellamod/race_templates/";

    public static Path getServerRacesDir(MinecraftServer server) {
        return server.getServerDirectory().toPath().resolve(SERVER_DATA_PATH);
    }

    public static Path saveTemplate(MinecraftServer server, RaceTemplate template) {
        Path racesDir = getServerRacesDir(server);
        try {
            Files.createDirectories(racesDir);
            var result = RaceTemplate.CODEC.encodeStart(JsonOps.INSTANCE, template);
            if (result.result().isEmpty()) {
                BellaMod.LOGGER.warn("Failed to encode race template {}: {}", template.getId(), result.error());
                return null;
            }
            JsonElement json = result.result().get();
            String pretty = new GsonBuilder().setPrettyPrinting().create().toJson(json);
            Path targetFile = racesDir.resolve(template.getId() + ".json");
            Files.writeString(targetFile, pretty, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return targetFile;
        } catch (Exception e) {
            BellaMod.LOGGER.error("Error saving race template {}", template.getId(), e);
            return null;
        }
    }

    /**
     * Copy default race templates from mod resources to server data folder.
     * Always copies base race templates to ensure they exist (overwrites if they
     * exist).
     */
    public static void copyDefaultTemplates(MinecraftServer server) {
        Path serverDir = server.getServerDirectory().toPath();
        Path racesDir = serverDir.resolve(SERVER_DATA_PATH);

        try {
            Files.createDirectories(racesDir);

            // Default race templates based on RULE.md - these are base races that should
            // always exist
            String[] defaultTemplates = {
                    "human.json", "wood_elf.json", "high_elf.json", "dwarf.json", "drow.json"
            };

            int copied = 0;
            for (String filename : defaultTemplates) {
                Path targetFile = racesDir.resolve(filename);

                // Always copy base race templates (overwrite if they exist)
                String resourcePath = "/" + RESOURCE_PATH + filename;
                try (InputStream is = RaceTemplateFileManager.class.getResourceAsStream(resourcePath)) {
                    if (is == null) {
                        BellaMod.LOGGER.warn("Resource not found in mod jar: {}", resourcePath);
                        continue;
                    }
                    Files.copy(is, targetFile, StandardCopyOption.REPLACE_EXISTING);
                    copied++;
                    BellaMod.LOGGER.info("Copied default race template: {}", filename);
                } catch (Exception e) {
                    BellaMod.LOGGER.warn("Failed to copy template {}: {}", filename, e.getMessage());
                }
            }

            if (copied > 0) {
                BellaMod.LOGGER.info("Copied {} default race templates to server data folder", copied);
            }
        } catch (IOException e) {
            BellaMod.LOGGER.error("Error copying default race templates", e);
        }
    }

    /**
     * Get all template IDs from files in the server data folder.
     * Parses JSON files to extract the actual template ID.
     */
    public static Set<String> getTemplateIdsFromFiles(MinecraftServer server) {
        Path serverDir = server.getServerDirectory().toPath();
        Path racesDir = serverDir.resolve(SERVER_DATA_PATH);
        Set<String> templateIds = new HashSet<>();

        if (!Files.exists(racesDir)) {
            return templateIds;
        }

        try {
            Files.walk(racesDir)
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
                                    BellaMod.LOGGER.warn("Race template file {} missing 'id' field, using filename: {}",
                                            jsonFile, templateId);
                                }
                            }
                        } catch (Exception e) {
                            String filename = jsonFile.getFileName().toString();
                            String templateId = filename.substring(0, filename.length() - 5);
                            templateIds.add(templateId);
                            BellaMod.LOGGER.warn("Error parsing race template file {}, using filename: {}", jsonFile,
                                    templateId);
                        }
                    });
        } catch (IOException e) {
            BellaMod.LOGGER.error("Error scanning race template files", e);
        }

        return templateIds;
    }

    public static boolean deleteTemplate(MinecraftServer server, String templateId) {
        Path racesDir = getServerRacesDir(server);
        Path targetFile = racesDir.resolve(templateId + ".json");
        try {
            if (Files.exists(targetFile)) {
                Files.delete(targetFile);
                BellaMod.LOGGER.info("Deleted race template file: {}", targetFile);
                return true;
            } else {
                BellaMod.LOGGER.warn("Race template file not found: {}", targetFile);
                return false;
            }
        } catch (IOException e) {
            BellaMod.LOGGER.error("Error deleting race template file {}", targetFile, e);
            return false;
        }
    }
}
