package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.UUID;
import java.util.function.Supplier;

public class ResetCharacterDataPacket {

    public ResetCharacterDataPacket() {
    }

    public static void encode(ResetCharacterDataPacket packet, FriendlyByteBuf buf) {
    }

    public static ResetCharacterDataPacket decode(FriendlyByteBuf buf) {
        return new ResetCharacterDataPacket();
    }

    public static void handle(ResetCharacterDataPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;
            if (!PermissionHandler.canEditAllProfiles(player)) {
                player.sendSystemMessage(Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            UUID playerUUID = player.getUUID();

            PlayerCharacterData newData = new PlayerCharacterData(playerUUID);
            int initialSkillPoints = ServerConfig.getInitialSkillPoints();
            newData.setAvailableSkillPoints(initialSkillPoints);

            CharacterDataManager.getInstance().setData(playerUUID, newData);
            CharacterDataManager.getInstance().saveData(playerUUID);

            NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(newData));

            player.sendSystemMessage(Component.translatable("bellamod.character.creation.reset_success"));
        });
        ctx.get().setPacketHandled(true);
    }
}
