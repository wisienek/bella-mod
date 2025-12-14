package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.wisienek.bellamod.BellaMod;

public class InventoryCharacterButton extends ImageButton {

	private static final ResourceLocation BUTTON_TEXTURE = new ResourceLocation(BellaMod.MOD_ID,
	                                                                            "textures/gui/character_button.png");

	public InventoryCharacterButton (int x, int y) {
		super(x, y, 20, 18, 0, 0, 19, BUTTON_TEXTURE, 32, 64, button -> openCharacterScreen(),
		      Component.translatable("bellamod.gui.character.button"));

		setTooltip(Tooltip.create(Component.translatable("bellamod.gui.character.tooltip")));
	}

	private static void openCharacterScreen () {
		Minecraft mc = Minecraft.getInstance();
		mc.setScreen(new TabbedCharacterScreen(mc.player));
	}

	@Override
	public void renderWidget (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Custom rendering - draw a simple icon
		int bgColor = this.isHovered ? 0xFFAAAAAA : 0xFF8B8B8B;
		graphics.fill(getX(), getY(), getX() + width, getY() + height, bgColor);

		// Border
		graphics.fill(getX(), getY(), getX() + width, getY() + 1, 0xFF373737);
		graphics.fill(getX(), getY(), getX() + 1, getY() + height, 0xFF373737);
		graphics.fill(getX() + width - 1, getY(), getX() + width, getY() + height, 0xFFFFFFFF);
		graphics.fill(getX(), getY() + height - 1, getX() + width, getY() + height, 0xFFFFFFFF);

		// Draw "C" for Character
		graphics.drawCenteredString(Minecraft.getInstance().font, "C", getX() + width / 2, getY() + 5, 0xFFFFFF);
	}
}