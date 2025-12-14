package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;

import java.util.ArrayList;
import java.util.List;

public class ProfileTab implements Tab {

	private static final int LABEL_GAP = 9;
	private static final int GROUP_GAP = 14;
	private static final int FIELD_HEIGHT = 18;

	private final CharacterScreen parent;
	private final List<AbstractWidget> widgets = new ArrayList<>();

	private EditBox nameField;
	private EditBox ageField;
	private EditBox genderField;
	private EditBox originField;
	private EditBox backgroundField;

	private Button editButton;
	private Button saveButton;
	private Button cancelButton;

	private boolean editMode = false;

	private int x;
	private int yStart;

	public ProfileTab (CharacterScreen parent) {
		this.parent = parent;
	}

	@Override
	public void init (int leftPos, int topPos, int width, int height) {
		x = leftPos + 14;
		yStart = topPos + 28;

		int y = yStart;

		nameField = new EditBox(font(), x, 0, 160, FIELD_HEIGHT, Component.empty());
		y = addGroup(nameField, y);

		ageField = new EditBox(font(), x, 0, 60, FIELD_HEIGHT, Component.empty());
		y = addGroup(ageField, y);

		genderField = new EditBox(font(), x, 0, 160, FIELD_HEIGHT, Component.empty());
		y = addGroup(genderField, y);

		originField = new EditBox(font(), x, 0, 160, FIELD_HEIGHT, Component.empty());
		y = addGroup(originField, y);

		backgroundField = new EditBox(font(), x, 0, 200, FIELD_HEIGHT, Component.empty());
		addGroup(backgroundField, y);

		int buttonY = topPos + height - 28;

		editButton = Button.builder(Component.translatable("bellamod.character.profile.edit"), b -> setEditMode(true))
		                   .bounds(x, buttonY, 80, 20)
		                   .build();

		saveButton = Button.builder(Component.translatable("bellamod.character.profile.save"), b -> saveProfile())
		                   .bounds(x + 90, buttonY, 80, 20)
		                   .build();

		cancelButton = Button.builder(Component.translatable("bellamod.character.profile.cancel"), b -> cancelEdit())
		                     .bounds(x + 180, buttonY, 80, 20)
		                     .build();

		add(editButton);
		add(saveButton);
		add(cancelButton);

		loadFromData();
		setEditMode(false);
	}

	private int addGroup (EditBox field, int y) {
		field.setY(y + LABEL_GAP);
		add(field);
		return y + LABEL_GAP + FIELD_HEIGHT + GROUP_GAP;
	}

	@Override
	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		int y = yStart;

		y = drawLabel(graphics, "name", y);
		y = drawLabel(graphics, "age", y);
		y = drawLabel(graphics, "gender", y);
		y = drawLabel(graphics, "origin", y);
		drawLabel(graphics, "background", y);
	}

	private int drawLabel (GuiGraphics graphics, String key, int y) {
		graphics.drawString(font(), Component.translatable("bellamod.character.profile.label." + key), x, y, 0xA0A0A0);
		return y + LABEL_GAP + FIELD_HEIGHT + GROUP_GAP;
	}

	private void setEditMode (boolean enabled) {
		editMode = enabled;

		nameField.setEditable(enabled);
		ageField.setEditable(enabled);
		genderField.setEditable(enabled);
		originField.setEditable(enabled);
		backgroundField.setEditable(enabled);

		editButton.visible = !enabled;
		saveButton.visible = enabled;
		cancelButton.visible = enabled;
	}

	private void cancelEdit () {
		loadFromData();
		setEditMode(false);
	}

	private void loadFromData () {
		PlayerCharacterData data = parent.getData();
		if ( data == null ) return;

		nameField.setValue(data.getName());
		ageField.setValue(Integer.toString(data.getAge()));
		genderField.setValue(data.getPersonality());
		originField.setValue(data.getAppearance());
		backgroundField.setValue(data.getOocNotes());
	}

	private void saveProfile () {
		PlayerCharacterData data = parent.getData();
		if ( data == null ) return;

		int age;
		try {
			age = Integer.parseInt(ageField.getValue());
		} catch ( NumberFormatException e ) {
			age = 0;
		}

		NetworkHandler.INSTANCE.sendToServer(
				new UpdateProfilePacket(nameField.getValue(), age, "", genderField.getValue(), originField.getValue(),
				                        backgroundField.getValue()));

		setEditMode(false);
	}

	@Override
	public void clearWidgets () {
		for ( AbstractWidget w : widgets ) {
			parent.removeTabWidget(w);
		}
		widgets.clear();
	}

	private void add (AbstractWidget widget) {
		widgets.add(widget);
		parent.addTabWidget(widget);
	}

	private net.minecraft.client.gui.Font font () {
		return parent.getMinecraft().font;
	}
}
