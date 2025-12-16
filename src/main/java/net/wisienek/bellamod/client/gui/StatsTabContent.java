package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class StatsTabContent {

	private final TabbedCharacterScreen screen;
	private final int leftPos;
	private final int topPos;
	private final int width;
	private final int height;

	private int scroll;
	private int maxScroll;
	private IconButton abilitySelectButton;

	public StatsTabContent(TabbedCharacterScreen screen, int leftPos, int topPos, int width, int height) {
		this.screen = screen;
		this.leftPos = leftPos;
		this.topPos = topPos;
		this.width = width;
		this.height = height;
	}

	public void init() {
		scroll = 0;
		maxScroll = 0;

		int buttonSize = 20;
		int buttonX = leftPos + width - buttonSize - 8;
		int buttonY = topPos + 6;

		ItemStack icon = new ItemStack(Items.ENCHANTED_BOOK);
		Component tooltip = Component.translatable("bellamod.character.stats.select_ability");
		abilitySelectButton = new IconButton(buttonX, buttonY, buttonSize, buttonSize, tooltip,
				() -> {
					Minecraft.getInstance().setScreen(new AbilitySelectionScreen(screen));
				}, icon);
		screen.addPublicWidget(abilitySelectButton);
	}

	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int x = leftPos + 10;
		int y = topPos + 24;

		g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.title"), x,
				topPos + 6,
				0xFFFFFF, false);

		PlayerCharacterData data = screen.getData();
		if (data == null) {
			g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.loading"), x, y,
					0xAAAAAA, false);
			return;
		}

		int availablePoints = data.getAvailableSkillPoints();
		String pointsText = Component.translatable("bellamod.character.stats.points_available", availablePoints)
				.getString();
		g.drawString(Minecraft.getInstance().font, pointsText, x, topPos + 18,
				availablePoints > 0 ? 0xFF55FF55 : 0xFFFF5555, false);

		int statY = y + 8;

		statY = renderStatLine(g, mouseX, mouseY, x, statY, "bellamod.stat.strength", data.getBaseStrength(),
				data.getStrength(), buildSources(data, StatKey.STRENGTH));

		statY = renderStatLine(g, mouseX, mouseY, x, statY, "bellamod.stat.agility", safeGetBaseAgility(data),
				safeGetTotalAgility(data), buildSources(data, StatKey.AGILITY));

		statY = renderStatLine(g, mouseX, mouseY, x, statY, "bellamod.stat.intelligence", data.getBaseIntelligence(),
				data.getIntelligence(), buildSources(data, StatKey.INTELLIGENCE));

		int listTop = statY + 10;
		g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.abilities"), x,
				listTop,
				0xFFFFFF, false);

		int clipX1 = leftPos + 8;
		int clipY1 = listTop + 14;
		int clipX2 = leftPos + width - 8;
		int clipY2 = topPos + height - 10;

		int innerY = clipY1 - scroll;

		List<CharacterAbility> abilities = data.getAbilities();
		if (abilities == null)
			abilities = List.of();

		int contentHeight = Math.max(16, abilities.size() * 14 + 6);
		int viewHeight = (clipY2 - clipY1);
		maxScroll = Math.max(0, contentHeight - viewHeight);
		scroll = clamp(scroll, 0, maxScroll);

		g.enableScissor(clipX1, clipY1, clipX2, clipY2);

		if (abilities.isEmpty()) {
			g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.no_abilities"),
					x,
					innerY, 0xAAAAAA, false);
		} else {
			abilities = abilities.stream().sorted(Comparator.comparing(a -> safeAbilityName(a).toLowerCase())).toList();

			for (CharacterAbility a : abilities) {
				g.drawString(Minecraft.getInstance().font, Component.literal("• " + safeAbilityName(a)), x, innerY,
						0xFFFFCC,
						false);
				innerY += 14;
			}
		}

		g.disableScissor();

		renderScrollbar(g, clipX2 - 6, clipY1, clipY2, scroll, maxScroll);
	}

	private int renderStatLine(
			GuiGraphics g, int mouseX, int mouseY, int x, int y, String statKeyTranslation, int base, int total,
			List<AbilitySource> sources) {
		int delta = total - base;

		g.drawString(Minecraft.getInstance().font, Component.translatable(statKeyTranslation), x, y, 0xA0A0A0, false);

		String valueText = base + " -> " + total + " (" + (delta >= 0 ? "+" : "") + delta + ")";
		int valueX = x + 110;
		int valueW = 120;

		int color = delta > 0 ? 0xFF55FF55 : (delta < 0 ? 0xFFFF5555 : 0xFFFFFFFF);
		g.drawString(Minecraft.getInstance().font, Component.literal(valueText), valueX, y, color, false);

		if (delta != 0 && isHovered(mouseX, mouseY, valueX, y, valueW, 10)) {
			screen.queueTooltip(buildTooltip(statKeyTranslation, sources), mouseX, mouseY);
		}

		return y + 14;
	}

	private static boolean isHovered(int mouseX, int mouseY, int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		int x1 = leftPos + 8;
		int y1 = topPos + 24 + 14 * 4 + 10 + 14;
		int x2 = leftPos + width - 8;
		int y2 = topPos + height - 10;

		if (mouseX >= x1 && mouseX < x2 && mouseY >= y1 && mouseY < y2) {
			scroll -= (int) (delta * 12);
			scroll = clamp(scroll, 0, maxScroll);
			return true;
		}
		return false;
	}

	private List<Component> buildTooltip(String statTranslationKey, List<AbilitySource> sources) {
		List<Component> out = new ArrayList<>();

		out.add(Component.translatable(statTranslationKey));

		if (sources.isEmpty()) {
			out.add(Component.translatable("bellamod.stats.tooltip.none"));
			return out;
		}

		Map<Group, List<AbilitySource>> grouped = new EnumMap<>(Group.class);
		for (Group g : Group.values())
			grouped.put(g, new ArrayList<>());
		for (AbilitySource s : sources)
			grouped.get(s.group).add(s);

		for (Group group : Group.values()) {
			List<AbilitySource> list = grouped.get(group);
			if (list.isEmpty())
				continue;

			out.add(Component.literal(" "));
			out.add(Component.translatable(group.translationKey));

			list.sort(Comparator.comparing(a -> a.name.toLowerCase()));
			for (AbilitySource s : list) {
				String sign = s.value >= 0 ? "+" : "";
				out.add(Component.literal("  • " + s.name + ": " + sign + s.value));
			}
		}

		return out;
	}

	private List<AbilitySource> buildSources(PlayerCharacterData data, StatKey stat) {
		List<CharacterAbility> abilities = data.getAbilities();
		if (abilities == null)
			return List.of();

		List<AbilitySource> out = new ArrayList<>();
		for (CharacterAbility a : abilities) {
			if (!safeIsApproved(a))
				continue;

			int v = switch (stat) {
				case STRENGTH -> safeStrengthMod(a);
				case AGILITY -> safeAgilityMod(a);
				case INTELLIGENCE -> safeIntelligenceMod(a);
			};

			if (v != 0)
				out.add(new AbilitySource(detectGroup(a), safeAbilityName(a), v));
		}
		return out;
	}

	private Group detectGroup(CharacterAbility a) {
		String id = safeTemplateId(a).toLowerCase();
		if (id.startsWith("offensive_") || id.startsWith("combat_"))
			return Group.OFFENSIVE;
		if (id.startsWith("defensive_"))
			return Group.DEFENSIVE;
		if (id.startsWith("craft_") || id.startsWith("rzemioslo_"))
			return Group.CRAFT;
		if (id.startsWith("science_") || id.startsWith("nauka_"))
			return Group.SCIENCE;
		if (id.startsWith("adaptation_") || id.startsWith("przystosowanie_"))
			return Group.ADAPTATION;
		if (id.startsWith("magic_") || id.startsWith("magia_"))
			return Group.MAGIC;
		if (id.startsWith("racial_") || id.startsWith("rasowe_"))
			return Group.RACIAL;
		return Group.OFFENSIVE;
	}

	private void renderScrollbar(GuiGraphics g, int x, int y1, int y2, int scroll, int maxScroll) {
		int h = y2 - y1;
		g.fill(x, y1, x + 2, y2, 0xFF2A2A2A);
		if (maxScroll <= 0)
			return;

		int thumbH = Math.max(12, (int) (h * (h / (double) (h + maxScroll))));
		int thumbY = y1 + (int) ((h - thumbH) * (scroll / (double) maxScroll));
		g.fill(x, thumbY, x + 2, thumbY + thumbH, 0xFFB0B0B0);
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}

	// ---- Safe access helpers ----

	private static int safeGetBaseAgility(PlayerCharacterData data) {
		try {
			return (int) data.getClass().getMethod("getBaseAgility").invoke(data);
		} catch (Exception ignored) {
			return 10;
		}
	}

	private static int safeGetTotalAgility(PlayerCharacterData data) {
		try {
			return (int) data.getClass().getMethod("getAgility").invoke(data);
		} catch (Exception ignored) {
			return safeGetBaseAgility(data);
		}
	}

	private static boolean safeIsApproved(CharacterAbility a) {
		try {
			return (boolean) a.getClass().getMethod("isApproved").invoke(a);
		} catch (Exception ignored) {
			return true;
		}
	}

	private static String safeAbilityName(CharacterAbility a) {
		try {
			String cn = (String) a.getClass().getMethod("getCustomName").invoke(a);
			if (cn != null && !cn.isBlank())
				return cn;
		} catch (Exception ignored) {
		}
		try {
			return (String) a.getClass().getMethod("getTemplateId").invoke(a);
		} catch (Exception ignored) {
		}
		return "Ability";
	}

	private static String safeTemplateId(CharacterAbility a) {
		try {
			return (String) a.getClass().getMethod("getTemplateId").invoke(a);
		} catch (Exception ignored) {
			return "";
		}
	}

	private static int safeStrengthMod(CharacterAbility a) {
		try {
			return (int) a.getClass().getMethod("getStrengthModifier").invoke(a);
		} catch (Exception ignored) {
			return 0;
		}
	}

	private static int safeAgilityMod(CharacterAbility a) {
		try {
			return (int) a.getClass().getMethod("getAgilityModifier").invoke(a);
		} catch (Exception ignored) {
			return 0;
		}
	}

	private static int safeIntelligenceMod(CharacterAbility a) {
		try {
			return (int) a.getClass().getMethod("getIntelligenceModifier").invoke(a);
		} catch (Exception ignored) {
			return 0;
		}
	}

	private enum StatKey {
		STRENGTH, AGILITY, INTELLIGENCE
	}

	private enum Group {
		OFFENSIVE("bellamod.ability.type.offensive"),
		DEFENSIVE("bellamod.ability.type.defensive"),
		CRAFT("bellamod.ability.type.craft"),
		SCIENCE("bellamod.ability.type.science"),
		ADAPTATION("bellamod.ability.type.adaptation"),
		MAGIC("bellamod.ability.type.magic"),
		RACIAL("bellamod.ability.type.racial");

		final String translationKey;

		Group(String translationKey) {
			this.translationKey = translationKey;
		}
	}

	private record AbilitySource(Group group, String name, int value) {
	}
}
