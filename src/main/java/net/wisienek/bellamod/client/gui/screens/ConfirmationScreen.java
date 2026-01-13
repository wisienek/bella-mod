package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;

import javax.annotation.Nonnull;
import java.util.List;

public class ConfirmationScreen extends Screen {

    private static final int BASE_POPUP_WIDTH = 300;
    private static final int BASE_POPUP_HEIGHT = 120;

    private final Screen parent;
    private final Component title;
    private final Component message;
    private final Runnable onConfirm;
    private final Runnable onCancel;

    private int leftPos;
    private int topPos;
    private int popupWidth;
    private int popupHeight;

    public ConfirmationScreen(Screen parent, Component title, Component message, Runnable onConfirm,
            Runnable onCancel) {
        super(title);
        this.parent = parent;
        this.title = title;
        this.message = message;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    protected void init() {
        super.init();
        popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
        popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
        leftPos = GuiScaleHelper.centerX(popupWidth);
        topPos = GuiScaleHelper.centerY(popupHeight);

        int buttonWidth = 80;
        int buttonHeight = 20;
        int buttonSpacing = 10;
        int totalWidth = buttonWidth * 2 + buttonSpacing;
        int buttonsX = leftPos + (popupWidth - totalWidth) / 2;
        int buttonY = topPos + popupHeight - buttonHeight - 15;

        Button confirmBtn = Button.builder(Component.translatable("bellamod.gui.confirm"), b -> {
            onConfirm.run();
            if (parent instanceof AdminRaceListScreen) {
                ((AdminRaceListScreen) parent).refreshRaces();
            } else if (parent instanceof AdminAbilityListScreen) {
                ((AdminAbilityListScreen) parent).refreshAbilities();
            }
            Minecraft.getInstance().setScreen(parent);
        })
                .bounds(buttonsX, buttonY, buttonWidth, buttonHeight)
                .build();
        confirmBtn.setFGColor(0xFFFF5555);
        addRenderableWidget(confirmBtn);

        Button cancelBtn = Button.builder(Component.translatable("bellamod.gui.cancel"), b -> {
            onCancel.run();
            Minecraft.getInstance().setScreen(parent);
        })
                .bounds(buttonsX + buttonWidth + buttonSpacing, buttonY, buttonWidth, buttonHeight)
                .build();
        addRenderableWidget(cancelBtn);
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + popupWidth, topPos + popupHeight, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + popupWidth - 1, topPos + popupHeight - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        int messageY = topPos + 35;
        int maxWidth = popupWidth - 20;
        var wrappedMessage = font.split(message, maxWidth);
        for (var line : wrappedMessage) {
            g.drawString(font, line, leftPos + 10, messageY, 0xFFFFFF, false);
            messageY += font.lineHeight + 2;
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        onCancel.run();
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
