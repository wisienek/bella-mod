package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;

public class CharacterInventoryScreen extends EffectRenderingInventoryScreen<InventoryMenu> {

	private static final ResourceLocation BACKGROUND = new ResourceLocation("minecraft",
	                                                                        "textures/gui/container/inventory.png");

	private static final int EXTENDED_WIDTH = 124;
	private static final int TAB_HEIGHT = 28;

	private CharacterTab currentTab = CharacterTab.PROFILE;
	private Button profileButton;
	private Button statsButton;

	public CharacterInventoryScreen (Player player) {
		super(player.inventoryMenu, player.getInventory(), Component.translatable("bellamod.gui.character.title"));
		this.imageWidth = 176 + EXTENDED_WIDTH;
		this.imageHeight = 166;
	}

	@Override
	protected void init () {
		super.init();

		// Request data if not cached
		if ( !ClientCharacterDataCache.hasData() ) {
			NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
		}

		// Position tabs in the extended area
		int extendedLeft = leftPos + 176;
		int tabTop = topPos + 4;

		profileButton = Button.builder(Component.translatable("bellamod.gui.character.profile"),
		                               btn -> switchTab(CharacterTab.PROFILE))
		                      .bounds(extendedLeft + 4, tabTop, 58, 20)
		                      .build();

		statsButton = Button.builder(Component.translatable("bellamod.gui.character.stats"),
		                             btn -> switchTab(CharacterTab.STATS))
		                    .bounds(extendedLeft + 64, tabTop, 56, 20)
		                    .build();

		addRenderableWidget(profileButton);
		addRenderableWidget(statsButton);

		switchTab(CharacterTab.PROFILE);
	}

	private void switchTab (CharacterTab tab) {
		currentTab = tab;
		profileButton.active = ( tab != CharacterTab.PROFILE );
		statsButton.active = ( tab != CharacterTab.STATS );
	}

	@Override
	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		this.renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg (GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		// Render base inventory
		graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, 176, this.imageHeight);

		// Render extended panel background
		int extendedLeft = leftPos + 176;
		graphics.fill(extendedLeft, topPos, extendedLeft + EXTENDED_WIDTH, topPos + imageHeight, 0xFFC6C6C6);

		// Border
		graphics.fill(extendedLeft, topPos, extendedLeft + 1, topPos + imageHeight, 0xFF8B8B8B);
		graphics.fill(extendedLeft, topPos, extendedLeft + EXTENDED_WIDTH, topPos + 1, 0xFF8B8B8B);
		graphics.fill(extendedLeft + EXTENDED_WIDTH - 1, topPos, extendedLeft + EXTENDED_WIDTH, topPos + imageHeight,
		              0xFFFFFFFF);
		graphics.fill(extendedLeft, topPos + imageHeight - 1, extendedLeft + EXTENDED_WIDTH, topPos + imageHeight,
		              0xFFFFFFFF);

		// Render player model
		InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, leftPos + 51, topPos + 75, 30, leftPos + 51 - mouseX,
		                                                    topPos + 75 - 50 - mouseY, this.minecraft.player);

		// Render tab content
		renderTabContent(graphics, mouseX, mouseY, partialTick);
	}

	private void renderTabContent (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		PlayerCharacterData data = ClientCharacterDataCache.get();

		int extendedLeft = leftPos + 176;
		int contentTop = topPos + TAB_HEIGHT + 4;
		int contentLeft = extendedLeft + 6;

		if ( data == null ) {
			graphics.drawString(font, "Loading...", contentLeft, contentTop, 0x404040);
			return;
		}

		switch ( currentTab ) {
			case PROFILE:
				renderProfileTab(graphics, data, contentLeft, contentTop);
				break;
			case STATS:
				renderStatsTab(graphics, data, contentLeft, contentTop);
				break;
		}
	}

	private void renderProfileTab (GuiGraphics graphics, PlayerCharacterData data, int x, int y) {
		int lineHeight = 10;

		drawLabel(graphics, "Name:", x, y);
		drawValue(graphics, data.getName(), x, y + lineHeight);
		y += lineHeight * 2 + 2;

		drawLabel(graphics, "Age:", x, y);
		drawValue(graphics, String.valueOf(data.getAge()), x, y + lineHeight);
		y += lineHeight * 2 + 2;

		drawLabel(graphics, "Gender:", x, y);
		drawValue(graphics, data.getPersonality(), x, y + lineHeight);
		y += lineHeight * 2 + 2;

		drawLabel(graphics, "Origin:", x, y);
		drawValue(graphics, truncate(data.getAppearance(), 15), x, y + lineHeight);
	}

	private void renderStatsTab (GuiGraphics graphics, PlayerCharacterData data, int x, int y) {
		int lineHeight = 12;

		drawLabel(graphics, "=== Stats ===", x, y);
		y += lineHeight + 2;

		drawStat(graphics, "STR", data.getBaseStrength(), data.getStrength(), x, y);
		y += lineHeight;

		drawStat(graphics, "CON", data.getBaseConstitution(), data.getConstitution(), x, y);
		y += lineHeight;

		drawStat(graphics, "INT", data.getBaseIntelligence(), data.getIntelligence(), x, y);
		y += lineHeight + 4;

		drawLabel(graphics, "=== SP ===", x, y);
		y += lineHeight;

		graphics.drawString(font, String.format("%d / %d", data.getUsedSkillPoints(), data.getTotalSkillPoints()), x, y,
		                    0x404040);
		y += lineHeight + 4;

		drawLabel(graphics, "=== Abilities ===", x, y);
		y += lineHeight;

		if ( data.getAbilities().isEmpty() ) {
			graphics.drawString(font, "None", x, y, 0x808080);
		}
		else {
			int count = 0;
			for ( var ability : data.getAbilities() ) {
				if ( count >= 6 ) {
					graphics.drawString(font, "...", x, y, 0x808080);
					break;
				}

				String prefix = switch ( ability.getStatus() ) {
					case APPROVED -> "✓";
					case PENDING -> "?";
					case REJECTED -> "✗";
				};

				int color = switch ( ability.getStatus() ) {
					case APPROVED -> 0x00AA00;
					case PENDING -> 0xAAAA00;
					case REJECTED -> 0xAA0000;
				};

				String text = prefix + " " + truncate(ability.getCustomName(), 12);
				graphics.drawString(font, text, x, y, color);
				y += lineHeight - 2;
				count++;
			}
		}
	}

	private void drawLabel (GuiGraphics graphics, String text, int x, int y) {
		graphics.drawString(font, text, x, y, 0x404040);
	}

	private void drawValue (GuiGraphics graphics, String text, int x, int y) {
		graphics.drawString(font, text, x, y, 0x000000);
	}

	private void drawStat (GuiGraphics graphics, String label, int base, int total, int x, int y) {
		graphics.drawString(font, label + ":", x, y, 0x404040);

		int color = total > base ? 0x00AA00 : ( total < base ? 0xAA0000 : 0x000000 );
		String value = base == total ? String.valueOf(base) : base + "→" + total;

		graphics.drawString(font, value, x + 32, y, color);
	}

	private String truncate (String text, int maxLength) {
		if ( text == null ) return "";
		return text.length() > maxLength ? text.substring(0, maxLength - 2) + ".." : text;
	}

	@Override
	protected void renderLabels (GuiGraphics graphics, int mouseX, int mouseY) {
		// Don't render the default "Inventory" title
	}

	private enum CharacterTab {
		PROFILE, STATS
	}
}