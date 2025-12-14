package net.wisienek.bellamod.client.gui;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class InventoryTopTabButton extends AbstractWidget {

	public static final int SIZE = 24;

	private final InventoryTopTab tab;
	private final Runnable onClick;
	private boolean selected;
	@Nullable
	private ItemStack iconStack;

	public InventoryTopTabButton(int x, int y, @Nonnull InventoryTopTab tab, @Nonnull Component tooltip,
			@Nonnull Runnable onClick) {
		this(x, y, tab, tooltip, onClick, null);
	}

	public InventoryTopTabButton(int x, int y, @Nonnull InventoryTopTab tab, @Nonnull Component tooltip,
			@Nonnull Runnable onClick, @Nullable ItemStack iconStack) {
		super(x, y, SIZE, SIZE, Component.empty());
		this.tab = tab;
		this.onClick = onClick;
		this.selected = false;
		this.iconStack = iconStack;
		this.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tooltip));
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	public void setIconStack(@Nullable ItemStack iconStack) {
		this.iconStack = iconStack;
	}

	@Nullable
	public ItemStack getIconStack() {
		return iconStack;
	}

	@Override
	protected void renderWidget(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int bg;
		if (selected)
			bg = 0xFFC6C6C6;
		else if (isHoveredOrFocused())
			bg = 0xFF8B8B8B;
		else
			bg = 0xFF6B6B6B;

		g.fill(getX(), getY(), getX() + width, getY() + height, bg);

		g.fill(getX(), getY(), getX() + width, getY() + 1, 0xFF373737);
		g.fill(getX(), getY(), getX() + 1, getY() + height, 0xFF373737);
		g.fill(getX() + width - 1, getY(), getX() + width, getY() + height, 0xFFFFFFFF);
		g.fill(getX(), getY() + height - 1, getX() + width, getY() + height, 0xFFFFFFFF);

		ItemStack stack = this.iconStack;
		if (stack != null && !stack.isEmpty()) {
			int iconX = getX() + (width - 16) / 2;
			int iconY = getY() + (height - 16) / 2;
			g.renderItem(stack, iconX, iconY);
			g.renderItemDecorations(Minecraft.getInstance().font, stack, iconX, iconY);
		} else {
			String letter = switch (tab) {
				case INVENTORY -> "I";
				case PROFILE -> "P";
				case STATS -> "S";
			};

			g.drawString(Minecraft.getInstance().font, letter, getX() + 8, getY() + 7, 0xFF000000, false);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!active || !visible)
			return false;
		if (button == 0 && isHoveredOrFocused()) {
			onClick.run();
			return true;
		}
		return false;
	}

	@Override
	protected void updateWidgetNarration(@Nonnull NarrationElementOutput narration) {
	}
}
