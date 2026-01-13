package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;

public final class GuiScaleHelper {
    private static final int MARGIN = 16;
    private static final int MIN_SIZE = 120;
    private static final double BOOST_SMALL_SCALE = 1.35;
    private static final double BOOST_MED_SCALE = 1.2;

    private GuiScaleHelper() {
    }

    public static int scaledWidth(int desiredWidth) {
        var window = Minecraft.getInstance().getWindow();
        int maxWidth = Math.max(MIN_SIZE, window.getGuiScaledWidth() - MARGIN);
        double boosted = desiredWidth * scaleBoost();
        return (int) Math.min(Math.round(boosted), maxWidth);
    }

    public static int scaledHeight(int desiredHeight) {
        var window = Minecraft.getInstance().getWindow();
        int maxHeight = Math.max(MIN_SIZE, window.getGuiScaledHeight() - MARGIN);
        double boosted = desiredHeight * scaleBoost();
        return (int) Math.min(Math.round(boosted), maxHeight);
    }

    public static int centerX(int contentWidth) {
        var window = Minecraft.getInstance().getWindow();
        return (window.getGuiScaledWidth() - contentWidth) / 2;
    }

    public static int centerY(int contentHeight) {
        var window = Minecraft.getInstance().getWindow();
        return (window.getGuiScaledHeight() - contentHeight) / 2;
    }

    public static double guiScaleFactor() {
        return Minecraft.getInstance().getWindow().getGuiScale();
    }

    private static double scaleBoost() {
        double scale = guiScaleFactor();
        if (scale < 2.5) {
            return BOOST_SMALL_SCALE;
        }
        if (scale < 3.0) {
            return BOOST_MED_SCALE;
        }
        return 1.0;
    }
}
