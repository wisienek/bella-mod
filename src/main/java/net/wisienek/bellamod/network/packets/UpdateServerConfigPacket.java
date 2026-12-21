package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.function.Supplier;

public class UpdateServerConfigPacket {

    private final int initialSkillPoints;
    private final int maxPendingAbilities;

    public UpdateServerConfigPacket(int initialSkillPoints, int maxPendingAbilities) {
        this.initialSkillPoints = initialSkillPoints;
        this.maxPendingAbilities = maxPendingAbilities;
    }

    public static void encode(UpdateServerConfigPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.initialSkillPoints);
        buf.writeInt(packet.maxPendingAbilities);
    }

    public static UpdateServerConfigPacket decode(FriendlyByteBuf buf) {
        int initialSkillPoints = buf.readInt();
        int maxPendingAbilities = buf.readInt();
        return new UpdateServerConfigPacket(initialSkillPoints, maxPendingAbilities);
    }

    public static void handle(UpdateServerConfigPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;
            if (!PermissionHandler.canEditAllProfiles(player)) {
                player.sendSystemMessage(Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            boolean valid = true;
            if (packet.initialSkillPoints >= 0) {
                ServerConfig.INITIAL_SKILL_POINTS.set(packet.initialSkillPoints);
            } else {
                valid = false;
            }

            if (packet.maxPendingAbilities >= -1) {
                ServerConfig.MAX_PENDING_ABILITIES.set(packet.maxPendingAbilities);
            } else {
                valid = false;
            }

            if (valid) {
                ServerConfig.SPEC.save();
                player.sendSystemMessage(Component.translatable("bellamod.admin.config.saved"));
                SyncServerConfigPacket sync = new SyncServerConfigPacket(
                        ServerConfig.getInitialSkillPoints(), ServerConfig.getMaxPendingAbilities());
                MinecraftServer server = player.getServer();
                if (server != null) {
                    for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                        NetworkHandler.sendToClient(online, sync);
                    }
                }
            } else {
                player.sendSystemMessage(Component.translatable("bellamod.admin.config.invalid_value"));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
