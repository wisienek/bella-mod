package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.CuriosSnapshotUtil;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.UUID;
import java.util.function.Supplier;

public class RequestAdminPanelPacket {
    private final UUID targetPlayerUUID;

    public RequestAdminPanelPacket(UUID targetPlayerUUID) {
        this.targetPlayerUUID = targetPlayerUUID;
    }

    public static void encode(RequestAdminPanelPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.targetPlayerUUID);
    }

    public static RequestAdminPanelPacket decode(FriendlyByteBuf buf) {
        return new RequestAdminPanelPacket(buf.readUUID());
    }

    public static void handle(RequestAdminPanelPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer admin = ctx.get().getSender();
            if (admin == null)
                return;

            if (!PermissionHandler.canEditAllProfiles(admin)) {
                admin.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable("bellamod.admin.no_permission"));
                return;
            }

            PlayerCharacterData data = CharacterDataManager.getInstance().getData(packet.targetPlayerUUID);
            if (data == null) {
                data = CharacterDataManager.getInstance().getOrCreateData(packet.targetPlayerUUID);
            }

            ServerPlayer target = admin.server.getPlayerList().getPlayer(packet.targetPlayerUUID);
            NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(data, true,
                    CuriosSnapshotUtil.createSnapshot(target)));
        });
        ctx.get().setPacketHandled(true);
    }
}
