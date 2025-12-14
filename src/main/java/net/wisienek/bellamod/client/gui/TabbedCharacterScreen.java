package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;

public class TabbedCharacterScreen extends EffectRenderingInventoryScreen<InventoryMenu> {

	private static final ResourceLocation INVENTORY_LOCATION = new ResourceLocation("minecraft",
	                                                                                "textures/gui/container/inventory" + ".png");

	private static final int TAB_WIDTH = 28;
	private static final int TAB_HEIGHT = 32;
	private static final int TAB_OVERLAP = 4;

	private CharacterTab currentTab = CharacterTab.INVENTORY;

	private ProfileTabContent profileContent;
	private StatsTabContent statsContent;

	public TabbedCharacterScreen (Player player) {
		super(player.inventoryMenu, player.getInventory(), Component.translatable("container.inventory"));
		this.imageWidth = 176;
		this.imageHeight = 166;
	}

	@Override
	protected void init () {
		super.init();

		if ( !ClientCharacterDataCache.hasData() ) {
			NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
		}

		profileContent = new ProfileTabContent(this);
		statsContent = new StatsTabContent(this);

		switchToTab(CharacterTab.INVENTORY);
	}

	private void switchToTab (CharacterTab tab) {
		if ( currentTab == tab ) return;

		clearTabWidgets();
		currentTab = tab;

		switch ( tab ) {
			case INVENTORY:
				// Default inventory, no custom widgets
				break;
			case PROFILE:
				profileContent.init(leftPos, topPos, imageWidth, imageHeight);
				break;
			case STATS:
				statsContent.init(leftPos, topPos, imageWidth, imageHeight);
				break;
		}
	}

	private void clearTabWidgets () {
		switch ( currentTab ) {
			case PROFILE:
				profileContent.clearWidgets();
				break;
			case STATS:
				statsContent.clearWidgets();
				break;
		}
	}

	@Override
	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		if ( currentTab == CharacterTab.INVENTORY ) {
			this.renderBackground(graphics);
		}

		super.render(graphics, mouseX, mouseY, partialTick);

		if ( currentTab != CharacterTab.INVENTORY ) {
			switch ( currentTab ) {
				case PROFILE:
					profileContent.render(graphics, mouseX, mouseY, partialTick);
					break;
				case STATS:
					statsContent.render(graphics, mouseX, mouseY, partialTick);
					break;
			}
		}

		this.renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg (GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		switch ( currentTab ) {
			case INVENTORY:
				renderInventoryBackground(graphics);
				break;
			case PROFILE:
			case STATS:
				renderCustomTabBackground(graphics);
				break;
		}

		renderTabs(graphics, mouseX, mouseY);
	}

	private void renderInventoryBackground (GuiGraphics graphics) {
		graphics.blit(INVENTORY_LOCATION, leftPos, topPos, 0, 0, imageWidth, imageHeight);
	}

	private void renderCustomTabBackground (GuiGraphics graphics) {
		// Blank background with inventory shape
		graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);

		// Border (dark on left/top, light on right/bottom for 3D effect)
		graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 1, 0xFF373737);
		graphics.fill(leftPos, topPos, leftPos + 1, topPos + imageHeight, 0xFF373737);
		graphics.fill(leftPos + imageWidth - 1, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFFFFFFF);
		graphics.fill(leftPos, topPos + imageHeight - 1, leftPos + imageWidth, topPos + imageHeight, 0xFFFFFFFF);
	}

	private void renderTabs (GuiGraphics graphics, int mouseX, int mouseY) {
		for ( CharacterTab tab : CharacterTab.values() ) {
			renderTab(graphics, tab, mouseX, mouseY);
		}
	}

	private void renderTab (GuiGraphics graphics, CharacterTab tab, int mouseX, int mouseY) {
		int tabX = leftPos + ( tab.getIndex() * TAB_WIDTH );
		int tabY = topPos - TAB_HEIGHT + TAB_OVERLAP;

		boolean isSelected = currentTab == tab;
		boolean isHovered = mouseX >= tabX && mouseX < tabX + TAB_WIDTH && mouseY >= tabY && mouseY < tabY + TAB_HEIGHT;

		// Tab background
		int bgColor = isSelected ? 0xFFC6C6C6 : ( isHovered ? 0xFFAAAAAA : 0xFF8B8B8B );

		if ( isSelected ) {
			// Selected tab is taller and blends with screen
			graphics.fill(tabX, tabY, tabX + TAB_WIDTH, topPos + 1, bgColor);
		}
		else {
			// Unselected tabs are shorter
			graphics.fill(tabX, tabY + 3, tabX + TAB_WIDTH, topPos, bgColor);
		}

		// Tab borders
		if ( !isSelected ) {
			graphics.fill(tabX, tabY + 3, tabX + 1, topPos, 0xFF373737); // Left
			graphics.fill(tabX + TAB_WIDTH - 1, tabY + 3, tabX + TAB_WIDTH, topPos, 0xFF373737); // Right
			graphics.fill(tabX, tabY + 3, tabX + TAB_WIDTH, tabY + 4, 0xFF373737); // Top
		}
		else {
			graphics.fill(tabX, tabY, tabX + 1, topPos + 1, 0xFF373737); // Left
			graphics.fill(tabX + TAB_WIDTH - 1, tabY, tabX + TAB_WIDTH, topPos + 1, 0xFF373737); // Right
			graphics.fill(tabX, tabY, tabX + TAB_WIDTH, tabY + 1, 0xFF373737); // Top
		}

		// Render icon
		int iconX = tabX + 6;
		int iconY = isSelected ? tabY + 8 : tabY + 11;
		graphics.renderItem(tab.getIcon(), iconX, iconY);

		// Tooltip on hover
		if ( isHovered && !isSelected ) {
			graphics.renderTooltip(font, tab.getName(), mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked (double mouseX, double mouseY, int button) {
		if ( button == 0 ) {
			for ( CharacterTab tab : CharacterTab.values() ) {
				if ( isMouseOverTab(tab, (int) mouseX, (int) mouseY) ) {
					switchToTab(tab);
					return true;
				}
			}
		}

		return super.mouseClicked(mouseX, mouseY, button);
	}

	private boolean isMouseOverTab (CharacterTab tab, int mouseX, int mouseY) {
		int tabX = leftPos + ( tab.getIndex() * TAB_WIDTH );
		int tabY = topPos - TAB_HEIGHT + TAB_OVERLAP;

		return mouseX >= tabX && mouseX < tabX + TAB_WIDTH && mouseY >= tabY && mouseY < tabY + TAB_HEIGHT;
	}

	@Override
	public boolean mouseScrolled (double mouseX, double mouseY, double delta) {
		if ( currentTab == CharacterTab.STATS ) {
			return statsContent.mouseScrolled(mouseX, mouseY, delta, delta);
		}
		return super.mouseScrolled(mouseX, mouseY, delta);
	}

	@Override
	protected void renderLabels (GuiGraphics graphics, int mouseX, int mouseY) {
		if ( currentTab == CharacterTab.INVENTORY ) {
			super.renderLabels(graphics, mouseX, mouseY);
		}
	}

	public void addContentWidget (net.minecraft.client.gui.components.AbstractWidget widget) {
		addRenderableWidget(widget);
	}

	public void removeContentWidget (net.minecraft.client.gui.components.AbstractWidget widget) {
		removeWidget(widget);
	}
}