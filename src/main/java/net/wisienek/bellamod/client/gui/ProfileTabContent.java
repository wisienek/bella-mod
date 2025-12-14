package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;

import java.util.ArrayList;
import java.util.List;

public class ProfileTabContent {

	private final TabbedCharacterScreen parent;
	private final List<AbstractWidget> widgets = new ArrayList<>();

	private EditBox nameField;
	private EditBox ageField;
	private EditBox dobField;
	private EditBox personalityField;
	private EditBox appearanceField;
	private EditBox oocField;

	private Button editButton;
	private Button saveButton;
	private Button cancelButton;

	private boolean editMode = false;

	private int leftPos;
	private int topPos;

	public ProfileTabContent (TabbedCharacterScreen parent) {
		this.parent = parent;
	}

	public void init (int leftPos, int topPos, int width, int height) {
		this.leftPos = leftPos;
		this.topPos = topPos;

		int fieldX = leftPos + 10;
		int fieldWidth = width - 20;
		int y = topPos + 20;
		int spacing = 25;

		// Character Name
		nameField = new EditBox(parent.getMinecraft().font, fieldX, y, fieldWidth, 18,
		                        Component.translatable("bellamod.profile.name"));
		nameField.setMaxLength(50);
		addWidget(nameField);
		y += spacing;

		// Age
		ageField = new EditBox(parent.getMinecraft().font, fieldX, y, 60, 18,
		                       Component.translatable("bellamod.profile.age"));
		ageField.setMaxLength(3);
		addWidget(ageField);
		y += spacing;

		// Date of Birth
		dobField = new EditBox(parent.getMinecraft().font, fieldX, y, fieldWidth, 18,
		                       Component.translatable("bellamod.profile.dob"));
		dobField.setMaxLength(50);
		addWidget(dobField);
		y += spacing;

		// Personality
		personalityField = new EditBox(parent.getMinecraft().font, fieldX, y, fieldWidth, 18,
		                               Component.translatable("bellamod.profile.personality"));
		personalityField.setMaxLength(200);
		addWidget(personalityField);
		y += spacing;

		// Appearance
		appearanceField = new EditBox(parent.getMinecraft().font, fieldX, y, fieldWidth, 18,
		                              Component.translatable("bellamod.profile.appearance"));
		appearanceField.setMaxLength(200);
		addWidget(appearanceField);
		y += spacing;

		// OOC Notes
		oocField = new EditBox(parent.getMinecraft().font, fieldX, y, fieldWidth, 18,
		                       Component.translatable("bellamod.profile.ooc"));
		oocField.setMaxLength(200);
		addWidget(oocField);

		// Buttons at bottom
		int buttonY = topPos + height - 25;

		editButton = Button.builder(Component.translatable("bellamod.profile.edit"), btn -> setEditMode(true))
		                   .bounds(leftPos + 10, buttonY, 50, 20)
		                   .build();
		addWidget(editButton);

		saveButton = Button.builder(Component.translatable("bellamod.profile.save"), btn -> saveProfile())
		                   .bounds(leftPos + 65, buttonY, 50, 20)
		                   .build();
		addWidget(saveButton);

		cancelButton = Button.builder(Component.translatable("bellamod.profile.cancel"), btn -> cancelEdit())
		                     .bounds(leftPos + 120, buttonY, 50, 20)
		                     .build();
		addWidget(cancelButton);

		loadFromData();
		setEditMode(false);
	}

	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		int x = leftPos + 10;
		int y = topPos + 20;
		int spacing = 25;

		// Draw labels
		drawLabel(graphics, "bellamod.profile.name", x, y - 10);
		y += spacing;

		drawLabel(graphics, "bellamod.profile.age", x, y - 10);
		y += spacing;

		drawLabel(graphics, "bellamod.profile.dob", x, y - 10);
		y += spacing;

		drawLabel(graphics, "bellamod.profile.personality", x, y - 10);
		y += spacing;

		drawLabel(graphics, "bellamod.profile.appearance", x, y - 10);
		y += spacing;

		drawLabel(graphics, "bellamod.profile.ooc", x, y - 10);

		// Draw status message
		if ( !ClientCharacterDataCache.hasData() ) {
			graphics.drawCenteredString(parent.getMinecraft().font, Component.translatable("bellamod.loading"), leftPos + 88,
			                            topPos + 10, 0x404040);
		}
	}

	private void drawLabel (GuiGraphics graphics, String translationKey, int x, int y) {
		graphics.drawString(parent.getMinecraft().font, Component.translatable(translationKey), x, y, 0x404040);
	}

	private void setEditMode (boolean enabled) {
		editMode = enabled;

		nameField.setEditable(enabled);
		ageField.setEditable(enabled);
		dobField.setEditable(enabled);
		personalityField.setEditable(enabled);
		appearanceField.setEditable(enabled);
		oocField.setEditable(enabled);

		editButton.visible = !enabled;
		saveButton.visible = enabled;
		cancelButton.visible = enabled;
	}

	private void loadFromData () {
		PlayerCharacterData data = ClientCharacterDataCache.get();
		if ( data == null ) return;

		nameField.setValue(data.getName() != null ? data.getName() : "");
		ageField.setValue(String.valueOf(data.getAge()));
		dobField.setValue(data.getDateOfBirth() != null ? data.getDateOfBirth() : "");
		personalityField.setValue(data.getPersonality() != null ? data.getPersonality() : "");
		appearanceField.setValue(data.getAppearance() != null ? data.getAppearance() : "");
		oocField.setValue(data.getOocNotes() != null ? data.getOocNotes() : "");
	}

	private void saveProfile () {
		int age;
		try {
			age = Integer.parseInt(ageField.getValue());
		} catch ( NumberFormatException e ) {
			age = 0;
		}

		NetworkHandler.INSTANCE.sendToServer(
				new UpdateProfilePacket(nameField.getValue(), age, dobField.getValue(), personalityField.getValue(),
				                        appearanceField.getValue(), oocField.getValue()));

		setEditMode(false);

		// Visual feedback
		saveButton.setMessage(Component.translatable("bellamod.profile.saved"));
		parent.getMinecraft().execute(() -> {
			try {
				Thread.sleep(1500);
				saveButton.setMessage(Component.translatable("bellamod.profile.save"));
			} catch ( InterruptedException e ) {
				Thread.currentThread().interrupt();
			}
		});
	}

	private void cancelEdit () {
		loadFromData();
		setEditMode(false);
	}

	public void clearWidgets () {
		for ( AbstractWidget widget : widgets ) {
			parent.removeContentWidget(widget);
		}
		widgets.clear();
	}

	private void addWidget (AbstractWidget widget) {
		widgets.add(widget);
		parent.addContentWidget(widget);
	}
}