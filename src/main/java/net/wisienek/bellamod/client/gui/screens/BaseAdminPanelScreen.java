package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nonnull;

public class BaseAdminPanelScreen extends Screen {

        private static final int POPUP_WIDTH = 400;
        private static final int POPUP_HEIGHT = 380;

        private final Screen parent;
        private int leftPos;
        private int topPos;

        public BaseAdminPanelScreen(Screen parent) {
                super(Component.translatable("bellamod.admin.base_panel.title"));
                this.parent = parent;
        }

        @Override
        protected void init() {
                super.init();
                Minecraft mc = Minecraft.getInstance();
                this.leftPos = (mc.getWindow().getGuiScaledWidth() - POPUP_WIDTH) / 2;
                this.topPos = (mc.getWindow().getGuiScaledHeight() - POPUP_HEIGHT) / 2;

                int buttonWidth = 180;
                int buttonHeight = 20;
                int buttonSpacing = 10;
                int startY = topPos + 50;
                int centerX = leftPos + (POPUP_WIDTH - buttonWidth) / 2;

                // List Abilities button
                Button listAbilitiesBtn = Button.builder(
                                Component.translatable("bellamod.admin.base_panel.list_abilities"),
                                b -> Minecraft.getInstance().setScreen(new AdminAbilityListScreen(this)))
                                .bounds(centerX, startY, buttonWidth, buttonHeight)
                                .tooltip(Tooltip.create(Component
                                                .translatable("bellamod.admin.base_panel.list_abilities.tooltip")))
                                .build();
                addRenderableWidget(listAbilitiesBtn);

                // Create Ability button
                Button createAbilityBtn = Button.builder(
                                Component.translatable("bellamod.admin.base_panel.create_ability"),
                                b -> {
                                        // Create ability without player context (for global ability creation)
                                        java.util.UUID dummyUUID = java.util.UUID.randomUUID();
                                        Minecraft.getInstance()
                                                        .setScreen(new CustomAbilityCreationScreen(this, dummyUUID));
                                })
                                .bounds(centerX, startY + buttonHeight + buttonSpacing, buttonWidth, buttonHeight)
                                .tooltip(Tooltip.create(Component
                                                .translatable("bellamod.admin.base_panel.create_ability.tooltip")))
                                .build();
                addRenderableWidget(createAbilityBtn);

                // Show Players button
                Button showPlayersBtn = Button.builder(
                                Component.translatable("bellamod.admin.base_panel.show_players"),
                                b -> Minecraft.getInstance().setScreen(new AdminPlayerListScreen(this)))
                                .bounds(centerX, startY + (buttonHeight + buttonSpacing) * 2, buttonWidth, buttonHeight)
                                .tooltip(Tooltip.create(Component
                                                .translatable("bellamod.admin.base_panel.show_players.tooltip")))
                                .build();
                addRenderableWidget(showPlayersBtn);

                // Pending Abilities button
                Button pendingAbilitiesBtn = Button.builder(
                                Component.translatable("bellamod.admin.base_panel.pending_abilities"),
                                b -> Minecraft.getInstance().setScreen(new PendingAbilitiesScreen(this)))
                                .bounds(centerX, startY + (buttonHeight + buttonSpacing) * 3, buttonWidth, buttonHeight)
                                .tooltip(Tooltip.create(Component
                                                .translatable("bellamod.admin.base_panel.pending_abilities.tooltip")))
                                .build();
                addRenderableWidget(pendingAbilitiesBtn);

                // List Races button
                Button listRacesBtn = Button.builder(
                                Component.translatable("bellamod.admin.base_panel.list_races"),
                                b -> Minecraft.getInstance().setScreen(new AdminRaceListScreen(this)))
                                .bounds(centerX, startY + (buttonHeight + buttonSpacing) * 4, buttonWidth, buttonHeight)
                                .tooltip(Tooltip.create(
                                                Component.translatable("bellamod.admin.base_panel.list_races.tooltip")))
                                .build();
                addRenderableWidget(listRacesBtn);

                // Create Race button
                Button createRaceBtn = Button.builder(
                                Component.translatable("bellamod.admin.base_panel.create_race"),
                                b -> Minecraft.getInstance().setScreen(new RaceCreationScreen(this, null)))
                                .bounds(centerX, startY + (buttonHeight + buttonSpacing) * 5, buttonWidth, buttonHeight)
                                .tooltip(Tooltip.create(
                                                Component.translatable(
                                                                "bellamod.admin.base_panel.create_race.tooltip")))
                                .build();
                addRenderableWidget(createRaceBtn);

                Button serverConfigBtn = Button.builder(
                                Component.translatable("bellamod.admin.base_panel.server_config"),
                                b -> Minecraft.getInstance().setScreen(new ServerConfigScreen(this)))
                                .bounds(centerX, startY + (buttonHeight + buttonSpacing) * 6, buttonWidth, buttonHeight)
                                .tooltip(Tooltip.create(
                                                Component.translatable(
                                                                "bellamod.admin.base_panel.server_config.tooltip")))
                                .build();
                addRenderableWidget(serverConfigBtn);

                // Close button
                Button closeButton = Button.builder(Component.translatable("bellamod.gui.close"), b -> onClose())
                                .bounds(leftPos + POPUP_WIDTH - 70, topPos + POPUP_HEIGHT - 25, 60, 18)
                                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.close")))
                                .build();
                addRenderableWidget(closeButton);
        }

        @Override
        public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                renderBackground(g);

                int borderThickness = 3;
                int goldColor = 0xFFFFD700;
                int darkGoldColor = 0xFFB8860B;

                g.fill(leftPos - borderThickness, topPos - borderThickness,
                                leftPos + POPUP_WIDTH + borderThickness, topPos, darkGoldColor);
                g.fill(leftPos - borderThickness, topPos + POPUP_HEIGHT,
                                leftPos + POPUP_WIDTH + borderThickness, topPos + POPUP_HEIGHT + borderThickness,
                                darkGoldColor);
                g.fill(leftPos - borderThickness, topPos,
                                leftPos, topPos + POPUP_HEIGHT, darkGoldColor);
                g.fill(leftPos + POPUP_WIDTH, topPos,
                                leftPos + POPUP_WIDTH + borderThickness, topPos + POPUP_HEIGHT, darkGoldColor);

                g.fill(leftPos - borderThickness + 1, topPos - borderThickness + 1,
                                leftPos + POPUP_WIDTH + borderThickness - 1, topPos + 1, goldColor);
                g.fill(leftPos - borderThickness + 1, topPos + POPUP_HEIGHT - 1,
                                leftPos + POPUP_WIDTH + borderThickness - 1,
                                topPos + POPUP_HEIGHT + borderThickness - 1, goldColor);
                g.fill(leftPos - borderThickness + 1, topPos + 1,
                                leftPos + 1, topPos + POPUP_HEIGHT - 1, goldColor);
                g.fill(leftPos + POPUP_WIDTH - 1, topPos + 1,
                                leftPos + POPUP_WIDTH + borderThickness - 1, topPos + POPUP_HEIGHT - 1, goldColor);

                int bgColor = 0xFF2B2B2B;
                int borderColor = 0xFF000000;
                g.fill(leftPos, topPos, leftPos + POPUP_WIDTH, topPos + POPUP_HEIGHT, borderColor);
                g.fill(leftPos + 1, topPos + 1, leftPos + POPUP_WIDTH - 1, topPos + POPUP_HEIGHT - 1, bgColor);

                g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

                super.render(g, mouseX, mouseY, partialTick);
        }

        @Override
        public void onClose() {
                Minecraft.getInstance().setScreen(parent);
        }

        @Override
        public boolean isPauseScreen() {
                return false;
        }
}
