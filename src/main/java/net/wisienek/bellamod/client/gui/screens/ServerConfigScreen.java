package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestServerConfigPacket;
import net.wisienek.bellamod.network.packets.UpdateServerConfigPacket;

import javax.annotation.Nonnull;

public class ServerConfigScreen extends Screen {

    private static final int POPUP_WIDTH = 400;
    private static final int POPUP_HEIGHT = 240;
    private final Screen parent;
    private int leftPos;
    private int topPos;

    private EditBox initialSkillPointsField;
    private EditBox maxPendingAbilitiesField;
    private int currentInitialSkillPoints = 35;
    private int currentMaxPendingAbilities = 10;
    private boolean dataRequested = false;

    public ServerConfigScreen(Screen parent) {
        super(Component.translatable("bellamod.admin.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        Minecraft mc = Minecraft.getInstance();
        this.leftPos = (mc.getWindow().getGuiScaledWidth() - POPUP_WIDTH) / 2;
        this.topPos = (mc.getWindow().getGuiScaledHeight() - POPUP_HEIGHT) / 2;

        if (!dataRequested) {
            dataRequested = true;
            NetworkHandler.INSTANCE.sendToServer(new RequestServerConfigPacket());
        }

        int fieldWidth = 100;
        int fieldHeight = 18;
        int fieldX = leftPos + POPUP_WIDTH - fieldWidth - 20;

        initialSkillPointsField = new EditBox(font, fieldX, topPos + 50, fieldWidth, fieldHeight,
                Component.translatable("bellamod.admin.config.initial_skill_points"));
        initialSkillPointsField.setValue(String.valueOf(currentInitialSkillPoints));
        initialSkillPointsField.setFilter(s -> {
            if (s.isEmpty()) return true;
            try {
                return Integer.parseInt(s) >= 0;
            } catch (NumberFormatException e) {
                return false;
            }
        });
        initialSkillPointsField.setTooltip(Tooltip.create(
                Component.translatable("bellamod.admin.config.initial_skill_points.tooltip")));
        addRenderableWidget(initialSkillPointsField);

        maxPendingAbilitiesField = new EditBox(font, fieldX, topPos + 88, fieldWidth, fieldHeight,
                Component.translatable("bellamod.admin.config.max_pending_abilities"));
        maxPendingAbilitiesField.setValue(String.valueOf(currentMaxPendingAbilities));
        maxPendingAbilitiesField.setFilter(s -> {
            if (s.isEmpty()) return true;
            if (s.equals("-")) return true;
            try {
                return Integer.parseInt(s) >= -1;
            } catch (NumberFormatException e) {
                return false;
            }
        });
        maxPendingAbilitiesField.setTooltip(Tooltip.create(
                Component.translatable("bellamod.admin.config.max_pending_abilities.tooltip")));
        addRenderableWidget(maxPendingAbilitiesField);

        Button saveButton = Button.builder(Component.translatable("bellamod.gui.save"), b -> saveConfig())
                .bounds(leftPos + POPUP_WIDTH - 150, topPos + POPUP_HEIGHT - 40, 60, 20)
                .tooltip(Tooltip.create(Component.translatable("bellamod.admin.config.save.tooltip")))
                .build();
        addRenderableWidget(saveButton);

        Button cancelButton = Button.builder(Component.translatable("bellamod.gui.cancel"), b -> onClose())
                .bounds(leftPos + POPUP_WIDTH - 80, topPos + POPUP_HEIGHT - 40, 60, 20)
                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.cancel")))
                .build();
        addRenderableWidget(cancelButton);
    }

    private void saveConfig() {
        try {
            int initialSkillPoints = Integer.parseInt(initialSkillPointsField.getValue());
            if (initialSkillPoints < 0) {
                initialSkillPointsField.setValue(String.valueOf(currentInitialSkillPoints));
                return;
            }
            int maxPending;
            String maxPendingStr = maxPendingAbilitiesField.getValue();
            if (maxPendingStr.isEmpty() || maxPendingStr.equals("-")) {
                maxPendingAbilitiesField.setValue(String.valueOf(currentMaxPendingAbilities));
                return;
            }
            maxPending = Integer.parseInt(maxPendingStr);
            if (maxPending < -1) {
                maxPendingAbilitiesField.setValue(String.valueOf(currentMaxPendingAbilities));
                return;
            }

            NetworkHandler.INSTANCE.sendToServer(new UpdateServerConfigPacket(initialSkillPoints, maxPending));
            onClose();
        } catch (NumberFormatException e) {
            initialSkillPointsField.setValue(String.valueOf(currentInitialSkillPoints));
            maxPendingAbilitiesField.setValue(String.valueOf(currentMaxPendingAbilities));
        }
    }

    public void updateConfigValues(int initialSkillPoints, int maxPendingAbilities) {
        this.currentInitialSkillPoints = initialSkillPoints;
        this.currentMaxPendingAbilities = maxPendingAbilities;
        if (initialSkillPointsField != null) {
            initialSkillPointsField.setValue(String.valueOf(initialSkillPoints));
        }
        if (maxPendingAbilitiesField != null) {
            maxPendingAbilitiesField.setValue(String.valueOf(maxPendingAbilities));
        }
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

        g.drawString(font, Component.translatable("bellamod.admin.config.initial_skill_points"),
                leftPos + 20, topPos + 54, 0xFFFFFF, false);

        g.drawString(font, Component.translatable("bellamod.admin.config.max_pending_abilities"),
                leftPos + 20, topPos + 92, 0xFFFFFF, false);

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
