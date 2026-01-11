package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.function.Supplier;

public class UpdateServerConfigPacket {

    private final int initialSkillPoints;

    public UpdateServerConfigPacket(int initialSkillPoints) {
        this.initialSkillPoints = initialSkillPoints;
    }

    public static void encode(UpdateServerConfigPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.initialSkillPoints);
    }

    public static UpdateServerConfigPacket decode(FriendlyByteBuf buf) {
        return new UpdateServerConfigPacket(buf.readInt());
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

            if (packet.initialSkillPoints >= 0) {
                ServerConfig.INITIAL_SKILL_POINTS.set(packet.initialSkillPoints);
                ServerConfig.SPEC.save();
                player.sendSystemMessage(Component.translatable("bellamod.admin.config.saved"));
            } else {
                player.sendSystemMessage(Component.translatable("bellamod.admin.config.invalid_value"));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
