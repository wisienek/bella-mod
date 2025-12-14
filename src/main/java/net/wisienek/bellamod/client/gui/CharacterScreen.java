package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;

import java.util.ArrayList;
import java.util.List;

public class CharacterScreen extends Screen {

	// Safe default background (always present)
	private static final ResourceLocation BACKGROUND = new ResourceLocation("minecraft",
	                                                                        "textures/gui/container/generic_54.png");

	private static final int TAB_SIZE = 28;

	private int leftPos;
	private int topPos;
	private final int imageWidth = 248;
	private final int imageHeight = 186;

	private final List<AbstractWidget> tabButtons = new ArrayList<>();
	private Tab activeTab;
	private int activeTabIndex = -1;


	public CharacterScreen () {
		super(Component.translatable("bellamod.character.title"));
	}

	@Override
	protected void init () {
		leftPos = ( width - imageWidth ) / 2;
		topPos = ( height - imageHeight ) / 2;

		// Request data if not cached yet
		if ( !ClientCharacterDataCache.hasData() ) {
			NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
		}

		initTabs();
		setActiveTab(0, () -> {
			activeTab = new ProfileTab(this);
			activeTab.init(leftPos, topPos, imageWidth, imageHeight);
		});

	}

	private void initTabs () {
		for ( AbstractWidget w : tabButtons ) {
			removeWidget(w);
		}
		tabButtons.clear();

		addTabButton(0, new ItemStack(Items.NAME_TAG), Component.translatable("bellamod.character.tab.profile"), () -> {
			activeTab = new ProfileTab(this);
			activeTab.init(leftPos, topPos, imageWidth, imageHeight);
		});

		addTabButton(1, new ItemStack(Items.NETHER_STAR), Component.translatable("bellamod.character.tab.stats"), () -> {
			activeTab = new StatsTab(this);
			activeTab.init(leftPos, topPos, imageWidth, imageHeight);
		});
	}

	private void addTabButton (
			int index, ItemStack icon, Component tooltip, Runnable onClick
	) {
		int x = leftPos + index * ( TAB_SIZE + 2 );
		int y = topPos - TAB_SIZE;

		SquareTabButton btn = new SquareTabButton(x, y, icon, tooltip, () -> setActiveTab(index, onClick));

		addRenderableWidget(btn);
		tabButtons.add(btn);
	}

	private void setActiveTab (int index, Runnable createTab) {
		if ( activeTabIndex == index ) return;

		activeTabIndex = index;

		if ( activeTab != null ) {
			activeTab.clearWidgets();
		}

		for ( int i = 0; i < tabButtons.size(); i++ ) {
			( (SquareTabButton) tabButtons.get(i) ).setSelected(i == index);
		}

		createTab.run();
	}

	private void setActiveTab (Tab tab) {
		if ( activeTab != null ) {
			activeTab.clearWidgets();
		}
		activeTab = tab;
		activeTab.init(leftPos, topPos, imageWidth, imageHeight);
	}

	public PlayerCharacterData getData () {
		return ClientCharacterDataCache.get();
	}

	@Override
	public boolean mouseScrolled (double mouseX, double mouseY, double delta) {
		if ( activeTab instanceof StatsTab stats ) {
			if ( stats.onScroll(delta, mouseX, mouseY) ) {
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, delta);
	}

	@Override
	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics);

		graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);

		super.render(graphics, mouseX, mouseY, partialTick);

		if ( activeTab != null ) {
			activeTab.render(graphics, mouseX, mouseY, partialTick);
		}
	}

	// ======= Public helpers for tabs =======

	public void addTabWidget (AbstractWidget widget) {
		addRenderableWidget(widget);
	}

	public void removeTabWidget (AbstractWidget widget) {
		removeWidget(widget);
	}

	public int getLeftPos () {
		return leftPos;
	}

	public int getTopPos () {
		return topPos;
	}

	public int getImageWidth () {
		return imageWidth;
	}

	public int getImageHeight () {
		return imageHeight;
	}

	// ======= Tab button widget =======

	private final class SquareTabButton extends AbstractWidget {

		private final ItemStack icon;
		private final Runnable onClick;
		private boolean selected;

		private SquareTabButton (int x, int y, ItemStack icon, Component tooltip, Runnable onClick) {
			super(x, y, TAB_SIZE, TAB_SIZE, Component.empty());
			this.icon = icon;
			this.onClick = onClick;
			this.setTooltip(Tooltip.create(tooltip));
		}

		private void setSelected (boolean selected) {
			this.selected = selected;
		}

		@Override
		protected void renderWidget (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			int bg = selected ? 0xFFB0B0B0 : 0xFF7A7A7A;
			if ( isHovered ) {
				bg = selected ? 0xFFD0D0D0 : 0xFF9A9A9A;
			}

			graphics.fill(getX(), getY(), getX() + width, getY() + height, bg);
			graphics.fill(getX(), getY(), getX() + width, getY() + 1, 0xFF2A2A2A);
			graphics.fill(getX(), getY() + height - 1, getX() + width, getY() + height, 0xFF2A2A2A);
			graphics.fill(getX(), getY(), getX() + 1, getY() + height, 0xFF2A2A2A);
			graphics.fill(getX() + width - 1, getY(), getX() + width, getY() + height, 0xFF2A2A2A);

			graphics.renderItem(icon, getX() + 6, getY() + 6);
		}

		@Override
		public boolean mouseClicked (double mouseX, double mouseY, int button) {
			if ( !active || !visible ) return false;
			if ( isHoveredOrFocused() && button == 0 ) {
				onClick.run();
				return true;
			}
			return false;
		}

		@Override
		protected void updateWidgetNarration (net.minecraft.client.gui.narration.NarrationElementOutput narration) {
		}
	}
}
