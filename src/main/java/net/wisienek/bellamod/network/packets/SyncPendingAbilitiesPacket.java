package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.ClientPendingAbilitiesCache;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;

import java.io.File;
import java.util.*;
import java.util.function.Supplier;

public class SyncPendingAbilitiesPacket {

    public record PendingAbility(UUID playerUUID, String playerName, UUID abilityId, String templateId, int level) {
    }

    private final List<PendingAbility> pendingAbilities;

    public SyncPendingAbilitiesPacket(List<PendingAbility> pendingAbilities) {
        this.pendingAbilities = pendingAbilities;
    }

    public static void encode(SyncPendingAbilitiesPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.pendingAbilities.size());
        for (PendingAbility p : packet.pendingAbilities) {
            buf.writeUUID(p.playerUUID());
            buf.writeUtf(p.playerName() == null ? "" : p.playerName());
            buf.writeUUID(p.abilityId());
            buf.writeUtf(p.templateId() == null ? "" : p.templateId());
            buf.writeInt(p.level());
        }
    }

    public static SyncPendingAbilitiesPacket decode(FriendlyByteBuf buf) {
        int size = buf.readInt();
        List<PendingAbility> list = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            UUID playerUUID = buf.readUUID();
            String playerName = buf.readUtf();
            UUID abilityId = buf.readUUID();
            String templateId = buf.readUtf();
            int level = buf.readInt();
            list.add(new PendingAbility(playerUUID, playerName, abilityId, templateId, level));
        }
        return new SyncPendingAbilitiesPacket(list);
    }

    public static void handle(SyncPendingAbilitiesPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientPendingAbilitiesCache.set(
                packet.pendingAbilities.stream()
                        .map(p -> new ClientPendingAbilitiesCache.PendingAbility(
                                p.playerUUID(), p.playerName(), p.abilityId(), p.templateId(), p.level()))
                        .toList()));
        ctx.get().setPacketHandled(true);
    }

    public static void sendTo(ServerPlayer target) {
        MinecraftServer server = target.getServer();
        if (server == null) {
            return;
        }

        List<PendingAbility> pending = gatherPendingAbilities(server);
        NetworkHandler.sendToClient(target, new SyncPendingAbilitiesPacket(pending));
    }

    private static List<PendingAbility> gatherPendingAbilities(MinecraftServer server) {
        List<PendingAbility> result = new ArrayList<>();
        CharacterDataManager dataManager = CharacterDataManager.getInstance();

        // Get all loaded player data
        Map<UUID, PlayerCharacterData> loadedData = dataManager.getAllLoadedData();

        // Also check disk for offline players
        File dataDir = new File(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toFile(),
                "bellamod_characters");
        if (dataDir.isDirectory()) {
            File[] files = dataDir.listFiles((dir, name) -> name.endsWith(".json") || name.endsWith(".dat"));
            if (files != null) {
                for (File f : files) {
                    String name = f.getName();
                    int dotIndex = name.lastIndexOf('.');
                    String uuidStr = name.substring(0, dotIndex);
                    try {
                        UUID uuid = UUID.fromString(uuidStr);
                        if (!loadedData.containsKey(uuid)) {
                            // Load from disk
                            PlayerCharacterData data = dataManager.getOrCreateData(uuid);
                            loadedData.put(uuid, data);
                        }
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }

        // Get player names
        Map<UUID, String> playerNames = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            playerNames.put(player.getUUID(), player.getGameProfile().getName());
        }

        // Collect pending abilities
        for (Map.Entry<UUID, PlayerCharacterData> entry : loadedData.entrySet()) {
            UUID playerUUID = entry.getKey();
            PlayerCharacterData data = entry.getValue();
            String playerName = playerNames.getOrDefault(playerUUID, "");

            List<CharacterAbility> abilities = data.getAbilities();
            if (abilities != null) {
                for (CharacterAbility ability : abilities) {
                    if (ability.getStatus() == AbilityStatus.PENDING) {
                        result.add(new PendingAbility(playerUUID, playerName, ability.getId(),
                                ability.getTemplateId(), ability.getLevel()));
                    }
                }
            }
        }

        return result;
    }
}
