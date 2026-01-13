package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.extensions.AdminStatsTabContent;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.extensions.ProfileTabContent;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestAdminPanelPacket;

import javax.annotation.Nonnull;
import java.util.UUID;

public class AdminPanelScreen extends TabbedCharacterScreen {
    private final UUID targetPlayerUUID;
    private final String targetPlayerName;
    private boolean dataRequested = false;

    public AdminPanelScreen(UUID targetPlayerUUID, String targetPlayerName) {
        super(InventoryTopTab.STATS);
        this.targetPlayerUUID = targetPlayerUUID;
        this.targetPlayerName = targetPlayerName;
    }

    @Override
    protected void init() {
        super.init();
        PlayerCharacterData currentData = ClientCharacterDataCache.getData();
        if ((currentData == null || !targetPlayerUUID.equals(currentData.getPlayerUUID())) && !dataRequested) {
            dataRequested = true;
            net.minecraft.client.Minecraft.getInstance().execute(() -> {
                NetworkHandler.INSTANCE.sendToServer(new RequestAdminPanelPacket(targetPlayerUUID));
            });
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        String adminTitle = Component.translatable("bellamod.admin.panel.title", targetPlayerName).getString();
        g.drawString(font, adminTitle, leftPos + 10, topPos - 30, 0xFFFF5555, false);

        super.render(g, mouseX, mouseY, partialTick);

        renderAdminBorder(g);
    }

    private void renderAdminBorder(GuiGraphics g) {
        int borderThickness = 3;
        int goldColor = 0xFFFFD700;
        int darkGoldColor = 0xFFB8860B;

        g.fill(leftPos - borderThickness, topPos - borderThickness,
                leftPos + panelWidth + borderThickness, topPos, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos + panelHeight,
                leftPos + panelWidth + borderThickness, topPos + panelHeight + borderThickness, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos,
                leftPos, topPos + panelHeight, darkGoldColor);
        g.fill(leftPos + panelWidth, topPos,
                leftPos + panelWidth + borderThickness, topPos + panelHeight, darkGoldColor);

        g.fill(leftPos - borderThickness + 1, topPos - borderThickness + 1,
                leftPos + panelWidth + borderThickness - 1, topPos + 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + panelHeight - 1,
                leftPos + panelWidth + borderThickness - 1, topPos + panelHeight + borderThickness - 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + 1,
                leftPos + 1, topPos + panelHeight - 1, goldColor);
        g.fill(leftPos + panelWidth - 1, topPos + 1,
                leftPos + panelWidth + borderThickness - 1, topPos + panelHeight - 1, goldColor);
    }

    @Override
    protected void initContent() {
        if (activeTab == InventoryTopTab.PROFILE) {
            profile = new ProfileTabContent(this, leftPos, topPos, panelWidth, panelHeight);
            profile.init();
        } else if (activeTab == InventoryTopTab.STATS) {
            adminStats = new AdminStatsTabContent(this, leftPos, topPos, panelWidth, panelHeight, targetPlayerUUID);
            adminStats.init();
        }
    }

    @Override
    public PlayerCharacterData getData() {
        return ClientCharacterDataCache.getData();
    }

    public UUID getTargetPlayerUUID() {
        return targetPlayerUUID;
    }
}
