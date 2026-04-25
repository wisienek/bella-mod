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
        CharacterDataManager dataManager = CharacterDataManager.getInstance();
        Map<UUID, PlayerCharacterData> allData = new HashMap<>(dataManager.getAllLoadedData());

        for (UUID uuid : dataManager.listCharacterFileUUIDs()) {
            if (!allData.containsKey(uuid)) {
                allData.put(uuid, dataManager.getOrCreateData(uuid));
            }
        }

        Map<UUID, String> playerNames = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            playerNames.put(player.getUUID(), player.getGameProfile().getName());
        }

        List<PendingAbility> result = new ArrayList<>();
        for (Map.Entry<UUID, PlayerCharacterData> entry : allData.entrySet()) {
            List<CharacterAbility> abilities = entry.getValue().getAbilities();
            if (abilities == null)
                continue;
            String playerName = playerNames.getOrDefault(entry.getKey(), "");
            for (CharacterAbility ability : abilities) {
                if (ability.getStatus() == AbilityStatus.PENDING) {
                    result.add(new PendingAbility(entry.getKey(), playerName,
                            ability.getId(), ability.getTemplateId(), ability.getLevel()));
                }
            }
        }
        return result;
    }
}
