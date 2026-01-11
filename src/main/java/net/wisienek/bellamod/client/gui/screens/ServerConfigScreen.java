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
    private static final int POPUP_HEIGHT = 200;
    private final Screen parent;
    private int leftPos;
    private int topPos;

    private EditBox initialSkillPointsField;
    private int currentInitialSkillPoints = 35;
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

        int fieldY = topPos + 50;
        int fieldWidth = 100;
        int fieldHeight = 18;
        int fieldX = leftPos + POPUP_WIDTH - fieldWidth - 20;

        initialSkillPointsField = new EditBox(font, fieldX, fieldY, fieldWidth, fieldHeight,
                Component.translatable("bellamod.admin.config.initial_skill_points"));
        initialSkillPointsField.setValue(String.valueOf(currentInitialSkillPoints));
        initialSkillPointsField.setFilter(s -> {
            if (s.isEmpty())
                return true;
            try {
                int value = Integer.parseInt(s);
                return value >= 0;
            } catch (NumberFormatException e) {
                return false;
            }
        });
        initialSkillPointsField.setTooltip(Tooltip.create(
                Component.translatable("bellamod.admin.config.initial_skill_points.tooltip")));
        addRenderableWidget(initialSkillPointsField);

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

            NetworkHandler.INSTANCE.sendToServer(new UpdateServerConfigPacket(initialSkillPoints));
            onClose();
        } catch (NumberFormatException e) {
            initialSkillPointsField.setValue(String.valueOf(currentInitialSkillPoints));
        }
    }

    public void updateConfigValues(int initialSkillPoints) {
        this.currentInitialSkillPoints = initialSkillPoints;
        if (initialSkillPointsField != null) {
            initialSkillPointsField.setValue(String.valueOf(initialSkillPoints));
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

        int labelY = topPos + 54;
        g.drawString(font, Component.translatable("bellamod.admin.config.initial_skill_points"),
                leftPos + 20, labelY, 0xFFFFFF, false);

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
