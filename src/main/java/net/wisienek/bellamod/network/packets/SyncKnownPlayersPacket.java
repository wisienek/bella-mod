package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.ClientKnownPlayersCache;
import net.wisienek.bellamod.network.NetworkHandler;

import java.io.File;
import java.util.*;
import java.util.function.Supplier;

public class SyncKnownPlayersPacket {

    public record KnownPlayer(UUID uuid, String name, boolean online) {
    }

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

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            map.put(p.getUUID(), new KnownPlayer(p.getUUID(), p.getGameProfile().getName(), true));
        }

        File dataDir = new File(server.getServerDirectory(), "bellamod_characters");
        if (dataDir.isDirectory()) {
            File[] files = dataDir.listFiles((dir, name) -> name.endsWith(".dat"));
            if (files != null) {
                for (File f : files) {
                    String name = f.getName();
                    String uuidStr = name.substring(0, name.length() - 4);
                    try {
                        UUID uuid = UUID.fromString(uuidStr);
                        map.putIfAbsent(uuid, new KnownPlayer(uuid, "", false));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }

        return new ArrayList<>(map.values());
    }
}
