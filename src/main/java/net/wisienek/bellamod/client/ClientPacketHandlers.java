package net.wisienek.bellamod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.wisienek.bellamod.client.gui.extensions.CuriosLayout;
import net.wisienek.bellamod.client.gui.screens.AdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.BaseAdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.PlayerViewScreen;

import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class ClientPacketHandlers {
    public static void handleSyncCharacterData(CompoundTag data) {
        handleSyncCharacterData(data, null, null);
    }

    public static void handleSyncCharacterData(CompoundTag data, CompoundTag curiosData) {
        handleSyncCharacterData(data, curiosData, null);
    }

    public static void handleSyncCharacterData(CompoundTag data, CompoundTag curiosData, CompoundTag curiosLayout) {
        if (data != null) {
            UUID targetUUID = data.contains("PlayerUUID") ? data.getUUID("PlayerUUID") : null;
            ClientCharacterDataCache.setData(data);
            if (curiosData != null) {
                ClientCharacterDataCache.setCuriosData(curiosData);
            }
            if (curiosLayout != null) {
                CuriosLayout.setServerLayout(curiosLayout);
            }

            Minecraft mc = Minecraft.getInstance();
            if (targetUUID != null && mc.player != null) {
                if (mc.screen instanceof AdminPanelScreen adminScreen) {
                    if (targetUUID.equals(adminScreen.getTargetPlayerUUID())) {
                        return;
                    }
                }

                String targetName = "Unknown";
                if (mc.level != null) {
                    net.minecraft.world.entity.player.Player targetPlayer = mc.level.getPlayerByUUID(targetUUID);
                    if (targetPlayer != null) {
                        targetName = targetPlayer.getName().getString();
                    }
                }
                if ("Unknown".equals(targetName) && data.contains("CharacterName")) {
                    String name = data.getString("CharacterName");
                    if (name != null && !name.isEmpty()) {
                        targetName = name;
                    }
                }
                mc.setScreen(new AdminPanelScreen(targetUUID, targetName));
            }
        }
    }

    public static void handleSyncCharacterDataViewOnly(CompoundTag data) {
        handleSyncCharacterDataViewOnly(data, null, null);
    }

    public static void handleSyncCharacterDataViewOnly(CompoundTag data, CompoundTag curiosData) {
        handleSyncCharacterDataViewOnly(data, curiosData, null);
    }

    public static void handleSyncCharacterDataViewOnly(CompoundTag data, CompoundTag curiosData,
            CompoundTag curiosLayout) {
        if (data != null) {
            UUID targetUUID = data.contains("PlayerUUID") ? data.getUUID("PlayerUUID") : null;
            ClientCharacterDataCache.setData(data);
            if (curiosData != null) {
                ClientCharacterDataCache.setCuriosData(curiosData);
            }
            if (curiosLayout != null) {
                CuriosLayout.setServerLayout(curiosLayout);
            }

            Minecraft mc = Minecraft.getInstance();
            if (targetUUID != null && mc.player != null && !targetUUID.equals(mc.player.getUUID())) {
                if (mc.screen instanceof PlayerViewScreen viewScreen) {
                    if (targetUUID.equals(viewScreen.getTargetPlayerUUID())) {
                        return;
                    }
                }

                String targetName = "Unknown";
                if (mc.level != null) {
                    net.minecraft.world.entity.player.Player targetPlayer = mc.level.getPlayerByUUID(targetUUID);
                    if (targetPlayer != null) {
                        targetName = targetPlayer.getName().getString();
                    }
                }
                if ("Unknown".equals(targetName) && data.contains("CharacterName")) {
                    String name = data.getString("CharacterName");
                    if (name != null && !name.isEmpty()) {
                        targetName = name;
                    }
                }
                mc.setScreen(new PlayerViewScreen(targetUUID, targetName));
            }
        }
    }

    public static void handleOpenBaseAdminPanel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setScreen(new BaseAdminPanelScreen(null));
        }
    }
}
