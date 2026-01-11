package net.wisienek.bellamod.client.gui.components;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.wisienek.bellamod.BellaMod;

public class StarRenderer {
    private static final int TEXTURE_SIZE = 32;
    private static final int RENDER_SIZE = 12;
    private static final ResourceLocation STAR_FILLED = new ResourceLocation(BellaMod.MOD_ID,
            "textures/gui/star_filled.png");
    private static final ResourceLocation STAR_OUTLINED = new ResourceLocation(BellaMod.MOD_ID,
            "textures/gui/star_outlined.png");

    public static void renderFilledStar(GuiGraphics g, int x, int y) {
        g.blit(STAR_FILLED, x, y, RENDER_SIZE, RENDER_SIZE, 0, 0, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE,
                TEXTURE_SIZE);
    }

    public static void renderOutlinedStar(GuiGraphics g, int x, int y) {
        g.blit(STAR_OUTLINED, x, y, RENDER_SIZE, RENDER_SIZE, 0, 0, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE,
                TEXTURE_SIZE);
    }

    public static int getStarsWidth(int count) {
        return count * (RENDER_SIZE + 2);
    }

    public static int getStarHeight() {
        return RENDER_SIZE;
    }
}
