package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.extensions.CuriosSubTabContent;
import net.wisienek.bellamod.client.gui.extensions.ProfileTabContent;
import net.wisienek.bellamod.client.gui.extensions.StatsTabContent;
import net.wisienek.bellamod.data.PlayerCharacterData;

import javax.annotation.Nonnull;
import java.util.UUID;

public class PlayerViewScreen extends TabbedCharacterScreen {
    private final UUID targetPlayerUUID;
    private final String targetPlayerName;

    public PlayerViewScreen(UUID targetPlayerUUID, String targetPlayerName) {
        super(InventoryTopTab.PROFILE);
        this.targetPlayerUUID = targetPlayerUUID;
        this.targetPlayerName = targetPlayerName;
    }

    @Override
    protected boolean isViewingOtherPlayer() {
        return true;
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        String title = Component.translatable("bellamod.character.view.title", targetPlayerName).getString();
        g.drawString(font, title, leftPos + 10, topPos - 14, 0xFFAAAAAA, false);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    protected void initContent() {
        if (activeTab == InventoryTopTab.PROFILE) {
            if (activeCharacterSubTab == CharacterSubTab.PROFILE) {
                profile = new ProfileTabContent(this, leftPos, topPos, PANEL_W, PANEL_H);
                profile.init();
            } else {
                curiosSubTab = new CuriosSubTabContent(this, leftPos, topPos, PANEL_W, PANEL_H);
                curiosSubTab.init();
            }
        } else if (activeTab == InventoryTopTab.STATS) {
            stats = new StatsTabContent(this, leftPos, topPos, PANEL_W, PANEL_H, false);
            stats.init();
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
