package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;

import javax.annotation.Nonnull;

public class BaseAdminPanelScreen extends Screen {

        private static final int BASE_POPUP_WIDTH = 400;
        private static final int BASE_POPUP_HEIGHT = 380;

        private final Screen parent;
        private int leftPos;
        private int topPos;
        private int popupWidth;
        private int popupHeight;

        public BaseAdminPanelScreen(Screen parent) {
                super(Component.translatable("bellamod.admin.base_panel.title"));
                this.parent = parent;
        }

        @Override
        protected void init() {
                super.init();
                this.popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
                this.popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
                this.leftPos = GuiScaleHelper.centerX(popupWidth);
                this.topPos = GuiScaleHelper.centerY(popupHeight);

                int buttonWidth = 180;
                int buttonHeight = 20;
                int buttonSpacing = 10;
                int startY = topPos + 50;
                int centerX = leftPos + (popupWidth - buttonWidth) / 2;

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
                                .bounds(leftPos + popupWidth - 70, topPos + popupHeight - 25, 60, 18)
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
                                leftPos + popupWidth + borderThickness, topPos, darkGoldColor);
                g.fill(leftPos - borderThickness, topPos + popupHeight,
                                leftPos + popupWidth + borderThickness, topPos + popupHeight + borderThickness,
                                darkGoldColor);
                g.fill(leftPos - borderThickness, topPos,
                                leftPos, topPos + popupHeight, darkGoldColor);
                g.fill(leftPos + popupWidth, topPos,
                                leftPos + popupWidth + borderThickness, topPos + popupHeight, darkGoldColor);

                g.fill(leftPos - borderThickness + 1, topPos - borderThickness + 1,
                                leftPos + popupWidth + borderThickness - 1, topPos + 1, goldColor);
                g.fill(leftPos - borderThickness + 1, topPos + popupHeight - 1,
                                leftPos + popupWidth + borderThickness - 1,
                                topPos + popupHeight + borderThickness - 1, goldColor);
                g.fill(leftPos - borderThickness + 1, topPos + 1,
                                leftPos + 1, topPos + popupHeight - 1, goldColor);
                g.fill(leftPos + popupWidth - 1, topPos + 1,
                                leftPos + popupWidth + borderThickness - 1, topPos + popupHeight - 1, goldColor);

                int bgColor = 0xFF2B2B2B;
                int borderColor = 0xFF000000;
                g.fill(leftPos, topPos, leftPos + popupWidth, topPos + popupHeight, borderColor);
                g.fill(leftPos + 1, topPos + 1, leftPos + popupWidth - 1, topPos + popupHeight - 1, bgColor);

                g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

                int contentAreaTop = topPos + 50;
                int contentAreaBottom = topPos + popupHeight - 30;
                g.enableScissor(leftPos + 8, contentAreaTop, leftPos + popupWidth - 8, contentAreaBottom);

                super.render(g, mouseX, mouseY, partialTick);

                g.disableScissor();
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
