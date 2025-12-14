package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.ArrayList;
import java.util.List;

public class StatsTabContent {

	private final TabbedCharacterScreen parent;
	private final List<AbstractWidget> widgets = new ArrayList<>();

	private int leftPos;
	private int topPos;
	private int width;
	private int height;

	private int scrollOffset = 0;
	private int maxScroll = 0;

	private static final int LINE_HEIGHT = 11;
	private static final int SCROLL_SPEED = 3;

	public StatsTabContent (TabbedCharacterScreen parent) {
		this.parent = parent;
	}

	public void init (int leftPos, int topPos, int width, int height) {
		this.leftPos = leftPos;
		this.topPos = topPos;
		this.width = width;
		this.height = height;
		this.scrollOffset = 0;

		calculateMaxScroll();
	}

	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		PlayerCharacterData data = ClientCharacterDataCache.get();

		if ( data == null ) {
			graphics.drawCenteredString(parent.getMinecraft().font, Component.translatable("bellamod.loading"),
			                            leftPos + width / 2, topPos + height / 2, 0x404040);
			return;
		}

		// Enable scissor for scrolling area
		int contentTop = topPos + 10;
		int contentHeight = height - 20;

		graphics.enableScissor(leftPos, contentTop, leftPos + width, contentTop + contentHeight);

		int x = leftPos + 10;
		int y = contentTop - scrollOffset;

		// === Base Statistics ===
		y = drawSectionTitle(graphics, "bellamod.stats.title", x, y);
		y += 2;

		y = drawStat(graphics, "bellamod.stats.strength", data.getBaseStrength(), data.getStrength(), x, y);

		y = drawStat(graphics, "bellamod.stats.intelligence", data.getBaseIntelligence(), data.getIntelligence(), x, y);

		y = drawStat(graphics, "bellamod.stats.constitution", data.getBaseConstitution(), data.getConstitution(), x, y);

		y += 6;

		// === Skill Points ===
		y = drawSectionTitle(graphics, "bellamod.stats.sp.title", x, y);
		y += 2;

		graphics.drawString(parent.getMinecraft().font,
		                    Component.translatable("bellamod.stats.sp.total", data.getTotalSkillPoints()), x + 4, y,
		                    0x404040);
		y += LINE_HEIGHT;

		graphics.drawString(parent.getMinecraft().font,
		                    Component.translatable("bellamod.stats.sp.used", data.getUsedSkillPoints()), x + 4, y,
		                    0x404040);
		y += LINE_HEIGHT;

		int available = data.getAvailableSkillPoints();
		int availableColor = available > 0 ? 0x00AA00 : 0x404040;
		graphics.drawString(parent.getMinecraft().font, Component.translatable("bellamod.stats.sp.available", available),
		                    x + 4, y, availableColor);
		y += LINE_HEIGHT + 6;

		// === Abilities ===
		y = drawSectionTitle(graphics, "bellamod.stats.abilities.title", x, y);
		y += 2;

		List<CharacterAbility> abilities = data.getAbilities();

		if ( abilities.isEmpty() ) {
			graphics.drawString(parent.getMinecraft().font, Component.translatable("bellamod.stats.abilities.none"), x + 4
					, y,
			                    0x808080);
			y += LINE_HEIGHT;
		}
		else {
			for ( CharacterAbility ability : abilities ) {
				y = renderAbility(graphics, ability, x + 4, y);
			}
		}

		graphics.disableScissor();

		// Calculate max scroll based on content height
		int totalContentHeight = y - ( contentTop - scrollOffset );
		maxScroll = Math.max(0, totalContentHeight - contentHeight + 10);
		scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);

		// Render scrollbar if needed
		if ( maxScroll > 0 ) {
			renderScrollbar(graphics, contentTop, contentHeight);
		}
	}

	private int drawSectionTitle (GuiGraphics graphics, String translationKey, int x, int y) {
		graphics.drawString(parent.getMinecraft().font, Component.translatable(translationKey), x, y, 0x000000);
		return y + LINE_HEIGHT + 1;
	}

	private int drawStat (GuiGraphics graphics, String translationKey, int base, int total, int x, int y) {
		Component label = Component.translatable(translationKey);
		graphics.drawString(parent.getMinecraft().font, label, x + 4, y, 0x404040);

		String value;
		int color;

		if ( total > base ) {
			value = base + " → " + total;
			color = 0x00AA00;
		}
		else if ( total < base ) {
			value = base + " → " + total;
			color = 0xAA0000;
		}
		else {
			value = String.valueOf(base);
			color = 0x404040;
		}

		graphics.drawString(parent.getMinecraft().font, value, x + 100, y, color);

		return y + LINE_HEIGHT;
	}

	private int renderAbility (GuiGraphics graphics, CharacterAbility ability, int x, int y) {
		// Status icon and color
		String statusIcon;
		int nameColor;

		switch ( ability.getStatus() ) {
			case APPROVED:
				statusIcon = "✓";
				nameColor = 0x00AA00;
				break;
			case PENDING:
				statusIcon = "?";
				nameColor = 0xAAAA00;
				break;
			case REJECTED:
				statusIcon = "✗";
				nameColor = 0xAA0000;
				break;
			default:
				statusIcon = "•";
				nameColor = 0x404040;
		}

		// Ability name with level
		String abilityText = statusIcon + " " + ability.getCustomName() + " (Lvl " + ability.getLevel() + ")";
		graphics.drawString(parent.getMinecraft().font, abilityText, x, y, nameColor);
		y += LINE_HEIGHT;

		// Show modifiers if approved
		if ( ability.getStatus() == AbilityStatus.APPROVED ) {
			if ( ability.getStrengthModifier() != 0 ) {
				graphics.drawString(parent.getMinecraft().font, "  +" + ability.getStrengthModifier() + " STR", x + 8, y,
				                    0x606060);
				y += LINE_HEIGHT - 2;
			}
			if ( ability.getIntelligenceModifier() != 0 ) {
				graphics.drawString(parent.getMinecraft().font, "  +" + ability.getIntelligenceModifier() + " INT", x + 8, y,
				                    0x606060);
				y += LINE_HEIGHT - 2;
			}

			graphics.drawString(parent.getMinecraft().font, "  Cost: " + ability.getCost() + " SP", x + 8, y, 0x606060);
			y += LINE_HEIGHT;
		}

		// Show rejection reason if rejected
		if ( ability.getStatus() == AbilityStatus.REJECTED && ability.getRejectionReason() != null && !ability.getRejectionReason()
		                                                                                                      .isEmpty() ) {

			String reason = "  Reason: " + ability.getRejectionReason();
			// Wrap long reasons
			if ( reason.length() > 25 ) {
				reason = reason.substring(0, 22) + "...";
			}

			graphics.drawString(parent.getMinecraft().font, reason, x + 8, y, 0xAA5555);
			y += LINE_HEIGHT;
		}

		y += 3; // Spacing between abilities
		return y;
	}

	private void renderScrollbar (GuiGraphics graphics, int contentTop, int contentHeight) {
		int scrollbarX = leftPos + width - 6;
		int scrollbarHeight = Math.max(20, contentHeight * contentHeight / ( contentHeight + maxScroll ));
		int scrollbarY = contentTop + (int) ( (float) scrollOffset / maxScroll * ( contentHeight - scrollbarHeight ) );

		// Scrollbar track
		graphics.fill(scrollbarX, contentTop, scrollbarX + 4, contentTop + contentHeight, 0xFF8B8B8B);

		// Scrollbar thumb
		graphics.fill(scrollbarX, scrollbarY, scrollbarX + 4, scrollbarY + scrollbarHeight, 0xFF606060);
	}

	public boolean mouseScrolled (double mouseX, double mouseY, double deltaX, double deltaY) {
		if ( maxScroll > 0 ) {
			scrollOffset -= (int) ( deltaY * SCROLL_SPEED );
			scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);
			return true;
		}
		return false;
	}

	private void calculateMaxScroll () {
		// This will be recalculated during render
		maxScroll = 0;
	}

	public void clearWidgets () {
		for ( AbstractWidget widget : widgets ) {
			parent.removeContentWidget(widget);
		}
		widgets.clear();
	}
}