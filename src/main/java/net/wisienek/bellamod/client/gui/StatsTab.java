package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.List;

public class StatsTab {

	private final CharacterScreen parent;
	private final int width;
	private final int height;

	public StatsTab (CharacterScreen parent, int width, int height) {
		this.parent = parent;
		this.width = width;
		this.height = height;
	}

	public void init () {
		// Currently view-only, no interactive widgets needed
		// Future: Add ability management buttons for admins
	}

	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		PlayerCharacterData data = parent.getData();
		if ( data == null ) return;

		int leftX = width / 2 - 200;
		int startY = 60;
		int lineHeight = 15;

		// Base Stats Section
		graphics.drawString(parent.getMinecraft().font, "=== Base Statistics ===", leftX, startY, 0xFFFF00);

		startY += lineHeight + 5;

		graphics.drawString(parent.getMinecraft().font,
		                    String.format("Strength: %d (Base: %d)", data.getTotalStrength(), data.getBaseStrength()),
		                    leftX, startY, 0xFFFFFF);
		startY += lineHeight;

		graphics.drawString(parent.getMinecraft().font,
		                    String.format("Agility: %d (Base: %d)", data.getTotalAgility(), data.getBaseAgility()), leftX,
		                    startY, 0xFFFFFF);
		startY += lineHeight;

		graphics.drawString(parent.getMinecraft().font,
		                    String.format("Intelligence: %d (Base: %d)", data.getTotalIntelligence(),
		                                  data.getBaseIntelligence()), leftX, startY, 0xFFFFFF);
		startY += lineHeight * 2;

		// Skill Points Section
		graphics.drawString(parent.getMinecraft().font, "=== Skill Points ===", leftX, startY, 0xFFFF00);

		startY += lineHeight + 5;

		graphics.drawString(parent.getMinecraft().font, String.format("Total: %d", data.getTotalSkillPoints()), leftX,
		                    startY, 0xFFFFFF);
		startY += lineHeight;

		graphics.drawString(parent.getMinecraft().font, String.format("Used: %d", data.getUsedSkillPoints()), leftX,
		                    startY,
		                    0xFFFFFF);
		startY += lineHeight;

		graphics.drawString(parent.getMinecraft().font, String.format("Available: %d", data.getAvailableSkillPoints()),
		                    leftX, startY, 0x00FF00);
		startY += lineHeight * 2;

		// Abilities Section
		graphics.drawString(parent.getMinecraft().font, "=== Abilities ===", leftX, startY, 0xFFFF00);

		startY += lineHeight + 5;

		List<CharacterAbility> abilities = data.getAbilities();

		if ( abilities.isEmpty() ) {
			graphics.drawString(parent.getMinecraft().font, "No abilities yet", leftX + 10, startY, 0x888888);
		}
		else {
			for ( CharacterAbility ability : abilities ) {
				int color;
				String statusText;

				switch ( ability.getStatus() ) {
					case APPROVED:
						color = 0x00FF00;
						statusText = "[✓]";
						break;
					case PENDING:
						color = 0xFFFF00;
						statusText = "[?]";
						break;
					case REJECTED:
						color = 0xFF0000;
						statusText = "[✗]";
						break;
					default:
						color = 0xFFFFFF;
						statusText = "";
				}

				// Ability name and status
				graphics.drawString(parent.getMinecraft().font,
				                    String.format("%s %s (Level %d)", statusText, ability.getCustomName(), ability.getLevel()),
				                    leftX + 10, startY, color);
				startY += lineHeight;

				// Show modifiers if approved
				if ( ability.isApproved() ) {
					if ( ability.getStrengthModifier() != 0 ) {
						graphics.drawString(parent.getMinecraft().font,
						                    String.format("  +%d Strength", ability.getStrengthModifier()), leftX + 20, startY,
						                    0xAAAAAA);
						startY += lineHeight - 2;
					}
					if ( ability.getAgilityModifier() != 0 ) {
						graphics.drawString(parent.getMinecraft().font,
						                    String.format("  +%d Agility", ability.getAgilityModifier()), leftX + 20, startY,
						                    0xAAAAAA);
						startY += lineHeight - 2;
					}
					if ( ability.getIntelligenceModifier() != 0 ) {
						graphics.drawString(parent.getMinecraft().font,
						                    String.format("  +%d Intelligence", ability.getIntelligenceModifier()), leftX + 20,
						                    startY, 0xAAAAAA);
						startY += lineHeight - 2;
					}
					graphics.drawString(parent.getMinecraft().font, String.format("  Cost: %d SP", ability.getCost()),
					                    leftX + 20,
					                    startY, 0xAAAAAA);
					startY += lineHeight;
				}

				// Show rejection reason if rejected
				if ( ability.getStatus() == net.wisienek.bellamod.data.AbilityStatus.REJECTED && !ability.getRejectionReason()
				                                                                                         .isEmpty() ) {
					graphics.drawString(parent.getMinecraft().font, String.format("  Reason: %s", ability.getRejectionReason()),
					                    leftX + 20, startY, 0xFF8888);
					startY += lineHeight;
				}

				startY += 3; // Small gap between abilities

				// Prevent overflow
				if ( startY > height - 50 ) {
					graphics.drawString(parent.getMinecraft().font, "... (scroll down for more)", leftX + 10, startY, 0x888888);
					break;
				}
			}
		}
	}
}