package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.List;

public class StatsTab implements Tab {

	private static final int LINE_HEIGHT = 12;

	private final CharacterScreen parent;

	private int left;
	private int top;
	private int bottom;
	private int x;

	private int scrollOffset = 0;

	public StatsTab (CharacterScreen parent) {
		this.parent = parent;
	}

	@Override
	public void init (int leftPos, int topPos, int width, int height) {
		this.left = leftPos + 14;
		this.top = topPos + 26;
		this.bottom = topPos + height - 14;
		this.x = left;
		scrollOffset = 0;
	}

	@Override
	public void render (GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		PlayerCharacterData data = parent.getData();

		g.drawString(font(), Component.translatable("bellamod.character.stats.title"), x, top - 14, 0xFFFFFF);

		if ( data == null ) {
			g.drawString(font(), Component.translatable("bellamod.character.stats.loading"), x, top, 0xAAAAAA);
			return;
		}

		int y = top;

		y = drawStat(g, y, "strength", data.getBaseStrength(), data.getStrength());
		y = drawStat(g, y, "constitution", data.getBaseConstitution(), data.getConstitution());
		y = drawStat(g, y, "intelligence", data.getBaseIntelligence(), data.getIntelligence());

		y += 6;

		g.drawString(font(), Component.translatable("bellamod.character.stats.abilities"), x, y, 0xFFFFFF);

		y += 12;

		List<CharacterAbility> abilities = data.getAbilities();
		if ( abilities.isEmpty() ) {
			g.drawString(font(), Component.translatable("bellamod.character.stats.no_abilities"), x, y, 0xAAAAAA);
			return;
		}

		int visibleLines = Math.max(1, ( bottom - y ) / LINE_HEIGHT);
		int maxScroll = Math.max(0, abilities.size() - visibleLines);
		scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);

		for ( int i = 0; i < visibleLines && i + scrollOffset < abilities.size(); i++ ) {
			CharacterAbility a = abilities.get(i + scrollOffset);
			g.drawString(font(), Component.literal("• ").append(a.getCustomName()), x, y + i * LINE_HEIGHT, 0xFFFFAA);
		}
	}

	private int drawStat (GuiGraphics g, int y, String key, int base, int total) {
		int color = total > base ? 0x55FF55 : total < base ? 0xFF5555 : 0xFFFFFF;

		g.drawString(font(), Component.translatable("bellamod.character.stats." + key), x, y, 0xFFFFFF);

		g.drawString(font(),
		             base == total ? Component.literal(Integer.toString(base)) : Component.literal(base + " → " + total),
		             x + 120, y, color);

		return y + 14;
	}

	public boolean onScroll (double delta, double mouseX, double mouseY) {
		if ( mouseX < x || mouseX > x + 220 ) return false;
		if ( mouseY < top || mouseY > bottom ) return false;

		scrollOffset += delta > 0 ? -1 : 1;
		return true;
	}

	@Override
	public void clearWidgets () {
		// no widgets here
	}

	private net.minecraft.client.gui.Font font () {
		return parent.getMinecraft().font;
	}
}
