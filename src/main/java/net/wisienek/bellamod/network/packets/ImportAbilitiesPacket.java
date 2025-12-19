package net.wisienek.bellamod.network.packets;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.minecraft.server.MinecraftServer;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.util.AbilityTemplateFileManager;
import net.wisienek.bellamod.util.PermissionHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Supplier;

public class ImportAbilitiesPacket {

    public ImportAbilitiesPacket() {
    }

    public static void encode(ImportAbilitiesPacket packet, FriendlyByteBuf buf) {
    }

    public static ImportAbilitiesPacket decode(FriendlyByteBuf buf) {
        return new ImportAbilitiesPacket();
    }

    public static void handle(ImportAbilitiesPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer admin = ctx.get().getSender();
            if (admin == null)
                return;

            if (!PermissionHandler.canEditAllProfiles(admin)) {
                admin.sendSystemMessage(
                        Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            MinecraftServer server = admin.getServer();
            if (server == null) {
                return;
            }

            try {
                Path serverDir = server.getServerDirectory().toPath();
                Path abilitiesDir = serverDir.resolve("data").resolve("bellamod").resolve("ability_templates");

                if (!Files.exists(abilitiesDir)) {
                    Files.createDirectories(abilitiesDir);
                    admin.sendSystemMessage(Component.translatable(
                            "bellamod.admin.ability.import.directory_created", abilitiesDir.toString()));
                    return;
                }

                int imported = 0;
                int errors = 0;
                Gson gson = new Gson();

                // Scan for JSON files
                try (var stream = Files.walk(abilitiesDir)) {
                    var jsonFiles = stream
                            .filter(Files::isRegularFile)
                            .filter(p -> p.toString().endsWith(".json"))
                            .toList();

                    for (Path jsonFile : jsonFiles) {
                        try {
                            String content = Files.readString(jsonFile);
                            JsonElement json = gson.fromJson(content, JsonElement.class);

                            if (json.isJsonObject()) {
                                var result = AbilityTemplate.CODEC.parse(JsonOps.INSTANCE, json);
                                if (result.result().isPresent()) {
                                    AbilityTemplate template = result.result().get();
                                    template.setCustom(false);

                                    AbilityTemplate existing = AbilityTemplateManager.getInstance()
                                            .get(template.getId());
                                    if (existing != null && existing.isCustom()) {
                                        BellaMod.LOGGER.warn(
                                                "Skipping import of {} - custom template with same ID exists",
                                                template.getId());
                                        continue;
                                    }

                                    AbilityTemplateManager.getInstance().add(template);
                                    imported++;
                                    BellaMod.LOGGER.info("Imported ability template: {} from {}", template.getId(),
                                            jsonFile);
                                } else {
                                    errors++;
                                    BellaMod.LOGGER.warn("Failed to parse ability template from {}: {}", jsonFile,
                                            result.error());
                                }
                            }
                        } catch (Exception e) {
                            errors++;
                            BellaMod.LOGGER.error("Error importing ability from {}", jsonFile, e);
                        }
                    }
                }

                admin.sendSystemMessage(Component.translatable(
                        "bellamod.admin.ability.import.result", imported, errors));

                AbilityTemplateFileManager.handleDeletedAbilities(server);

                Collection<AbilityTemplate> allTemplates = AbilityTemplateManager.getInstance().getAll();
                net.wisienek.bellamod.network.NetworkHandler.broadcastToAll(server,
                        new net.wisienek.bellamod.network.packets.SyncAbilityTemplatesPacket(
                                new ArrayList<>(allTemplates)));

            } catch (IOException e) {
                BellaMod.LOGGER.error("Error importing abilities", e);
                admin.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "bellamod.admin.ability.import.error", e.getMessage()));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
