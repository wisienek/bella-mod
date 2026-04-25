package net.wisienek.bellamod.network.packets;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.client.ClientServerConfigCache;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.client.gui.screens.ServerConfigScreen;

import java.util.function.Supplier;

public class SyncServerConfigPacket {

    private final int initialSkillPoints;
    private final int maxPendingAbilities;

    public SyncServerConfigPacket(int initialSkillPoints, int maxPendingAbilities) {
        this.initialSkillPoints = initialSkillPoints;
        this.maxPendingAbilities = maxPendingAbilities;
    }

    public static void encode(SyncServerConfigPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.initialSkillPoints);
        buf.writeInt(packet.maxPendingAbilities);
    }

    public static SyncServerConfigPacket decode(FriendlyByteBuf buf) {
        int initialSkillPoints = buf.readInt();
        int maxPendingAbilities = buf.readInt();
        return new SyncServerConfigPacket(initialSkillPoints, maxPendingAbilities);
    }

    public static void handle(SyncServerConfigPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientServerConfigCache.setInitialSkillPoints(packet.initialSkillPoints);
            ClientServerConfigCache.setMaxPendingAbilities(packet.maxPendingAbilities);

            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof ServerConfigScreen screen) {
                screen.updateConfigValues(packet.initialSkillPoints, packet.maxPendingAbilities);
            }

            if (mc.screen instanceof CharacterCreatorScreen creatorScreen) {
                creatorScreen.updateInitialSkillPoints(packet.initialSkillPoints);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
