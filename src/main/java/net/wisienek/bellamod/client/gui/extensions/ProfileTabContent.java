package net.wisienek.bellamod.client.gui.extensions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.ChatFormatting;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.wisienek.bellamod.client.gui.screens.AdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;
import net.wisienek.bellamod.util.TextSanitizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProfileTabContent {

	private final TabbedCharacterScreen screen;
	private final int leftPos;
	private final int topPos;
	private final int width;
	private final int height;

	private final List<AbstractWidget> widgets = new ArrayList<>();
	private final List<AbstractWidget> scrollableWidgets = new ArrayList<>();
	private final Map<AbstractWidget, Integer> widgetOriginalY = new HashMap<>();
	private final List<LinkArea> linkAreas = new ArrayList<>();
	private final List<RaceArea> raceAreas = new ArrayList<>();

	private boolean editMode = false;
	private int scrollOffset = 0;
	private static final int BUTTON_AREA_HEIGHT = 30;

	private EditBox nameField;
	private EditBox lastnameField;
	private EditBox ageField;
	private EditBox looksAgeField;
	private EditBox dateOfBirthField;
	private CycleButton<String> raceButton;
	private MultilineEditBox descriptionField;
	private EditBox forumCharacterSheetUrlField;
	private EditBox adminPanelUrlField;
	private EditBox personalityField;
	private MultilineEditBox appearanceField;
	private MultilineEditBox oocNotesField;

	private IconButton editButton;
	private IconButton saveButton;

	public ProfileTabContent(TabbedCharacterScreen screen, int leftPos, int topPos, int width, int height) {
		this.screen = screen;
		this.leftPos = leftPos;
		this.topPos = topPos;
		this.width = width;
		this.height = height;
	}

	public void init() {
		clearWidgets();

		int buttonSize = 20;
		int buttonCount = (editMode ? 2 : 1);
		int buttonX = leftPos + width - (buttonCount * buttonSize + (buttonCount - 1) * 4) - 8;
		int buttonY = topPos + 6;

		ItemStack editIcon = editMode ? new ItemStack(Items.BARRIER) : new ItemStack(Items.WRITABLE_BOOK);
		Component editTooltip = Component.translatable(
				editMode ? "bellamod.character.profile.cancel" : "bellamod.character.profile.edit");
		editButton = new IconButton(buttonX, buttonY, buttonSize, buttonSize, editTooltip,
				() -> setEditMode(!editMode), editIcon);
		addWidget(editButton);

		if (editMode) {
			buttonX += buttonSize + 4;
			ItemStack saveIcon = new ItemStack(Items.EMERALD);
			Component saveTooltip = Component.translatable("bellamod.character.profile.save");
			saveButton = new IconButton(buttonX, buttonY, buttonSize, buttonSize, saveTooltip,
					() -> save(), saveIcon);
			addWidget(saveButton);
		}

		if (editMode) {
			initEditFields();
		}
	}

	private void initEditFields() {
		scrollableWidgets.clear();
		scrollOffset = 0;

		int x = leftPos + 10;
		int startY = topPos + 28; // shift content slightly down
		int y = startY;

		// Account for scrollbar width (6 pixels) + margin (4 pixels) = 10 pixels
		int fieldW = width - 30;
		int fieldH = 18;
		int labelGap = 10;
		int groupGap = 22; // Increased for better spacing in larger panel
		boolean isAdmin = screen instanceof AdminPanelScreen;

		nameField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.name"));
		nameField.setMaxLength(32);
		addScrollableWidget(nameField);
		y += fieldH + groupGap + labelGap;

		lastnameField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.lastname"));
		lastnameField.setMaxLength(32);
		addScrollableWidget(lastnameField);
		y += fieldH + groupGap + labelGap;

		ageField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, 60, fieldH,
				Component.translatable("bellamod.character.profile.label.age"));
		ageField.setMaxLength(3);
		addScrollableWidget(ageField);
		y += fieldH + groupGap + labelGap;

		looksAgeField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, 60, fieldH,
				Component.translatable("bellamod.character.profile.label.looks_age"));
		looksAgeField.setMaxLength(3);
		addScrollableWidget(looksAgeField);
		y += fieldH + groupGap + labelGap;

		dateOfBirthField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.date_of_birth"));
		dateOfBirthField.setMaxLength(32);
		addScrollableWidget(dateOfBirthField);
		y += fieldH + groupGap + labelGap;

		if (isAdmin) {
			List<String> availableRaceIds = new ArrayList<>();
			availableRaceIds.add("");
			RaceTemplateManager manager = RaceTemplateManager.getInstance();
			for (RaceTemplate race : manager.getAll()) {
				availableRaceIds.add(race.getId());
			}

			String currentRaceId = "";
			PlayerCharacterData data = screen.getData();
			if (data != null && !data.getRace().isEmpty()) {
				RaceTemplate currentRace = manager.get(data.getRace());
				if (currentRace != null) {
					currentRaceId = currentRace.getId();
				} else {
					for (RaceTemplate race : manager.getAll()) {
						if (TextSanitizer.stripLegacyFormatting(race.getName()).equalsIgnoreCase(data.getRace())) {
							currentRaceId = race.getId();
							break;
						}
					}
					if (currentRaceId.isEmpty() && !availableRaceIds.contains(data.getRace())) {
						availableRaceIds.add(data.getRace());
						currentRaceId = data.getRace();
					}
				}
			}

			if (!availableRaceIds.contains(currentRaceId)) {
				currentRaceId = "";
			}

			raceButton = CycleButton.<String>builder(
					raceId -> {
						if (raceId == null || raceId.isEmpty()) {
							return Component.translatable("bellamod.admin.race.create.parent_race.none");
						}
						RaceTemplate race = RaceTemplateManager.getInstance().get(raceId);
						if (race != null) {
							return Component.literal(TextSanitizer.stripLegacyFormatting(race.getName()));
						}
						return Component.literal(raceId);
					})
					.withValues(availableRaceIds)
					.withInitialValue(currentRaceId)
					.create(x, y + labelGap, fieldW, fieldH,
							Component.translatable("bellamod.character.profile.label.race"),
							(button, raceId) -> {
							});
			addScrollableWidget(raceButton);
			y += fieldH + groupGap + labelGap;
		} else {
			raceButton = null;
		}

		// Description field - taller for longer text
		int descriptionFieldH = fieldH * 3; // 3 lines tall
		descriptionField = new MultilineEditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW,
				descriptionFieldH,
				Component.translatable("bellamod.character.profile.label.description"));
		descriptionField.setMaxLength(512);
		addScrollableWidget(descriptionField);
		y += descriptionFieldH + groupGap + labelGap;

		forumCharacterSheetUrlField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.forum_character_sheet_url"));
		forumCharacterSheetUrlField.setMaxLength(256);
		addScrollableWidget(forumCharacterSheetUrlField);
		y += fieldH + groupGap + labelGap;

		if (isAdmin) {
			adminPanelUrlField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
					Component.translatable("bellamod.character.profile.label.admin_panel_url"));
			adminPanelUrlField.setMaxLength(256);
			addScrollableWidget(adminPanelUrlField);
			y += fieldH + groupGap + labelGap;
		}

		personalityField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.personality"));
		personalityField.setMaxLength(256);
		addScrollableWidget(personalityField);
		y += fieldH + groupGap + labelGap;

		// Appearance field - taller for longer text
		int appearanceFieldH = fieldH * 3; // 3 lines tall
		appearanceField = new MultilineEditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, appearanceFieldH,
				Component.translatable("bellamod.character.profile.label.appearance"));
		appearanceField.setMaxLength(256);
		addScrollableWidget(appearanceField);
		y += appearanceFieldH + groupGap + labelGap;

		// OOC Notes field - taller for longer text
		int oocNotesFieldH = fieldH * 3; // 3 lines tall
		oocNotesField = new MultilineEditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, oocNotesFieldH,
				Component.translatable("bellamod.character.profile.label.ooc_notes"));
		oocNotesField.setMaxLength(256);
		addScrollableWidget(oocNotesField);
		y += oocNotesFieldH + groupGap + labelGap;

		loadFromData();
		updateScrollableWidgetPositions();
	}

	private void setEditMode(boolean value) {
		this.editMode = value;
		if (!value) {
			scrollOffset = 0;
		}
		init();
	}

	private void loadFromData() {
		PlayerCharacterData data = screen.getData();
		if (data == null)
			return;

		nameField.setValue(nullToEmpty(data.getName()));
		if (lastnameField != null) {
			lastnameField.setValue(nullToEmpty(data.getLastname()));
		}
		ageField.setValue(Integer.toString(data.getAge()));
		if (looksAgeField != null) {
			looksAgeField.setValue(Integer.toString(data.getLooksAge()));
		}
		dateOfBirthField.setValue(nullToEmpty(data.getDateOfBirth()));
		if (raceButton != null) {
			String raceId = "";
			if (!data.getRace().isEmpty()) {
				RaceTemplate race = RaceTemplateManager.getInstance().get(data.getRace());
				if (race != null) {
					raceId = race.getId();
				} else {
					for (RaceTemplate r : RaceTemplateManager.getInstance().getAll()) {
						if (TextSanitizer.stripLegacyFormatting(r.getName()).equalsIgnoreCase(data.getRace())) {
							raceId = r.getId();
							break;
						}
					}
					if (raceId.isEmpty()) {
						raceId = data.getRace();
					}
				}
			}
			raceButton.setValue(raceId);
		}
		if (descriptionField != null) {
			descriptionField.setValue(nullToEmpty(data.getDescription()));
		}
		if (forumCharacterSheetUrlField != null) {
			forumCharacterSheetUrlField.setValue(nullToEmpty(data.getForumCharacterSheetUrl()));
		}
		if (adminPanelUrlField != null) {
			adminPanelUrlField.setValue(nullToEmpty(data.getAdminPanelUrl()));
		}
		personalityField.setValue(nullToEmpty(data.getPersonality()));
		appearanceField.setValue(nullToEmpty(data.getAppearance()));
		oocNotesField.setValue(nullToEmpty(data.getOocNotes()));
	}

	private int readModeScrollOffset = 0;
	private int readModeMaxScroll = 0;

	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int x = leftPos + 10;
		int y = topPos + 28; // shift content slightly down

		g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.profile.title"), x,
				topPos + 6, 0xFFFFFF, false);

		PlayerCharacterData data = screen.getData();
		if (data == null) {
			g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.loading"), x, y,
					0xAAAAAA, false);
			return;
		}

		boolean isAdmin = screen instanceof AdminPanelScreen;
		linkAreas.clear();
		raceAreas.clear();

		if (!editMode) {
			int contentAreaTop = topPos + 28;
			int contentAreaBottom = topPos + height - 10;
			int clipX1 = leftPos + 8;
			int clipX2 = leftPos + width - 8;

			int availableWidth = width - 18; // align with x=leftPos+10 and clipX2=leftPos+width-8

			// Measure total height with wrapping before clamping scroll
			int totalContentHeight = measureReadContentHeight(data, isAdmin, availableWidth);
			int viewHeight = contentAreaBottom - contentAreaTop;
			readModeMaxScroll = Math.max(0, totalContentHeight - viewHeight + 4); // small padding
			readModeScrollOffset = Math.max(0, Math.min(readModeMaxScroll, readModeScrollOffset));

			g.enableScissor(clipX1, contentAreaTop, clipX2, contentAreaBottom);

			int renderY = y - readModeScrollOffset;

			String fullName = data.getName();
			if (!data.getLastname().isEmpty()) {
				fullName += " " + data.getLastname();
			}
			renderY += renderReadGroupWrapped(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.name"), fullName, availableWidth);

			String ageText = Integer.toString(data.getAge());
			if (data.getLooksAge() > 0 && data.getLooksAge() != data.getAge()) {
				ageText += " (" + Component
						.translatable("bellamod.character.profile.looks_age_format", data.getLooksAge()).getString()
						+ ")";
			}
			renderY += renderReadGroupWrapped(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.age"), ageText, availableWidth);

			renderY += renderReadGroupWrapped(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.date_of_birth"),
					data.getDateOfBirth(), availableWidth);

			if (!data.getRace().isEmpty()) {
				int raceStartY = renderY;
				renderY += renderReadGroupWrapped(g, x, renderY,
						Component.translatable("bellamod.character.profile.label.race"),
						data.getRace(), availableWidth);
				RaceTemplate raceTemplate = findRaceTemplate(data.getRace());
				if (raceTemplate != null) {
					var font = Minecraft.getInstance().font;
					int labelHeight = font.lineHeight;
					int textStartY = raceStartY + labelHeight + 2;
					String formatted = applyFormattingCodes(data.getRace());
					String[] paragraphs = formatted.split("\n", -1);
					int textLines = 0;
					for (String para : paragraphs) {
						List<FormattedCharSequence> lines = font.split(Component.literal(para), availableWidth);
						if (lines.isEmpty()) {
							lines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
						}
						textLines += lines.size();
					}
					int textEndY = textStartY + textLines * font.lineHeight;
					// Store race area coordinates in actual rendered position (already adjusted for
					// scroll)
					raceAreas.add(new RaceArea(x, textStartY, x + availableWidth, textEndY, raceTemplate));
				}
			}
			if (!data.getDescription().isEmpty()) {
				renderY += renderReadGroupWrapped(g, x, renderY,
						Component.translatable("bellamod.character.profile.label.description"),
						data.getDescription(), availableWidth);
			}
			if (!data.getForumCharacterSheetUrl().isEmpty()) {
				renderY += renderReadGroupWrapped(g, x, renderY,
						Component.translatable("bellamod.character.profile.label.forum_character_sheet_url"),
						data.getForumCharacterSheetUrl(), availableWidth, true);
			}
			if (isAdmin && !data.getAdminPanelUrl().isEmpty()) {
				renderY += renderReadGroupWrapped(g, x, renderY,
						Component.translatable("bellamod.character.profile.label.admin_panel_url"),
						data.getAdminPanelUrl(), availableWidth, true);
			}

			renderY += renderReadGroupWrapped(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.personality"),
					data.getPersonality(), availableWidth);

			renderY += renderReadGroupWrapped(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.appearance"),
					data.getAppearance(), availableWidth);

			renderY += renderReadGroupWrapped(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.ooc_notes"),
					data.getOocNotes(), availableWidth);

			g.disableScissor();

			if (readModeMaxScroll > 0) {
				renderScrollbar(g, clipX2 - 6, contentAreaTop, contentAreaBottom, readModeScrollOffset,
						readModeMaxScroll);
			}
		} else {
			int contentAreaTop = topPos + 28;
			int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

			// Render EditBoxes with proper scissor - they need to be visible and
			// interactive
			// Scissor area should account for scrollbar on the right (8px for scrollbar +
			// 2px margin)
			g.enableScissor(leftPos + 8, contentAreaTop, leftPos + width - 10, contentAreaBottom);

			// Update widget visibility before rendering
			updateScrollableWidgetPositions();

			// Render all scrollable widgets (EditBoxes) within the scissor area
			// Widgets outside visible area are already set to invisible
			// Double-check visibility with bounds to be extra safe
			for (AbstractWidget widget : scrollableWidgets) {
				if (widget.visible) {
					int widgetY = widget.getY();
					int widgetBottom = widgetY + widget.getHeight();
					// Additional safety check: only render if widget overlaps visible area
					if (widgetBottom > contentAreaTop && widgetY < contentAreaBottom) {
						widget.render(g, mouseX, mouseY, partialTick);
					}
				}
			}

			g.disableScissor();

			// Re-enable scissor for labels
			g.enableScissor(leftPos + 8, contentAreaTop, leftPos + width - 10, contentAreaBottom);

			int labelGap = 10;
			int groupGap = 22; // Increased for better spacing in larger panel
			int fieldH = 18;

			// Start labels from the first widget's position, accounting for scroll
			// Labels are drawn ABOVE their corresponding EditBoxes (labelGap pixels above)
			int firstWidgetY = Integer.MAX_VALUE;
			for (AbstractWidget widget : scrollableWidgets) {
				Integer originalY = widgetOriginalY.get(widget);
				if (originalY != null) {
					firstWidgetY = Math.min(firstWidgetY, originalY);
				}
			}
			if (firstWidgetY == Integer.MAX_VALUE) {
				firstWidgetY = contentAreaTop + labelGap;
			}
			// Label is labelGap pixels above the EditBox
			int labelY = firstWidgetY - labelGap - scrollOffset;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.name"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.lastname"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.age"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.looks_age"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.date_of_birth"));
			labelY += fieldH + groupGap + labelGap;

			// Race label - only shown for admins in edit mode
			if (isAdmin) {
				drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.race"));
				labelY += fieldH + groupGap + labelGap;
			}

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.description"));
			labelY += (fieldH * 3) + groupGap + labelGap; // Description is 3 lines tall

			drawLabel(g, x, labelY,
					Component.translatable("bellamod.character.profile.label.forum_character_sheet_url"));
			labelY += fieldH + groupGap + labelGap;

			if (isAdmin) {
				drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.admin_panel_url"));
				labelY += fieldH + groupGap + labelGap;
			}

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.personality"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.appearance"));
			labelY += (fieldH * 3) + groupGap + labelGap; // Appearance is 3 lines tall

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.ooc_notes"));
			labelY += (fieldH * 3) + groupGap + labelGap; // OOC Notes is 3 lines tall

			g.disableScissor();

			int maxScroll = calculateMaxScroll();
			if (maxScroll > 0) {
				renderScrollbar(g, leftPos + width - 6, contentAreaTop, contentAreaBottom, scrollOffset, maxScroll);
			}
		}

		// Render race tooltips and link tooltips last so they appear on top of
		// everything
		if (!editMode) {
			boolean linkTooltipShown = false;
			// Check for link hover first (links should take priority)
			for (LinkArea area : linkAreas) {
				if (mouseX >= area.x1 && mouseX <= area.x2 && mouseY >= area.y1 && mouseY <= area.y2) {
					List<Component> tooltip = new ArrayList<>();
					tooltip.add(Component.translatable("bellamod.character.profile.link.tooltip"));
					tooltip.add(Component.literal(area.url).withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)));
					g.renderTooltip(Minecraft.getInstance().font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
					linkTooltipShown = true;
					break;
				}
			}

			// Check for race hover only if link tooltip wasn't shown
			if (!linkTooltipShown) {
				for (RaceArea area : raceAreas) {
					// RaceArea coordinates are already in rendered position (adjusted for scroll)
					// So we don't need to adjust them again
					if (mouseX >= area.x1 && mouseX <= area.x2 && mouseY >= area.y1 && mouseY <= area.y2) {
						List<Component> tooltip = buildRaceTooltip(area.race);
						g.renderTooltip(Minecraft.getInstance().font, tooltip, java.util.Optional.empty(), mouseX,
								mouseY);
						break;
					}
				}
			}
		}
	}

	private void drawLabel(GuiGraphics g, int x, int y, Component label) {
		g.drawString(Minecraft.getInstance().font, label, x, y, 0xA0A0A0, false);
	}

	@SuppressWarnings("unused")
	private void drawReadGroup(GuiGraphics g, int x, int y, Component label, String value) {
		renderReadGroupWrapped(g, x, y, label, value, width - 18);
	}

	private int renderReadGroupWrapped(GuiGraphics g, int x, int y, Component label, String value, int maxWidth) {
		return renderReadGroupWrapped(g, x, y, label, value, maxWidth, false);
	}

	private int renderReadGroupWrapped(GuiGraphics g, int x, int y, Component label, String value, int maxWidth,
			boolean forceLink) {
		var font = Minecraft.getInstance().font;
		int lineHeight = font.lineHeight;
		g.drawString(font, label, x, y, 0xA0A0A0, false);

		String formatted = applyFormattingCodes(nullToEmpty(value));
		String[] paragraphs = formatted.split("\n", -1);
		boolean link = forceLink || isLikelyUrl(value);
		int textY = y + lineHeight + 2;
		int drawnLines = 0;
		for (String para : paragraphs) {
			Component comp = link
					? Component.literal(para).withStyle(Style.EMPTY.withUnderlined(true).withColor(ChatFormatting.BLUE))
					: Component.literal(para);
			List<FormattedCharSequence> lines = font.split(comp, maxWidth);
			if (lines.isEmpty()) {
				lines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
			}
			for (FormattedCharSequence seq : lines) {
				int lineY = textY + drawnLines * lineHeight;
				int lineWidth = font.width(seq);
				int textColor = link ? 0xFF0088FF : 0xFFFFFF; // Blue for links, white for normal text

				// Render text
				g.drawString(font, seq, x, lineY, textColor, false);

				if (link) {
					// Add link icon (paper icon) - Minecraft renders items at 16x16
					int iconSize = 16;
					int iconX = x + lineWidth + 4;
					int iconY = lineY + (lineHeight - iconSize) / 2;
					ItemStack linkIcon = new ItemStack(Items.PAPER);
					g.renderItem(linkIcon, iconX, iconY);
					g.renderItemDecorations(font, linkIcon, iconX, iconY);

					// Expand link area to include icon
					linkAreas.add(
							new LinkArea(x, lineY, x + lineWidth + iconSize + 6, lineY + lineHeight, value.trim()));
				}
				drawnLines++;
			}
		}
		int usedHeight = (textY - y) + drawnLines * lineHeight + 14; // increased gap after block for better spacing
		return usedHeight;
	}

	private int measureReadContentHeight(PlayerCharacterData data, boolean isAdmin, int maxWidth) {
		int total = 0;
		int lineHeight = Minecraft.getInstance().font.lineHeight;
		total += measureGroupHeight(data.getName() + (data.getLastname().isEmpty() ? "" : " " + data.getLastname()),
				maxWidth, lineHeight);

		String ageText = Integer.toString(data.getAge());
		if (data.getLooksAge() > 0 && data.getLooksAge() != data.getAge()) {
			ageText += " (" + Component.translatable("bellamod.character.profile.looks_age_format", data.getLooksAge())
					.getString() + ")";
		}
		total += measureGroupHeight(ageText, maxWidth, lineHeight);

		total += measureGroupHeight(data.getDateOfBirth(), maxWidth, lineHeight);

		if (!data.getRace().isEmpty()) {
			total += measureGroupHeight(data.getRace(), maxWidth, lineHeight);
		}
		if (!data.getDescription().isEmpty()) {
			total += measureGroupHeight(data.getDescription(), maxWidth, lineHeight);
		}
		if (!data.getForumCharacterSheetUrl().isEmpty()) {
			total += measureGroupHeight(data.getForumCharacterSheetUrl(), maxWidth, lineHeight);
		}
		if (isAdmin && !data.getAdminPanelUrl().isEmpty()) {
			total += measureGroupHeight(data.getAdminPanelUrl(), maxWidth, lineHeight);
		}

		total += measureGroupHeight(data.getPersonality(), maxWidth, lineHeight);
		total += measureGroupHeight(data.getAppearance(), maxWidth, lineHeight);
		total += measureGroupHeight(data.getOocNotes(), maxWidth, lineHeight);

		return total;
	}

	private int measureGroupHeight(String value, int maxWidth, int lineHeight) {
		String formatted = applyFormattingCodes(nullToEmpty(value));
		String[] paragraphs = formatted.split("\n", -1);
		int linesCount = 0;
		var font = Minecraft.getInstance().font;
		for (String para : paragraphs) {
			List<FormattedCharSequence> lines = font.split(Component.literal(para), maxWidth);
			if (lines.isEmpty()) {
				lines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
			}
			linesCount += lines.size();
		}
		return lineHeight /* label */ + 2 /* gap */ + linesCount * lineHeight + 14 /* block gap */;
	}

	private String applyFormattingCodes(String text) {
		if (text == null)
			return "";
		return text.replace('&', '§');
	}

	private boolean isLikelyUrl(String value) {
		if (value == null)
			return false;
		String v = value.trim().toLowerCase();
		return v.startsWith("http://") || v.startsWith("https://");
	}

	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (editMode) {
			return false;
		}
		for (LinkArea area : linkAreas) {
			if (mouseX >= area.x1 && mouseX <= area.x2 && mouseY >= area.y1 && mouseY <= area.y2) {
				if (isLikelyUrl(area.url)) {
					try {
						Util.getPlatform().openUri(new java.net.URI(area.url));
						return true;
					} catch (Exception ignored) {
					}
				}
			}
		}
		return false;
	}

	private static class LinkArea {
		final int x1, y1, x2, y2;
		final String url;

		LinkArea(int x1, int y1, int x2, int y2, String url) {
			this.x1 = x1;
			this.y1 = y1;
			this.x2 = x2;
			this.y2 = y2;
			this.url = url;
		}
	}

	private static class RaceArea {
		final int x1, y1, x2, y2;
		final RaceTemplate race;

		RaceArea(int x1, int y1, int x2, int y2, RaceTemplate race) {
			this.x1 = x1;
			this.y1 = y1;
			this.x2 = x2;
			this.y2 = y2;
			this.race = race;
		}
	}

	private RaceTemplate findRaceTemplate(String raceValue) {
		if (raceValue == null || raceValue.isEmpty()) {
			return null;
		}
		RaceTemplateManager manager = RaceTemplateManager.getInstance();
		RaceTemplate race = manager.get(raceValue);
		if (race != null) {
			return race;
		}
		for (RaceTemplate r : manager.getAll()) {
			if (TextSanitizer.stripLegacyFormatting(r.getName()).equalsIgnoreCase(raceValue)) {
				return r;
			}
		}
		return null;
	}

	private List<Component> buildRaceTooltip(RaceTemplate race) {
		List<Component> tooltip = new ArrayList<>();
		if (race == null) {
			return tooltip;
		}

		// Race name
		tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(race.getName())));

		// Description
		if (race.getDescription() != null && !race.getDescription().isEmpty()) {
			tooltip.add(Component.literal(" "));
			String[] descLines = race.getDescription().split("\n");
			for (String line : descLines) {
				tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(line)));
			}
		}

		tooltip.add(Component.literal(" "));

		// Base stats
		tooltip.add(Component.translatable("bellamod.admin.race.create.base_stats"));
		tooltip.add(
				Component.literal("  " + Component.translatable("bellamod.admin.race.create.base_strength").getString()
						+ ": " + race.getBaseStrength()));
		tooltip.add(
				Component.literal("  " + Component.translatable("bellamod.admin.race.create.base_agility").getString()
						+ ": " + race.getBaseAgility()));
		tooltip.add(Component
				.literal("  " + Component.translatable("bellamod.admin.race.create.base_intelligence").getString()
						+ ": " + race.getBaseIntelligence()));

		// Lifespan
		tooltip.add(Component.literal(" "));
		String lifespanText;
		if (race.getAverageLifespan() == -1) {
			lifespanText = Component.translatable("bellamod.admin.race.create.average_lifespan").getString() + ": "
					+ Component.translatable("bellamod.admin.race.create.average_lifespan.infinite").getString();
		} else {
			lifespanText = Component.translatable("bellamod.admin.race.create.average_lifespan").getString() + ": "
					+ race.getAverageLifespan() + " years";
		}
		tooltip.add(Component.literal(lifespanText));

		// Height range
		String[] heightRange = race.getHeightRange();
		if (heightRange != null && heightRange.length >= 2) {
			tooltip.add(Component.literal(Component.translatable("bellamod.admin.race.create.height_min").getString()
					+ ": " + heightRange[0] + "cm, "
					+ Component.translatable("bellamod.admin.race.create.height_max").getString()
					+ ": " + heightRange[1] + "cm"));
		}

		// Specializations count
		if (!race.getSpecializations().isEmpty()) {
			tooltip.add(Component.literal(" "));
			tooltip.add(
					Component.literal(Component.translatable("bellamod.admin.race.create.specializations").getString()
							+ ": " + race.getSpecializations().size()));
		}

		// Attributes count
		if (!race.getPositiveAttributes().isEmpty() || !race.getNegativeAttributes().isEmpty()) {
			tooltip.add(Component
					.literal(Component.translatable("bellamod.admin.race.create.positive_attributes").getString()
							+ ": " + race.getPositiveAttributes().size() + ", "
							+ Component.translatable("bellamod.admin.race.create.negative_attributes").getString()
							+ ": " + race.getNegativeAttributes().size()));
		}

		return tooltip;
	}

	private void save() {
		PlayerCharacterData data = screen.getData();
		if (data == null)
			return;

		String name = nameField.getValue();
		String lastname = lastnameField != null ? lastnameField.getValue() : "";

		int age;
		try {
			age = Integer.parseInt(ageField.getValue().isBlank() ? "0" : ageField.getValue());
		} catch (NumberFormatException e) {
			age = 0;
		}

		int looksAge;
		try {
			looksAge = looksAgeField != null && !looksAgeField.getValue().isBlank()
					? Integer.parseInt(looksAgeField.getValue())
					: age;
		} catch (NumberFormatException e) {
			looksAge = age;
		}

		String dob = dateOfBirthField.getValue();
		String race = "";
		String raceId = "";
		boolean isAdmin = screen instanceof AdminPanelScreen;
		if (isAdmin && raceButton != null) {
			raceId = raceButton.getValue();
			if (raceId != null && !raceId.isEmpty()) {
				RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(raceId);
				if (raceTemplate != null) {
					race = TextSanitizer.stripLegacyFormatting(raceTemplate.getName());
				} else {
					race = raceId;
				}
			}
		} else {
			if (data != null) {
				race = data.getRace();
				raceId = data.getRaceId();
			}
		}
		String description = descriptionField != null ? descriptionField.getValue() : "";
		String forumUrl = forumCharacterSheetUrlField != null ? forumCharacterSheetUrlField.getValue() : "";
		String adminUrl = adminPanelUrlField != null ? adminPanelUrlField.getValue() : "";
		String personality = personalityField.getValue();
		String appearance = appearanceField.getValue();
		String ooc = oocNotesField.getValue();

		NetworkHandler.INSTANCE.sendToServer(new UpdateProfilePacket(
				name, lastname, age, looksAge, dob, race, raceId, description, forumUrl, adminUrl,
				personality, appearance, ooc, data.getMonthlyZlotnik(), data.getMonthlySrebrnik(),
				data.getMonthlyMiedziak()));

		setEditMode(false);
	}

	private void addWidget(AbstractWidget w) {
		widgets.add(w);
		screen.addPublicWidget(w);
	}

	private void addScrollableWidget(AbstractWidget w) {
		widgets.add(w);
		scrollableWidgets.add(w);
		widgetOriginalY.put(w, w.getY());
		screen.addPublicWidget(w);
	}

	private void clearWidgets() {
		for (AbstractWidget w : widgets) {
			screen.removePublicWidget(w);
		}
		widgets.clear();
		scrollableWidgets.clear();
		widgetOriginalY.clear();
	}

	private void updateScrollableWidgetPositions() {
		int contentAreaTop = topPos + 28;
		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

		for (AbstractWidget widget : scrollableWidgets) {
			Integer originalY = widgetOriginalY.get(widget);
			if (originalY != null) {
				int newY = originalY - scrollOffset;
				widget.setY(newY);

				// Disable widgets that are completely outside the visible area
				// Widget is visible if any part of it overlaps with the visible area
				int widgetBottom = newY + widget.getHeight();
				boolean isVisible = widgetBottom > contentAreaTop && newY < contentAreaBottom;
				widget.active = isVisible;
				widget.visible = isVisible;
			}
		}
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		int contentAreaTop = topPos + 28;
		int contentAreaBottom = topPos + height - (editMode ? BUTTON_AREA_HEIGHT : 10);

		if (mouseX >= leftPos && mouseX <= leftPos + width &&
				mouseY >= contentAreaTop && mouseY <= contentAreaBottom) {

			if (editMode) {
				int maxScroll = calculateMaxScroll();
				int newScroll = (int) (scrollOffset - delta * 5);
				scrollOffset = Math.max(0, Math.min(maxScroll, newScroll));
				updateScrollableWidgetPositions();
			} else {
				int newScroll = (int) (readModeScrollOffset - delta * 5);
				readModeScrollOffset = Math.max(0, Math.min(readModeMaxScroll, newScroll));
			}
			return true;
		}
		return false;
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

	private int calculateMaxScroll() {
		if (scrollableWidgets.isEmpty())
			return 0;

		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

		int topY = Integer.MAX_VALUE;
		int bottomY = 0;
		for (AbstractWidget widget : scrollableWidgets) {
			Integer originalY = widgetOriginalY.get(widget);
			if (originalY != null) {
				topY = Math.min(topY, originalY);
				bottomY = Math.max(bottomY, originalY + widget.getHeight());
			}
		}

		if (topY == Integer.MAX_VALUE) {
			return 0;
		}

		// Max scroll should allow the bottom widget to be scrolled up until its bottom
		// reaches contentAreaBottom
		// When scrolled by maxScroll, the bottom widget's Y becomes: bottomY -
		// maxScroll
		// We want: (bottomY - maxScroll) + widgetHeight <= contentAreaBottom
		// But actually, we want the bottom of the widget to be at contentAreaBottom
		// So: bottomY - maxScroll = contentAreaBottom - widgetHeight (for the last
		// widget)
		// Actually simpler: we want bottomY - maxScroll to be such that bottomY -
		// maxScroll + height = contentAreaBottom
		// So: maxScroll = bottomY + height - contentAreaBottom
		// But we need the actual widget height, so let's find the last widget

		AbstractWidget lastWidget = null;
		for (AbstractWidget widget : scrollableWidgets) {
			Integer originalY = widgetOriginalY.get(widget);
			if (originalY != null && originalY + widget.getHeight() == bottomY) {
				lastWidget = widget;
				break;
			}
		}

		if (lastWidget == null) {
			return 0;
		}

		// Calculate max scroll: we want to be able to scroll so the bottom of the last
		// widget reaches contentAreaBottom
		// When scrollOffset = maxScroll, the widget's Y = originalY - maxScroll
		// We want: (originalY - maxScroll) + widgetHeight = contentAreaBottom
		// So: maxScroll = originalY + widgetHeight - contentAreaBottom = bottomY -
		// contentAreaBottom
		// Allow small padding so the last textbox is fully visible
		int padding = 8;
		int calculatedMax = Math.max(0, bottomY + padding - contentAreaBottom);
		return calculatedMax;
	}

	private static String nullToEmpty(String s) {
		return s == null ? "" : s;
	}
}
