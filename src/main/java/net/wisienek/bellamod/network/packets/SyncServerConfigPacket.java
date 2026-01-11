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

    public SyncServerConfigPacket(int initialSkillPoints) {
        this.initialSkillPoints = initialSkillPoints;
    }

    public static void encode(SyncServerConfigPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.initialSkillPoints);
    }

    public static SyncServerConfigPacket decode(FriendlyByteBuf buf) {
        return new SyncServerConfigPacket(buf.readInt());
    }

    public static void handle(SyncServerConfigPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientServerConfigCache.setInitialSkillPoints(packet.initialSkillPoints);

            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof ServerConfigScreen screen) {
                screen.updateConfigValues(packet.initialSkillPoints);
            }

            if (mc.screen instanceof CharacterCreatorScreen creatorScreen) {
                creatorScreen.updateInitialSkillPoints(packet.initialSkillPoints);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
