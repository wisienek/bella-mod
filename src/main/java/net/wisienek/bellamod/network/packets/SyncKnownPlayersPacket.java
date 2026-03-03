package net.wisienek.bellamod.network.packets;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.ClientKnownPlayersCache;
import net.wisienek.bellamod.network.NetworkHandler;

import java.io.File;
import java.util.*;
import java.util.function.Supplier;

public class SyncKnownPlayersPacket {

    private final List<KnownPlayer> players;

    public SyncKnownPlayersPacket(List<KnownPlayer> players) {
        this.players = players;
    }

    public static void encode(SyncKnownPlayersPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.players.size());
        for (KnownPlayer p : packet.players) {
            buf.writeUUID(p.uuid());
            buf.writeUtf(p.name() == null ? "" : p.name());
            buf.writeBoolean(p.online());
        }
    }

    public static SyncKnownPlayersPacket decode(FriendlyByteBuf buf) {
        int size = buf.readInt();
        List<KnownPlayer> list = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            UUID id = buf.readUUID();
            String name = buf.readUtf();
            boolean online = buf.readBoolean();
            list.add(new KnownPlayer(id, name, online));
        }
        return new SyncKnownPlayersPacket(list);
    }

    public static void handle(SyncKnownPlayersPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientKnownPlayersCache.set(
                packet.players.stream()
                        .map(p -> new ClientKnownPlayersCache.KnownPlayer(p.uuid(), p.name(), p.online()))
                        .toList()));
        ctx.get().setPacketHandled(true);
    }

    public static void sendTo(ServerPlayer target, MinecraftServer server) {
        NetworkHandler.sendToClient(target, new SyncKnownPlayersPacket(gatherPlayers(server)));
    }

    private static List<KnownPlayer> gatherPlayers(MinecraftServer server) {
        Map<UUID, KnownPlayer> map = new HashMap<>();
        Set<String> onlineNames = new HashSet<>();

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            String name = p.getGameProfile().getName();
            map.put(p.getUUID(), new KnownPlayer(p.getUUID(), name, true));
            onlineNames.add(name.toLowerCase());
        }

        File dataDir = new File(server.getWorldPath(LevelResource.ROOT).toFile(), "bellamod_characters");
        if (dataDir.isDirectory()) {
            File[] files = dataDir.listFiles((dir, name) -> name.endsWith(".json") || name.endsWith(".dat"));
            if (files != null) {
                GameProfileCache profileCache = server.getProfileCache();
                for (File f : files) {
                    String fileName = f.getName();
                    int dotIndex = fileName.lastIndexOf('.');
                    String uuidStr = fileName.substring(0, dotIndex);
                    try {
                        UUID uuid = UUID.fromString(uuidStr);
                        if (!map.containsKey(uuid)) {
                            String resolvedName = "";
                            if (profileCache != null) {
                                Optional<GameProfile> profile = profileCache.get(uuid);
                                if (profile.isPresent()) {
                                    resolvedName = profile.get().getName();
                                }
                            }
                            if (!resolvedName.isEmpty() && onlineNames.contains(resolvedName.toLowerCase())) {
                                continue;
                            }
                            map.put(uuid, new KnownPlayer(uuid, resolvedName, false));
                        }
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }

        return new ArrayList<>(map.values());
    }
}
