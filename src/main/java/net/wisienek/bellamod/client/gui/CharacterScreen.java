package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;
import org.jetbrains.annotations.NotNull;

public class CharacterScreen extends Screen {

	private static final int TAB_WIDTH = 100;
	private static final int TAB_HEIGHT = 25;

	private CharacterTab currentTab = CharacterTab.PROFILE;

	private ProfileTab profileTab;
	private StatsTab statsTab;

	private Button profileTabButton;
	private Button statsTabButton;

	public CharacterScreen () {
		super(Component.literal("Character Sheet"));
	}

	@Override
	protected void init () {
		super.init();

		int centerX = this.width / 2;
		int topY = 20;

		// Tab buttons
		profileTabButton = Button.builder(Component.literal("Profile"), button -> switchTab(CharacterTab.PROFILE))
		                         .bounds(centerX - TAB_WIDTH - 5, topY, TAB_WIDTH, TAB_HEIGHT)
		                         .build();

		statsTabButton = Button.builder(Component.literal("Stats & Abilities"), button -> switchTab(CharacterTab.STATS))
		                       .bounds(centerX + 5, topY, TAB_WIDTH, TAB_HEIGHT)
		                       .build();

		addRenderableWidget(profileTabButton);
		addRenderableWidget(statsTabButton);

		// Initialize tabs
		profileTab = new ProfileTab(this, this.width, this.height);
		statsTab = new StatsTab(this, this.width, this.height);

		// Switch to profile tab by default
		switchTab(CharacterTab.PROFILE);
	}

	private void switchTab (CharacterTab tab) {
		// Clear current tab widgets
		this.clearWidgets();

		// Re-add tab buttons
		addRenderableWidget(profileTabButton);
		addRenderableWidget(statsTabButton);

		// Update active state
		profileTabButton.active = ( tab != CharacterTab.PROFILE );
		statsTabButton.active = ( tab != CharacterTab.STATS );

		currentTab = tab;

		// Initialize the selected tab
		switch ( tab ) {
			case PROFILE:
				profileTab.init();
				break;
			case STATS:
				statsTab.init();
				break;
		}
	}

	@Override
	public void render (@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Render background
		this.renderBackground(graphics);

		// Check if we have data
		if ( !ClientCharacterDataCache.hasData() ) {
			graphics.drawCenteredString(this.font, "Loading character data...", this.width / 2, this.height / 2, 0xFFFFFF);
			super.render(graphics, mouseX, mouseY, partialTick);
			return;
		}

		// Render title
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 5, 0xFFFFFF);

		// Render current tab
		switch ( currentTab ) {
			case PROFILE:
				profileTab.render(graphics, mouseX, mouseY, partialTick);
				break;
			case STATS:
				statsTab.render(graphics, mouseX, mouseY, partialTick);
				break;
		}

		// Render widgets (buttons, etc.)
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen () {
		return false;
	}

	public PlayerCharacterData getData () {
		return ClientCharacterDataCache.getCharacterData();
	}

	public <T extends AbstractWidget> void addWidget (T widget) {
		this.addRenderableWidget(widget);
	}

	private enum CharacterTab {
		PROFILE, STATS
	}
}