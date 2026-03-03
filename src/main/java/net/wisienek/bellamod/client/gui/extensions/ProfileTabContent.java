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
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.minecraft.client.gui.components.Button;
import net.wisienek.bellamod.client.gui.screens.AdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.client.gui.screens.PlayerViewScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.ResetCharacterDataPacket;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;
import net.wisienek.bellamod.util.ProfileFieldRenderer;
import net.wisienek.bellamod.util.RaceDetailsRenderer;
import net.wisienek.bellamod.util.RaceTooltipBuilder;
import net.wisienek.bellamod.util.TextSanitizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Profile tab content for character screen.
 * Supports both read and edit modes, with admin-specific features.
 * 
 * Refactored to use helper classes:
 * - ProfileFieldRenderer: Renders read-mode fields with wrapping
 * - RaceDetailsRenderer: Renders race stats/specializations/attributes
 * - RaceTooltipBuilder: Builds tooltips for race elements
 */
public class ProfileTabContent {

	private final TabbedCharacterScreen screen;
	private final int leftPos;
	private final int topPos;
	private final int width;
	private final int height;

	// UI state
	private final List<AbstractWidget> widgets = new ArrayList<>();
	private final List<AbstractWidget> scrollableWidgets = new ArrayList<>();
	private final Map<AbstractWidget, Integer> widgetOriginalY = new HashMap<>();
	private final Map<Component, Integer> labelOriginalY = new HashMap<>(); // Track label positions
	private boolean editMode = false;
	private int scrollOffset = 0;
	private static final int BUTTON_AREA_HEIGHT = 30;

	// Edit mode widgets
	private EditBox nameField;
	private EditBox lastnameField;
	private EditBox ageField;
	private EditBox looksAgeField;
	private EditBox dateOfBirthField;
	private CycleButton<String> raceButton;
	private final Map<String, Button> attributeButtons = new HashMap<>();
	private final Set<String> selectedAttributeIds = new HashSet<>();
	private MultilineEditBox descriptionField;
	private EditBox forumCharacterSheetUrlField;
	private EditBox adminPanelUrlField;
	private EditBox personalityField;
	private MultilineEditBox appearanceField;
	private MultilineEditBox oocNotesField;

	// Control buttons
	private IconButton editButton;
	private IconButton saveButton;
	private Button resetButton;

	// Read mode state
	private int readModeScrollOffset = 0;
	private int readModeMaxScroll = 0;
	private final List<ProfileFieldRenderer.LinkArea> linkAreas = new ArrayList<>();
	private final List<RaceArea> raceAreas = new ArrayList<>();

	// Helper classes
	private ProfileFieldRenderer fieldRenderer;
	private final RaceDetailsRenderer raceRenderer = new RaceDetailsRenderer();

	public ProfileTabContent(TabbedCharacterScreen screen, int leftPos, int topPos, int width, int height) {
		this.screen = screen;
		this.leftPos = leftPos;
		this.topPos = topPos;
		this.width = width;
		this.height = height;
	}

	public void init() {
		clearWidgets();

		boolean isAdmin = screen instanceof AdminPanelScreen;
		boolean isViewOnly = screen instanceof PlayerViewScreen;

		if (!isViewOnly) {
			int buttonSize = 20;
			int resetButtonWidth = 60;
			int buttonSpacing = 4;
			int rightMargin = 8;
			int buttonY = topPos + 6;

			int totalButtonWidth = 0;
			if (isAdmin) {
				totalButtonWidth += resetButtonWidth;
			}
			totalButtonWidth += buttonSize;
			if (editMode) {
				totalButtonWidth += buttonSize;
			}
			int spacingCount = (isAdmin ? 1 : 0) + (editMode ? 1 : 0);
			totalButtonWidth += spacingCount * buttonSpacing;

			int buttonX = leftPos + width - totalButtonWidth - rightMargin;

			if (isAdmin) {
				resetButton = Button.builder(Component.translatable("bellamod.character.profile.reset"),
						b -> resetCharacter())
						.bounds(buttonX, buttonY, resetButtonWidth, buttonSize).build();
				resetButton.setFGColor(0xFFFF5555);
				addWidget(resetButton);
				buttonX += resetButtonWidth + buttonSpacing;
			}

			ItemStack editIcon = editMode ? new ItemStack(Items.BARRIER) : new ItemStack(Items.WRITABLE_BOOK);
			Component editTooltip = Component.translatable(
					editMode ? "bellamod.character.profile.cancel" : "bellamod.character.profile.edit");
			editButton = new IconButton(buttonX, buttonY, buttonSize, buttonSize, editTooltip,
					() -> setEditMode(!editMode), editIcon);
			addWidget(editButton);

			if (editMode) {
				buttonX += buttonSize + buttonSpacing;
				ItemStack saveIcon = new ItemStack(Items.EMERALD);
				Component saveTooltip = Component.translatable("bellamod.character.profile.save");
				saveButton = new IconButton(buttonX, buttonY, buttonSize, buttonSize, saveTooltip,
						() -> save(), saveIcon);
				addWidget(saveButton);
			}
		} else {
			editMode = false;
		}

		if (editMode) {
			initEditFields();
		} else {
			fieldRenderer = new ProfileFieldRenderer(Minecraft.getInstance().font, linkAreas);
		}
	}

	private void initEditFields() {
		scrollableWidgets.clear();
		labelOriginalY.clear();
		// scrollOffset is preserved when reinitializing after attribute clicks
		// It's only reset when entering edit mode (in setEditMode)

		int x = leftPos + 10;
		int startY = topPos + 28;
		int y = startY;

		int fieldW = width - 30; // Account for scrollbar
		int fieldH = 18;
		int labelGap = 10;
		int groupGap = 22;
		boolean isAdmin = screen instanceof AdminPanelScreen;

		// Name field
		Component nameLabel = Component.translatable("bellamod.character.profile.label.name");
		labelOriginalY.put(nameLabel, y);
		nameField = createEditBox(x, y + labelGap, fieldW, fieldH,
				"bellamod.character.profile.label.name", 32);
		addScrollableWidget(nameField);
		y += fieldH + groupGap + labelGap;

		// Lastname field
		Component lastnameLabel = Component.translatable("bellamod.character.profile.label.lastname");
		labelOriginalY.put(lastnameLabel, y);
		lastnameField = createEditBox(x, y + labelGap, fieldW, fieldH,
				"bellamod.character.profile.label.lastname", 32);
		addScrollableWidget(lastnameField);
		y += fieldH + groupGap + labelGap;

		// Age field
		Component ageLabel = Component.translatable("bellamod.character.profile.label.age");
		labelOriginalY.put(ageLabel, y);
		ageField = createEditBox(x, y + labelGap, 60, fieldH,
				"bellamod.character.profile.label.age", 3);
		addScrollableWidget(ageField);
		y += fieldH + groupGap + labelGap;

		// Looks Age field
		Component looksAgeLabel = Component.translatable("bellamod.character.profile.label.looks_age");
		labelOriginalY.put(looksAgeLabel, y);
		looksAgeField = createEditBox(x, y + labelGap, 60, fieldH,
				"bellamod.character.profile.label.looks_age", 3);
		addScrollableWidget(looksAgeField);
		y += fieldH + groupGap + labelGap;

		// Date of Birth field
		Component dobLabel = Component.translatable("bellamod.character.profile.label.date_of_birth");
		labelOriginalY.put(dobLabel, y);
		dateOfBirthField = createEditBox(x, y + labelGap, fieldW, fieldH,
				"bellamod.character.profile.label.date_of_birth", 32);
		addScrollableWidget(dateOfBirthField);
		y += fieldH + groupGap + labelGap;

		// Race field (admin only)
		if (isAdmin) {
			y = initRaceField(x, y, fieldW, fieldH, labelGap, groupGap);
		}

		// Description field (multiline)
		Component descLabel = Component.translatable("bellamod.character.profile.label.description");
		labelOriginalY.put(descLabel, y);
		int descriptionFieldH = fieldH * 3;
		descriptionField = new MultilineEditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW,
				descriptionFieldH, descLabel);
		descriptionField.setMaxLength(512);
		addScrollableWidget(descriptionField);
		y += descriptionFieldH + groupGap + labelGap;

		// Forum Character Sheet URL field
		Component forumLabel = Component.translatable("bellamod.character.profile.label.forum_character_sheet_url");
		labelOriginalY.put(forumLabel, y);
		forumCharacterSheetUrlField = createEditBox(x, y + labelGap, fieldW, fieldH,
				"bellamod.character.profile.label.forum_character_sheet_url", 256);
		addScrollableWidget(forumCharacterSheetUrlField);
		y += fieldH + groupGap + labelGap;

		// Admin Panel URL field (admin only)
		if (isAdmin) {
			Component adminLabel = Component.translatable("bellamod.character.profile.label.admin_panel_url");
			labelOriginalY.put(adminLabel, y);
			adminPanelUrlField = createEditBox(x, y + labelGap, fieldW, fieldH,
					"bellamod.character.profile.label.admin_panel_url", 256);
			addScrollableWidget(adminPanelUrlField);
			y += fieldH + groupGap + labelGap;
		}

		// Personality field
		Component personalityLabel = Component.translatable("bellamod.character.profile.label.personality");
		labelOriginalY.put(personalityLabel, y);
		personalityField = createEditBox(x, y + labelGap, fieldW, fieldH,
				"bellamod.character.profile.label.personality", 256);
		addScrollableWidget(personalityField);
		y += fieldH + groupGap + labelGap;

		// Appearance field (multiline)
		Component appearanceLabel = Component.translatable("bellamod.character.profile.label.appearance");
		labelOriginalY.put(appearanceLabel, y);
		int appearanceFieldH = fieldH * 3;
		appearanceField = new MultilineEditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW,
				appearanceFieldH, appearanceLabel);
		appearanceField.setMaxLength(256);
		addScrollableWidget(appearanceField);
		y += appearanceFieldH + groupGap + labelGap;

		// OOC Notes field (multiline)
		Component oocLabel = Component.translatable("bellamod.character.profile.label.ooc_notes");
		labelOriginalY.put(oocLabel, y);
		int oocNotesFieldH = fieldH * 3;
		oocNotesField = new MultilineEditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW,
				oocNotesFieldH, oocLabel);
		oocNotesField.setMaxLength(256);
		addScrollableWidget(oocNotesField);

		loadFromData();
		updateScrollableWidgetPositions();
	}

	/**
	 * Initialize race selection field and calculate space for race details.
	 */
	private int initRaceField(int x, int y, int fieldW, int fieldH, int labelGap, int groupGap) {
		PlayerCharacterData data = screen.getData();
		RaceTemplateManager manager = RaceTemplateManager.getInstance();

		// Build race list
		List<String> availableRaceIds = new ArrayList<>();
		availableRaceIds.add("");
		for (RaceTemplate race : manager.getAll()) {
			availableRaceIds.add(race.getId());
		}

		// Determine current race ID
		String currentRaceId = data != null ? data.getRaceId() : "";
		if (currentRaceId.isEmpty() && data != null && !data.getRace().isEmpty()) {
			currentRaceId = findRaceIdFromName(data.getRace(), manager);
		}
		if (!availableRaceIds.contains(currentRaceId)) {
			currentRaceId = "";
		}

		// Create race cycle button (no label needed - race name is shown on button)
		raceButton = CycleButton.<String>builder(raceId -> formatRaceButtonLabel(raceId, manager))
				.withValues(availableRaceIds)
				.withInitialValue(currentRaceId)
				.create(x, y + labelGap, fieldW, fieldH,
						Component.translatable("bellamod.character.profile.label.race"),
						(button, raceId) -> handleRaceChange(raceId, data));
		addScrollableWidget(raceButton);
		y += fieldH + labelGap;

		// Initialize attribute selection state
		attributeButtons.clear();
		selectedAttributeIds.clear();
		if (data != null) {
			selectedAttributeIds.addAll(data.getSelectedAttributeIds());
		}

		// Calculate and reserve space for race details dynamically
		RaceTemplate currentRaceTemplate = (currentRaceId != null && !currentRaceId.isEmpty())
				? manager.get(currentRaceId)
				: null;
		if (currentRaceTemplate != null) {
			int raceDetailsHeight = calculateRaceDetailsHeightForEdit(currentRaceTemplate);
			y += raceDetailsHeight;
		}

		// Add consistent spacing after race details section
		y += groupGap + 12;

		return y;
	}

	/**
	 * Create a standard EditBox with label and max length.
	 */
	private EditBox createEditBox(int x, int y, int width, int height, String labelKey, int maxLength) {
		EditBox box = new EditBox(Minecraft.getInstance().font, x, y, width, height,
				Component.translatable(labelKey));
		box.setMaxLength(maxLength);
		return box;
	}

	/**
	 * Find race ID from race name (for backward compatibility).
	 */
	private String findRaceIdFromName(String raceName, RaceTemplateManager manager) {
		RaceTemplate race = manager.get(raceName);
		if (race != null) {
			return race.getId();
		}
		// Try to match by stripped name
		for (RaceTemplate r : manager.getAll()) {
			if (TextSanitizer.stripLegacyFormatting(r.getName()).equalsIgnoreCase(raceName)) {
				return r.getId();
			}
		}
		return "";
	}

	/**
	 * Format race button label (shows "None" or race name).
	 */
	private Component formatRaceButtonLabel(String raceId, RaceTemplateManager manager) {
		if (raceId == null || raceId.isEmpty()) {
			return Component.translatable("bellamod.admin.race.create.parent_race.none");
		}
		RaceTemplate race = manager.get(raceId);
		if (race != null) {
			return Component.literal(TextSanitizer.stripLegacyFormatting(race.getName()));
		}
		return Component.literal(raceId);
	}

	/**
	 * Handle race change in edit mode - reinitialize to adjust spacing dynamically.
	 */
	private void handleRaceChange(String raceId, PlayerCharacterData data) {
		if (data == null)
			return;

		RaceTemplateManager manager = RaceTemplateManager.getInstance();

		if (raceId == null || raceId.isEmpty()) {
			// Clear race
			data.setRaceId("");
			data.setRace("");
			data.setRaceSpecialization("");
			data.getSelectedAttributeIds().clear();
			// Update local editing state
			selectedAttributeIds.clear();
		} else {
			RaceTemplate race = manager.get(raceId);
			if (race != null) {
				// Update race ID and name
				data.setRaceId(raceId);
				data.setRace(TextSanitizer.stripLegacyFormatting(race.getName()));
				// Clear specialization and attributes
				data.setRaceSpecialization("");
				data.getSelectedAttributeIds().clear();
				// Add all negative attributes (mandatory)
				for (RaceAttribute negAttr : race.getNegativeAttributes()) {
					data.getSelectedAttributeIds().add(negAttr.getId());
				}
				// Update local editing state
				selectedAttributeIds.clear();
				selectedAttributeIds.addAll(data.getSelectedAttributeIds());
			}
		}
		// Reinitialize to recalculate spacing dynamically
		init();
	}

	/**
	 * Calculate height needed for race details in edit mode.
	 */
	private int calculateRaceDetailsHeightForEdit(RaceTemplate raceTemplate) {
		var font = Minecraft.getInstance().font;
		int height = 0;
		height += 2; // Gap after race button
		height += font.lineHeight; // Race name text
		height += 2; // Gap after race name
		height += raceRenderer.calculateRaceDetailsHeight(raceTemplate, true);
		return height;
	}

	private void setEditMode(boolean value) {
		this.editMode = value;
		if (!value) {
			scrollOffset = 0;
			readModeScrollOffset = 0;
		} else {
			// Reset scroll when entering edit mode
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
			String raceId = findRaceIdFromName(data.getRace(), RaceTemplateManager.getInstance());
			if (raceId.isEmpty() && !data.getRaceId().isEmpty()) {
				raceId = data.getRaceId();
			}
			raceButton.setValue(raceId);
		}

		selectedAttributeIds.clear();
		selectedAttributeIds.addAll(data.getSelectedAttributeIds());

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

	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int x = leftPos + 10;
		int y = topPos + 28;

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
			renderReadMode(g, mouseX, mouseY, x, y, data, isAdmin);
		} else {
			renderEditMode(g, mouseX, mouseY, partialTick, x, data, isAdmin);
		}

		// Render tooltips on top
		renderTooltips(g, mouseX, mouseY);
	}

	private void renderReadMode(GuiGraphics g, int mouseX, int mouseY, int x, int y, PlayerCharacterData data,
			boolean isAdmin) {
		int contentAreaTop = topPos + 28;
		int contentAreaBottom = topPos + height - 10;
		int clipX1 = leftPos + 8;
		int clipX2 = leftPos + width - 8;
		int availableWidth = width - 18;

		// Measure total content height before clamping scroll
		int totalContentHeight = measureReadContentHeight(data, isAdmin, availableWidth);
		int viewHeight = contentAreaBottom - contentAreaTop;
		readModeMaxScroll = Math.max(0, totalContentHeight - viewHeight + 4);
		readModeScrollOffset = Math.max(0, Math.min(readModeMaxScroll, readModeScrollOffset));

		g.enableScissor(clipX1, contentAreaTop, clipX2, contentAreaBottom);

		int renderY = y - readModeScrollOffset;

		// Name (with lastname)
		String fullName = data.getName();
		if (!data.getLastname().isEmpty()) {
			fullName += " " + data.getLastname();
		}
		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.name"), fullName, availableWidth);

		// Age (with looks age if different)
		String ageText = Integer.toString(data.getAge());
		if (data.getLooksAge() > 0 && data.getLooksAge() != data.getAge()) {
			ageText += " (" + Component
					.translatable("bellamod.character.profile.looks_age_format", data.getLooksAge()).getString() + ")";
		}
		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.age"), ageText, availableWidth);

		// Date of Birth
		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.date_of_birth"), data.getDateOfBirth(),
				availableWidth);

		// Race (with details if available)
		if (!data.getRace().isEmpty()) {
			int raceStartY = renderY;
			renderY += fieldRenderer.renderField(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.race"), data.getRace(), availableWidth);

			RaceTemplate raceTemplate = findRaceTemplate(data);
			if (raceTemplate != null) {
				// Register race area for tooltip
				registerRaceArea(x, raceStartY, availableWidth, data.getRace(), raceTemplate);

				renderY += 2;
				renderY = raceRenderer.renderRaceDetails(g, raceTemplate, data, x, renderY, contentAreaTop,
						contentAreaBottom, availableWidth, mouseX, mouseY, false);
				renderY += 12; // Extra spacing after race details
			}
		}

		// Remaining fields
		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.description"), data.getDescription(),
				availableWidth);

		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.forum_character_sheet_url"),
				data.getForumCharacterSheetUrl(), availableWidth, true);

		if (isAdmin) {
			renderY += fieldRenderer.renderField(g, x, renderY,
					Component.translatable("bellamod.character.profile.label.admin_panel_url"), data.getAdminPanelUrl(),
					availableWidth, true);
		}

		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.personality"), data.getPersonality(),
				availableWidth);

		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.appearance"), data.getAppearance(),
				availableWidth);

		renderY += fieldRenderer.renderField(g, x, renderY,
				Component.translatable("bellamod.character.profile.label.ooc_notes"), data.getOocNotes(),
				availableWidth);

		g.disableScissor();

		// Render scrollbar if needed
		if (readModeMaxScroll > 0) {
			renderScrollbar(g, clipX2 - 6, contentAreaTop, contentAreaBottom, readModeScrollOffset, readModeMaxScroll);
		}
	}

	/**
	 * Register a race name area for tooltip hover detection.
	 */
	private void registerRaceArea(int x, int raceStartY, int availableWidth, String raceName,
			RaceTemplate raceTemplate) {
		var font = Minecraft.getInstance().font;
		int labelHeight = font.lineHeight;
		int textStartY = raceStartY + labelHeight + 2;
		String formatted = TextSanitizer.applyFormattingCodes(raceName);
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
		raceAreas.add(new RaceArea(x, textStartY, x + availableWidth, textEndY, raceTemplate));
	}

	private void renderEditMode(GuiGraphics g, int mouseX, int mouseY, float partialTick, int x,
			PlayerCharacterData data, boolean isAdmin) {
		int contentAreaTop = topPos + 28;
		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

		// Render EditBoxes with scissor
		g.enableScissor(leftPos + 8, contentAreaTop, leftPos + width - 10, contentAreaBottom);
		updateScrollableWidgetPositions();

		for (AbstractWidget widget : scrollableWidgets) {
			if (widget.visible) {
				int widgetY = widget.getY();
				int widgetBottom = widgetY + widget.getHeight();
				if (widgetBottom > contentAreaTop && widgetY < contentAreaBottom) {
					widget.render(g, mouseX, mouseY, partialTick);
				}
			}
		}
		g.disableScissor();

		// Render labels
		g.enableScissor(leftPos + 8, contentAreaTop, leftPos + width - 10, contentAreaBottom);
		renderEditModeLabels(g, x, contentAreaTop);
		g.disableScissor();

		// Render race details if applicable
		if (isAdmin && raceButton != null) {
			renderEditModeRaceDetails(g, x, contentAreaTop, contentAreaBottom, data, mouseX, mouseY);
		}

		// Render scrollbar
		int maxScroll = calculateMaxScroll();
		if (maxScroll > 0) {
			renderScrollbar(g, leftPos + width - 6, contentAreaTop, contentAreaBottom, scrollOffset, maxScroll);
		}
	}

	/**
	 * Render race details in edit mode (race name +
	 * stats/specializations/attributes).
	 */
	private void renderEditModeRaceDetails(GuiGraphics g, int x, int contentAreaTop, int contentAreaBottom,
			PlayerCharacterData data, int mouseX, int mouseY) {
		String currentRaceId = raceButton.getValue();
		if (currentRaceId == null || currentRaceId.isEmpty())
			return;

		RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(currentRaceId);
		if (raceTemplate == null)
			return;

		Integer raceButtonOriginalY = widgetOriginalY.get(raceButton);
		if (raceButtonOriginalY == null)
			return;

		int raceButtonY = raceButtonOriginalY - scrollOffset;
		var font = Minecraft.getInstance().font;

		g.enableScissor(leftPos + 8, contentAreaTop, leftPos + width - 10, contentAreaBottom);

		// Render race name
		int raceNameY = raceButtonY + 18 + 2;
		if (raceNameY >= contentAreaTop - font.lineHeight && raceNameY < contentAreaBottom) {
			String raceName = TextSanitizer.stripLegacyFormatting(raceTemplate.getName());
			String formatted = TextSanitizer.applyFormattingCodes(raceName);
			g.drawString(font, formatted, x, raceNameY, 0xFFFFFF, false);
		}

		// Render race details
		int raceDetailsY = raceNameY + font.lineHeight + 2;
		raceRenderer.renderRaceDetails(g, raceTemplate, data, x, raceDetailsY, contentAreaTop, contentAreaBottom,
				width - 20, mouseX, mouseY, true);

		g.disableScissor();
	}

	/**
	 * Render labels for edit mode - fixed to use stored positions.
	 */
	private void renderEditModeLabels(GuiGraphics g, int x, int contentAreaTop) {
		var font = Minecraft.getInstance().font;
		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

		// Render each label at its calculated position adjusted for scroll
		for (Map.Entry<Component, Integer> entry : labelOriginalY.entrySet()) {
			Component label = entry.getKey();
			int originalY = entry.getValue();
			int labelY = originalY - scrollOffset;

			// Only render if visible
			if (labelY + font.lineHeight > contentAreaTop && labelY < contentAreaBottom) {
				drawLabel(g, x, labelY, label);
			}
		}
	}

	private void drawLabel(GuiGraphics g, int x, int y, Component label) {
		g.drawString(Minecraft.getInstance().font, label, x, y, 0xA0A0A0, false);
	}

	/**
	 * Render all tooltips (race, specialization, attribute, link).
	 */
	private void renderTooltips(GuiGraphics g, int mouseX, int mouseY) {
		var font = Minecraft.getInstance().font;

		// Race element tooltips (work in both modes)
		RaceSpecialization hoveredSpec = raceRenderer.getHoveredSpecialization();
		RaceAttribute hoveredAttr = raceRenderer.getHoveredAttribute();

		if (hoveredSpec != null) {
			List<Component> tooltip = RaceTooltipBuilder.buildSpecializationTooltip(hoveredSpec);
			g.renderTooltip(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
			return;
		}

		if (hoveredAttr != null) {
			List<Component> tooltip = RaceTooltipBuilder.buildAttributeTooltip(hoveredAttr);
			g.renderTooltip(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
			return;
		}

		// Link and race name tooltips (read mode only)
		if (!editMode) {
			// Link tooltips
			for (ProfileFieldRenderer.LinkArea area : linkAreas) {
				if (mouseX >= area.x1 && mouseX <= area.x2 && mouseY >= area.y1 && mouseY <= area.y2) {
					List<Component> tooltip = new ArrayList<>();
					tooltip.add(Component.translatable("bellamod.character.profile.link.tooltip"));
					tooltip.add(Component.literal(area.url)
							.withStyle(Style.EMPTY.withColor(net.minecraft.ChatFormatting.GRAY)));
					g.renderTooltip(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
					return;
				}
			}

			// Race name tooltips
			PlayerCharacterData data = screen.getData();
			for (RaceArea area : raceAreas) {
				if (mouseX >= area.x1 && mouseX <= area.x2 && mouseY >= area.y1 && mouseY <= area.y2) {
					List<Component> tooltip = RaceTooltipBuilder.buildRaceTooltip(area.race, data);
					g.renderTooltip(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
					return;
				}
			}
		}
	}

	/**
	 * Measure total content height for read mode (used for scrolling).
	 */
	private int measureReadContentHeight(PlayerCharacterData data, boolean isAdmin, int maxWidth) {
		int total = 0;

		// Name
		String fullName = data.getName() + (data.getLastname().isEmpty() ? "" : " " + data.getLastname());
		total += fieldRenderer.measureFieldHeight(fullName, maxWidth);

		// Age
		String ageText = Integer.toString(data.getAge());
		if (data.getLooksAge() > 0 && data.getLooksAge() != data.getAge()) {
			ageText += " (" + Component.translatable("bellamod.character.profile.looks_age_format", data.getLooksAge())
					.getString() + ")";
		}
		total += fieldRenderer.measureFieldHeight(ageText, maxWidth);

		// Date of Birth
		total += fieldRenderer.measureFieldHeight(data.getDateOfBirth(), maxWidth);

		// Race (with details if available)
		if (!data.getRace().isEmpty()) {
			total += fieldRenderer.measureFieldHeight(data.getRace(), maxWidth);
			RaceTemplate raceTemplate = findRaceTemplate(data);
			if (raceTemplate != null) {
				total += 2; // Spacing
				total += raceRenderer.calculateRaceDetailsHeight(raceTemplate, false);
				total += 12; // Extra spacing
			}
		}

		// Remaining fields
		total += fieldRenderer.measureFieldHeight(data.getDescription(), maxWidth);
		total += fieldRenderer.measureFieldHeight(data.getForumCharacterSheetUrl(), maxWidth);
		if (isAdmin) {
			total += fieldRenderer.measureFieldHeight(data.getAdminPanelUrl(), maxWidth);
		}
		total += fieldRenderer.measureFieldHeight(data.getPersonality(), maxWidth);
		total += fieldRenderer.measureFieldHeight(data.getAppearance(), maxWidth);
		total += fieldRenderer.measureFieldHeight(data.getOocNotes(), maxWidth);

		return total;
	}

	/**
	 * Find race template from player data (tries ID first, then name).
	 */
	private RaceTemplate findRaceTemplate(PlayerCharacterData data) {
		if (data == null)
			return null;

		RaceTemplateManager manager = RaceTemplateManager.getInstance();

		// Try by ID first
		if (!data.getRaceId().isEmpty()) {
			RaceTemplate race = manager.get(data.getRaceId());
			if (race != null)
				return race;
		}

		// Fallback to name matching
		if (!data.getRace().isEmpty()) {
			RaceTemplate race = manager.get(data.getRace());
			if (race != null)
				return race;

			// Try stripped name comparison
			for (RaceTemplate r : manager.getAll()) {
				if (TextSanitizer.stripLegacyFormatting(r.getName()).equalsIgnoreCase(data.getRace())) {
					return r;
				}
			}
		}

		return null;
	}

	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (editMode && button == 0) {
			return handleEditModeClick(mouseX, mouseY);
		}

		if (!editMode) {
			return handleReadModeClick(mouseX, mouseY);
		}

		return false;
	}

	/**
	 * Handle mouse clicks in edit mode (for race specializations/attributes).
	 */
	private boolean handleEditModeClick(double mouseX, double mouseY) {
		boolean isAdmin = screen instanceof AdminPanelScreen;
		if (!isAdmin || raceButton == null)
			return false;

		String currentRaceId = raceButton.getValue();
		if (currentRaceId == null || currentRaceId.isEmpty())
			return false;

		RaceTemplate raceTemplate = RaceTemplateManager.getInstance().get(currentRaceId);
		if (raceTemplate == null)
			return false;

		PlayerCharacterData data = screen.getData();
		if (data == null)
			return false;

		int contentAreaTop = topPos + 28;
		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

		Integer raceButtonOriginalY = widgetOriginalY.get(raceButton);
		if (raceButtonOriginalY == null)
			return false;

		int raceButtonY = raceButtonOriginalY - scrollOffset;
		var font = Minecraft.getInstance().font;

		int raceNameY = raceButtonY + 18 + 2;
		int raceDetailsY = raceNameY + font.lineHeight + 2;
		int x = leftPos + 10;
		int y = raceDetailsY;

		// Check if click is in content area
		if (mouseX < x || mouseX >= x + width - 20 ||
				mouseY < contentAreaTop || mouseY >= contentAreaBottom) {
			return false;
		}

		// Skip base stats
		y += 2; // Spacing
		y += 12; // "Base Stats" label
		y += 20; // Stats line

		// Check specializations
		List<RaceSpecialization> specs = raceTemplate.getSpecializations();
		if (!specs.isEmpty()) {
			y += 12; // Skip label
			for (RaceSpecialization spec : specs) {
				if (mouseY >= y && mouseY < y + 14) {
					String currentSpecId = data.getRaceSpecialization();
					if (spec.getId().equals(currentSpecId)) {
						data.setRaceSpecialization("");
					} else {
						data.setRaceSpecialization(spec.getId());
					}
					// Preserve scroll position when reinitializing
					int savedScroll = scrollOffset;
					init();
					scrollOffset = savedScroll;
					updateScrollableWidgetPositions();
					return true;
				}
				y += 14;
			}
		}

		// Check positive attributes
		List<RaceAttribute> posAttrs = raceTemplate.getPositiveAttributes();
		if (!posAttrs.isEmpty()) {
			y += 5; // Spacing
			y += 12; // Skip label
			for (RaceAttribute attr : posAttrs) {
				if (mouseY >= y && mouseY < y + 14) {
					if (selectedAttributeIds.contains(attr.getId())) {
						selectedAttributeIds.remove(attr.getId());
					} else {
						selectedAttributeIds.add(attr.getId());
					}
					// Update data for stats calculation (PUs are now directly tracked, so this is
					// safe)
					data.setSelectedAttributeIds(new ArrayList<>(selectedAttributeIds));
					// Preserve scroll position when reinitializing
					int savedScroll = scrollOffset;
					init();
					scrollOffset = savedScroll;
					updateScrollableWidgetPositions();
					return true;
				}
				y += 14;
			}
		}

		return false;
	}

	/**
	 * Handle mouse clicks in read mode (for links).
	 */
	private boolean handleReadModeClick(double mouseX, double mouseY) {
		for (ProfileFieldRenderer.LinkArea area : linkAreas) {
			if (mouseX >= area.x1 && mouseX <= area.x2 && mouseY >= area.y1 && mouseY <= area.y2) {
				if (TextSanitizer.isLikelyUrl(area.url)) {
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
		String raceSpecialization = "";
		List<String> selectedAttributeIdsList = new ArrayList<>();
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

			if (data != null) {
				raceSpecialization = data.getRaceSpecialization();
			}

			selectedAttributeIdsList.addAll(selectedAttributeIds);
		} else {
			if (data != null) {
				race = data.getRace();
				raceId = data.getRaceId();
				raceSpecialization = data.getRaceSpecialization();
				selectedAttributeIdsList.addAll(data.getSelectedAttributeIds());
			}
		}

		String description = descriptionField != null ? descriptionField.getValue() : "";
		String forumUrl = forumCharacterSheetUrlField != null ? forumCharacterSheetUrlField.getValue() : "";
		String adminUrl = adminPanelUrlField != null ? adminPanelUrlField.getValue() : "";
		String personality = personalityField.getValue();
		String appearance = appearanceField.getValue();
		String ooc = oocNotesField.getValue();

		NetworkHandler.INSTANCE.sendToServer(new UpdateProfilePacket(
				name, lastname, age, looksAge, dob, race, raceId, raceSpecialization, selectedAttributeIdsList,
				description, forumUrl, adminUrl, personality, appearance, ooc,
				data.getMonthlyZlotnik(), data.getMonthlySrebrnik(), data.getMonthlyMiedziak()));

		setEditMode(false);
	}

	private void resetCharacter() {
		NetworkHandler.sendToServer(new ResetCharacterDataPacket());
		Minecraft.getInstance().setScreen(new CharacterCreatorScreen());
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

		if (topY == Integer.MAX_VALUE)
			return 0;

		int padding = 8;
		return Math.max(0, bottomY + padding - contentAreaBottom);
	}

	private void updateScrollableWidgetPositions() {
		int contentAreaTop = topPos + 28;
		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

		for (AbstractWidget widget : scrollableWidgets) {
			Integer originalY = widgetOriginalY.get(widget);
			if (originalY != null) {
				int newY = originalY - scrollOffset;
				widget.setY(newY);

				int widgetBottom = newY + widget.getHeight();
				boolean isVisible = widgetBottom > contentAreaTop && newY < contentAreaBottom;
				widget.active = isVisible;
				widget.visible = isVisible;
			}
		}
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
		labelOriginalY.clear();
	}

	private static String nullToEmpty(String s) {
		return s == null ? "" : s;
	}

	/**
	 * Represents a clickable race name area in read mode.
	 */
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
}