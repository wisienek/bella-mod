package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.UpdateProfilePacket;

public class ProfileTab {

	private final CharacterScreen parent;
	private final int width;
	private final int height;

	private EditBox nameField;
	private EditBox ageField;
	private EditBox dobField;
	private EditBox personalityField;
	private EditBox appearanceField;
	private EditBox oocField;

	private Button saveButton;

	public ProfileTab (CharacterScreen parent, int width, int height) {
		this.parent = parent;
		this.width = width;
		this.height = height;
	}

	public void init () {
		PlayerCharacterData data = parent.getData();
		if ( data == null ) return;

		int leftX = width / 2 - 150;
		int startY = 60;
		int fieldWidth = 300;
		int spacing = 30;

		// Character Name
		nameField = new EditBox(parent.getMinecraft().font, leftX, startY, fieldWidth, 20,
		                        Component.literal("Character Name"));
		nameField.setMaxLength(50);
		nameField.setValue(data.getCharacterName());
		parent.addWidget(nameField);

		// Age
		ageField = new EditBox(parent.getMinecraft().font, leftX, startY + spacing, fieldWidth, 20,
		                       Component.literal("Age"));
		ageField.setMaxLength(3);
		ageField.setValue(String.valueOf(data.getAge()));
		parent.addWidget(ageField);

		// Date of Birth
		dobField = new EditBox(parent.getMinecraft().font, leftX, startY + spacing * 2, fieldWidth, 20,
		                       Component.literal("Date of Birth"));
		dobField.setMaxLength(50);
		dobField.setValue(data.getDateOfBirth());
		parent.addWidget(dobField);

		// Personality
		personalityField = new EditBox(parent.getMinecraft().font, leftX, startY + spacing * 3, fieldWidth, 20,
		                               Component.literal("Personality"));
		personalityField.setMaxLength(200);
		personalityField.setValue(data.getPersonality());
		parent.addWidget(personalityField);

		// Appearance
		appearanceField = new EditBox(parent.getMinecraft().font, leftX, startY + spacing * 4, fieldWidth, 20,
		                              Component.literal("Appearance"));
		appearanceField.setMaxLength(200);
		appearanceField.setValue(data.getAppearance());
		parent.addWidget(appearanceField);

		// OOC Notes
		oocField = new EditBox(parent.getMinecraft().font, leftX, startY + spacing * 5, fieldWidth, 20,
		                       Component.literal("OOC Notes"));
		oocField.setMaxLength(200);
		oocField.setValue(data.getOocNotes());
		parent.addWidget(oocField);

		// Save Button
		saveButton = Button.builder(Component.literal("Save Profile"), button -> saveProfile())
		                   .bounds(width / 2 - 75, startY + spacing * 6 + 10, 150, 20)
		                   .build();
		parent.addWidget(saveButton);
	}

	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		int leftX = width / 2 - 150;
		int startY = 60;
		int spacing = 30;

		// Labels
		graphics.drawString(parent.getMinecraft().font, "Character Name:", leftX, startY - 12, 0xFFFFFF);
		graphics.drawString(parent.getMinecraft().font, "Age:", leftX, startY + spacing - 12, 0xFFFFFF);
		graphics.drawString(parent.getMinecraft().font, "Date of Birth:", leftX, startY + spacing * 2 - 12, 0xFFFFFF);
		graphics.drawString(parent.getMinecraft().font, "Personality:", leftX, startY + spacing * 3 - 12, 0xFFFFFF);
		graphics.drawString(parent.getMinecraft().font, "Appearance:", leftX, startY + spacing * 4 - 12, 0xFFFFFF);
		graphics.drawString(parent.getMinecraft().font, "OOC Notes:", leftX, startY + spacing * 5 - 12, 0xFFFFFF);
	}

	private void saveProfile () {
		try {
			int age = Integer.parseInt(ageField.getValue());

			NetworkHandler.INSTANCE.sendToServer(
					new UpdateProfilePacket(nameField.getValue(), age, dobField.getValue(), personalityField.getValue(),
					                        appearanceField.getValue(), oocField.getValue()));

			// Visual feedback
			saveButton.setMessage(Component.literal("Saved!"));
			parent.getMinecraft().execute(() -> {
				try {
					Thread.sleep(1000);
					saveButton.setMessage(Component.literal("Save Profile"));
				} catch ( InterruptedException e ) {
					Thread.currentThread().interrupt();
				}
			});

		} catch ( NumberFormatException e ) {
			// Invalid age
			ageField.setValue("0");
		}
	}
}