package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;

public interface Tab {
	void init (int leftPos, int topPos, int width, int height);

	void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

	void clearWidgets ();
}
