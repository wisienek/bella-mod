package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;

import java.util.ArrayList;
import java.util.List;

public class ProfileTabContent {

	private final TabbedCharacterScreen screen;
	private final int leftPos;
	private final int topPos;
	private final int width;
	private final int height;

	private final List<AbstractWidget> widgets = new ArrayList<>();
	private final List<AbstractWidget> scrollableWidgets = new ArrayList<>();
	private final java.util.Map<AbstractWidget, Integer> widgetOriginalY = new java.util.HashMap<>();

	private boolean editMode = false;
	private int scrollOffset = 0;
	private static final int BUTTON_AREA_HEIGHT = 30;

	private EditBox nameField;
	private EditBox ageField;
	private EditBox dateOfBirthField;
	private EditBox personalityField;
	private EditBox appearanceField;
	private EditBox oocNotesField;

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
		int buttonX = leftPos + width - (editMode ? buttonSize * 2 + 4 : buttonSize) - 8;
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

		if (editMode)
			initEditFields();
	}

	private void initEditFields() {
		scrollableWidgets.clear();
		scrollOffset = 0;

		int x = leftPos + 10;
		int startY = topPos + 24;
		int y = startY;

		int fieldW = width - 20;
		int fieldH = 18;
		int labelGap = 10;
		int groupGap = 16;

		nameField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.name"));
		nameField.setMaxLength(32);
		addScrollableWidget(nameField);
		y += fieldH + groupGap + labelGap;

		ageField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, 60, fieldH,
				Component.translatable("bellamod.character.profile.label.age"));
		ageField.setMaxLength(3);
		addScrollableWidget(ageField);
		y += fieldH + groupGap + labelGap;

		dateOfBirthField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.date_of_birth"));
		dateOfBirthField.setMaxLength(32);
		addScrollableWidget(dateOfBirthField);
		y += fieldH + groupGap + labelGap;

		personalityField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.personality"));
		personalityField.setMaxLength(256);
		addScrollableWidget(personalityField);
		y += fieldH + groupGap + labelGap;

		appearanceField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.appearance"));
		appearanceField.setMaxLength(256);
		addScrollableWidget(appearanceField);
		y += fieldH + groupGap + labelGap;

		oocNotesField = new EditBox(Minecraft.getInstance().font, x, y + labelGap, fieldW, fieldH,
				Component.translatable("bellamod.character.profile.label.ooc_notes"));
		oocNotesField.setMaxLength(256);
		addScrollableWidget(oocNotesField);

		loadFromData();
		updateScrollableWidgetPositions();
	}

	private void setEditMode(boolean value) {
		this.editMode = value;
		init();
	}

	private void loadFromData() {
		PlayerCharacterData data = screen.getData();
		if (data == null)
			return;

		nameField.setValue(nullToEmpty(data.getName()));
		ageField.setValue(Integer.toString(data.getAge()));
		dateOfBirthField.setValue(nullToEmpty(data.getDateOfBirth()));
		personalityField.setValue(nullToEmpty(data.getPersonality()));
		appearanceField.setValue(nullToEmpty(data.getAppearance()));
		oocNotesField.setValue(nullToEmpty(data.getOocNotes()));
	}

	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int x = leftPos + 10;
		int y = topPos + 24;

		g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.profile.title"), x,
				topPos + 6, 0xFFFFFF, false);

		PlayerCharacterData data = screen.getData();
		if (data == null) {
			g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.loading"), x, y,
					0xAAAAAA, false);
			return;
		}

		if (!editMode) {
			drawReadGroup(g, x, y, Component.translatable("bellamod.character.profile.label.name"), data.getName());
			y += 26;
			drawReadGroup(g, x, y, Component.translatable("bellamod.character.profile.label.age"),
					Integer.toString(data.getAge()));
			y += 26;
			drawReadGroup(g, x, y, Component.translatable("bellamod.character.profile.label.date_of_birth"),
					data.getDateOfBirth());
			y += 26;
			drawReadGroup(g, x, y, Component.translatable("bellamod.character.profile.label.personality"),
					data.getPersonality());
			y += 26;
			drawReadGroup(g, x, y, Component.translatable("bellamod.character.profile.label.appearance"),
					data.getAppearance());
			y += 26;
			drawReadGroup(g, x, y, Component.translatable("bellamod.character.profile.label.ooc_notes"),
					data.getOocNotes());
		} else {
			int contentAreaTop = topPos + 24;
			int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

			g.enableScissor(leftPos + 8, contentAreaTop, leftPos + width - 8, contentAreaBottom);

			int labelGap = 10;
			int groupGap = 16;
			int fieldH = 18;

			int labelY = y - scrollOffset;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.name"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.age"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.date_of_birth"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.personality"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.appearance"));
			labelY += fieldH + groupGap + labelGap;

			drawLabel(g, x, labelY, Component.translatable("bellamod.character.profile.label.ooc_notes"));

			g.disableScissor();
		}
	}

	private void drawLabel(GuiGraphics g, int x, int y, Component label) {
		g.drawString(Minecraft.getInstance().font, label, x, y, 0xA0A0A0, false);
	}

	private void drawReadGroup(GuiGraphics g, int x, int y, Component label, String value) {
		drawLabel(g, x, y, label);
		g.drawString(Minecraft.getInstance().font, Component.literal(nullToEmpty(value)), x, y + 10, 0xFFFFFF, false);
	}

	private void save() {
		PlayerCharacterData data = screen.getData();
		if (data == null)
			return;

		String name = nameField.getValue();

		int age;
		try {
			age = Integer.parseInt(ageField.getValue().isBlank() ? "0" : ageField.getValue());
		} catch (NumberFormatException e) {
			age = 0;
		}

		String dob = dateOfBirthField.getValue();
		String personality = personalityField.getValue();
		String appearance = appearanceField.getValue();
		String ooc = oocNotesField.getValue();

		NetworkHandler.INSTANCE.sendToServer(new UpdateProfilePacket(name, age, dob, personality, appearance, ooc));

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
		for (AbstractWidget widget : scrollableWidgets) {
			Integer originalY = widgetOriginalY.get(widget);
			if (originalY != null) {
				widget.setY(originalY - scrollOffset);
			}
		}
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		if (!editMode)
			return false;

		int contentAreaTop = topPos + 24;
		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;

		if (mouseX >= leftPos && mouseX <= leftPos + width &&
				mouseY >= contentAreaTop && mouseY <= contentAreaBottom) {

			int maxScroll = calculateMaxScroll();
			int newScroll = (int) (scrollOffset - delta * 5);
			scrollOffset = Math.max(0, Math.min(maxScroll, newScroll));
			updateScrollableWidgetPositions();
			return true;
		}
		return false;
	}

	private int calculateMaxScroll() {
		if (scrollableWidgets.isEmpty())
			return 0;

		int bottomY = 0;
		for (AbstractWidget widget : scrollableWidgets) {
			Integer originalY = widgetOriginalY.get(widget);
			if (originalY != null) {
				bottomY = Math.max(bottomY, originalY + widget.getHeight());
			}
		}

		int contentAreaTop = topPos + 24;
		int contentAreaBottom = topPos + height - BUTTON_AREA_HEIGHT;
		int contentAreaHeight = contentAreaBottom - contentAreaTop;

		int totalContentHeight = bottomY - contentAreaTop;
		return Math.max(0, totalContentHeight - contentAreaHeight);
	}

	private static String nullToEmpty(String s) {
		return s == null ? "" : s;
	}
}
