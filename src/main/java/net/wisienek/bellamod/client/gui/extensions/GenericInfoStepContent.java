package net.wisienek.bellamod.client.gui.extensions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class GenericInfoStepContent {
    private final CharacterCreatorScreen screen;
    private final int leftPos;
    private final int topPos;
    private final int panelWidth;
    private final int panelHeight;

    private EditBox nameField;
    private EditBox lastnameField;
    private EditBox ageField;
    private EditBox looksAgeField;
    private EditBox dateOfBirthField;
    private EditBox forumCharacterSheetUrlField;
    private MultilineEditBox descriptionField;
    private EditBox personalityField;
    private MultilineEditBox appearanceField;
    private MultilineEditBox oocNotesField;

    private final List<FieldArea> fieldAreas = new ArrayList<>();
    private int scrollOffset = 0;
    private Button nextButton;

    // Cache references
    private final Consumer<String> nameCache;
    private final Consumer<String> lastnameCache;
    private final Consumer<String> ageCache;
    private final Consumer<String> looksAgeCache;
    private final Consumer<String> dateOfBirthCache;
    private final Consumer<String> forumUrlCache;
    private final Consumer<String> descriptionCache;
    private final Consumer<String> personalityCache;
    private final Consumer<String> appearanceCache;
    private final Consumer<String> oocNotesCache;

    // Getters for cached values
    private final Supplier<String> nameGetter;
    private final Supplier<String> lastnameGetter;
    private final Supplier<String> ageGetter;
    private final Supplier<String> looksAgeGetter;
    private final Supplier<String> dateOfBirthGetter;
    private final Supplier<String> forumUrlGetter;
    private final Supplier<String> descriptionGetter;
    private final Supplier<String> personalityGetter;
    private final Supplier<String> appearanceGetter;
    private final Supplier<String> oocNotesGetter;

    private final Runnable nextStepCallback;

    public GenericInfoStepContent(CharacterCreatorScreen screen, int leftPos, int topPos, int panelWidth,
            int panelHeight,
            Consumer<String> nameCache, Consumer<String> lastnameCache, Consumer<String> ageCache,
            Consumer<String> looksAgeCache, Consumer<String> dateOfBirthCache, Consumer<String> forumUrlCache,
            Consumer<String> descriptionCache, Consumer<String> personalityCache, Consumer<String> appearanceCache,
            Consumer<String> oocNotesCache,
            Supplier<String> nameGetter, Supplier<String> lastnameGetter,
            Supplier<String> ageGetter, Supplier<String> looksAgeGetter,
            Supplier<String> dateOfBirthGetter, Supplier<String> forumUrlGetter,
            Supplier<String> descriptionGetter, Supplier<String> personalityGetter,
            Supplier<String> appearanceGetter, Supplier<String> oocNotesGetter,
            Runnable nextStepCallback) {
        this.screen = screen;
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
        this.nameCache = nameCache;
        this.lastnameCache = lastnameCache;
        this.ageCache = ageCache;
        this.looksAgeCache = looksAgeCache;
        this.dateOfBirthCache = dateOfBirthCache;
        this.forumUrlCache = forumUrlCache;
        this.descriptionCache = descriptionCache;
        this.personalityCache = personalityCache;
        this.appearanceCache = appearanceCache;
        this.oocNotesCache = oocNotesCache;
        this.nameGetter = nameGetter;
        this.lastnameGetter = lastnameGetter;
        this.ageGetter = ageGetter;
        this.looksAgeGetter = looksAgeGetter;
        this.dateOfBirthGetter = dateOfBirthGetter;
        this.forumUrlGetter = forumUrlGetter;
        this.descriptionGetter = descriptionGetter;
        this.personalityGetter = personalityGetter;
        this.appearanceGetter = appearanceGetter;
        this.oocNotesGetter = oocNotesGetter;
        this.nextStepCallback = nextStepCallback;
    }

    public void init() {
        fieldAreas.clear();
        scrollOffset = 0;

        final int FIELD_HEIGHT = 18;
        final int LABEL_HEIGHT = 10;
        final int LABEL_GAP = 2;
        final int ROW_SPACING = FIELD_HEIGHT + LABEL_GAP + LABEL_HEIGHT + 6;

        var font = Minecraft.getInstance().font;
        int x = leftPos + 20;
        int infoY = topPos + 35;
        String descText = Component.translatable("bellamod.character.creation.generic_info.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        for (@SuppressWarnings("unused")
        FormattedCharSequence line : descLines) {
            infoY += font.lineHeight + 2;
        }
        int scrollAreaTop = infoY + 20;
        int currentY = scrollAreaTop;
        int fieldWidth = panelWidth - 40;
        int halfFieldWidth = (fieldWidth - 10) / 2;

        nameField = new EditBox(font, x, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.name"));
        nameField.setMaxLength(64);
        nameField.setValue(nameGetter.get());
        nameField.setResponder(v -> nameCache.accept(v));
        screen.addPublicWidget(nameField);
        fieldAreas.add(new FieldArea(x, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.name.tooltip")));

        lastnameField = new EditBox(font, x + halfFieldWidth + 10, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.lastname"));
        lastnameField.setMaxLength(64);
        lastnameField.setValue(lastnameGetter.get());
        lastnameField.setResponder(v -> lastnameCache.accept(v));
        screen.addPublicWidget(lastnameField);
        fieldAreas.add(new FieldArea(x + halfFieldWidth + 10, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.lastname.tooltip")));
        currentY += ROW_SPACING;

        ageField = new EditBox(font, x, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.age"));
        ageField.setMaxLength(5);
        ageField.setFilter(s -> s.matches("[0-9]*"));
        ageField.setValue(ageGetter.get());
        ageField.setResponder(v -> ageCache.accept(v));
        screen.addPublicWidget(ageField);
        fieldAreas.add(new FieldArea(x, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.age.tooltip")));

        looksAgeField = new EditBox(font, x + halfFieldWidth + 10, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.looks_age"));
        looksAgeField.setMaxLength(5);
        looksAgeField.setFilter(s -> s.matches("[0-9]*"));
        looksAgeField.setValue(looksAgeGetter.get());
        looksAgeField.setResponder(v -> looksAgeCache.accept(v));
        screen.addPublicWidget(looksAgeField);
        fieldAreas.add(new FieldArea(x + halfFieldWidth + 10, currentY, halfFieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.looks_age.tooltip")));
        currentY += ROW_SPACING;

        dateOfBirthField = new EditBox(font, x, currentY, fieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.date_of_birth"));
        dateOfBirthField.setMaxLength(64);
        dateOfBirthField.setValue(dateOfBirthGetter.get());
        dateOfBirthField.setResponder(v -> dateOfBirthCache.accept(v));
        screen.addPublicWidget(dateOfBirthField);
        fieldAreas.add(new FieldArea(x, currentY, fieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.date_of_birth.tooltip")));
        currentY += ROW_SPACING;

        forumCharacterSheetUrlField = new EditBox(font, x, currentY, fieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.forum_character_sheet_url"));
        forumCharacterSheetUrlField.setMaxLength(256);
        forumCharacterSheetUrlField.setValue(forumUrlGetter.get());
        forumCharacterSheetUrlField.setResponder(v -> forumUrlCache.accept(v));
        screen.addPublicWidget(forumCharacterSheetUrlField);
        fieldAreas.add(new FieldArea(x, currentY, fieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.forum_character_sheet_url.tooltip")));
        currentY += ROW_SPACING;

        descriptionField = new MultilineEditBox(font, x, currentY, fieldWidth, FIELD_HEIGHT * 3,
                Component.translatable("bellamod.character.profile.label.description"));
        descriptionField.setMaxLength(512);
        descriptionField.setValue(descriptionGetter.get());
        descriptionField.setResponder(v -> descriptionCache.accept(v));
        screen.addPublicWidget(descriptionField);
        fieldAreas.add(new FieldArea(x, currentY, fieldWidth, FIELD_HEIGHT * 3,
                Component.translatable("bellamod.character.creation.description.tooltip")));
        currentY += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;

        personalityField = new EditBox(font, x, currentY, fieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.profile.label.personality"));
        personalityField.setMaxLength(256);
        personalityField.setValue(personalityGetter.get());
        personalityField.setResponder(v -> personalityCache.accept(v));
        screen.addPublicWidget(personalityField);
        fieldAreas.add(new FieldArea(x, currentY, fieldWidth, FIELD_HEIGHT,
                Component.translatable("bellamod.character.creation.personality.tooltip")));
        currentY += ROW_SPACING;

        appearanceField = new MultilineEditBox(font, x, currentY, fieldWidth, FIELD_HEIGHT * 3,
                Component.translatable("bellamod.character.profile.label.appearance"));
        appearanceField.setMaxLength(256);
        appearanceField.setValue(appearanceGetter.get());
        appearanceField.setResponder(v -> appearanceCache.accept(v));
        screen.addPublicWidget(appearanceField);
        fieldAreas.add(new FieldArea(x, currentY, fieldWidth, FIELD_HEIGHT * 3,
                Component.translatable("bellamod.character.creation.appearance.tooltip")));
        currentY += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;

        oocNotesField = new MultilineEditBox(font, x, currentY, fieldWidth, FIELD_HEIGHT * 3,
                Component.translatable("bellamod.character.profile.label.ooc_notes"));
        oocNotesField.setMaxLength(256);
        oocNotesField.setValue(oocNotesGetter.get());
        oocNotesField.setResponder(v -> oocNotesCache.accept(v));
        screen.addPublicWidget(oocNotesField);
        fieldAreas.add(new FieldArea(x, currentY, fieldWidth, FIELD_HEIGHT * 3,
                Component.translatable("bellamod.character.creation.ooc_notes.tooltip")));
        currentY += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;

        nextButton = Button.builder(Component.translatable("bellamod.character.creation.next"),
                b -> nextStepCallback.run())
                .bounds(leftPos + panelWidth - 100, topPos + panelHeight - 25, 80, 20).build();
        screen.addPublicWidget(nextButton);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (nextButton != null && nextButton.isMouseOver(mouseX, mouseY)) {
            return nextButton.mouseClicked(mouseX, mouseY, button);
        }
        return false;
    }

    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY) {
        final int LABEL_HEIGHT = 10;
        final int LABEL_GAP = 2;
        final int FIELD_HEIGHT = 18;
        final int ROW_SPACING = FIELD_HEIGHT + LABEL_GAP + LABEL_HEIGHT + 6;

        var font = Minecraft.getInstance().font;
        int infoY = topPos + 35;
        String descText = Component.translatable("bellamod.character.creation.generic_info.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        for (FormattedCharSequence line : descLines) {
            g.drawString(font, line, leftPos + 20, infoY, 0xAAAAAA, false);
            infoY += font.lineHeight + 2;
        }

        int scrollAreaTop = infoY + 20;
        // Leave room for button: button is at topPos + panelHeight - 30, height 20, so
        // ends at topPos + panelHeight - 10
        // Add some padding, so scrollAreaBottom should be at least topPos + panelHeight
        // - 35
        int scrollAreaBottom = topPos + panelHeight - 35;

        int scissorTop = scrollAreaTop - LABEL_HEIGHT - LABEL_GAP;
        int scissorBottom = scrollAreaBottom;

        g.enableScissor(leftPos + 18, scissorTop, leftPos + panelWidth - 18, scissorBottom);

        // Update field positions based on scroll
        int currentFieldY = scrollAreaTop - scrollOffset;
        if (nameField != null) {
            nameField.setY(currentFieldY);
            int widgetBottom = currentFieldY + FIELD_HEIGHT;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            nameField.setVisible(isVisible);
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.creation.name"),
                        nameField.getX(), labelY);
            }
        }
        if (lastnameField != null) {
            lastnameField.setY(currentFieldY);
            int widgetBottom = currentFieldY + FIELD_HEIGHT;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            lastnameField.setVisible(isVisible);
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.creation.lastname"),
                        lastnameField.getX(), labelY);
            }
        }
        currentFieldY += ROW_SPACING;

        if (ageField != null) {
            ageField.setY(currentFieldY);
            int widgetBottom = currentFieldY + FIELD_HEIGHT;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            ageField.setVisible(isVisible);
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.creation.age"),
                        ageField.getX(), labelY);
            }
        }
        if (looksAgeField != null) {
            looksAgeField.setY(currentFieldY);
            int widgetBottom = currentFieldY + FIELD_HEIGHT;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            looksAgeField.setVisible(isVisible);
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.creation.looks_age"),
                        looksAgeField.getX(), labelY);
            }
        }
        currentFieldY += ROW_SPACING;

        if (dateOfBirthField != null) {
            dateOfBirthField.setY(currentFieldY);
            int widgetBottom = currentFieldY + FIELD_HEIGHT;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            dateOfBirthField.setVisible(isVisible);
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.creation.date_of_birth"),
                        dateOfBirthField.getX(), labelY);
            }
        }
        currentFieldY += ROW_SPACING;

        if (forumCharacterSheetUrlField != null) {
            forumCharacterSheetUrlField.setY(currentFieldY);
            int widgetBottom = currentFieldY + FIELD_HEIGHT;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            forumCharacterSheetUrlField.setVisible(isVisible);
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.creation.forum_character_sheet_url"),
                        forumCharacterSheetUrlField.getX(), labelY);
            }
        }
        currentFieldY += ROW_SPACING;

        if (descriptionField != null) {
            descriptionField.setY(currentFieldY);
            int fieldHeight = FIELD_HEIGHT * 3;
            int widgetBottom = currentFieldY + fieldHeight;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            descriptionField.visible = isVisible;
            descriptionField.active = isVisible;
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.profile.label.description"),
                        descriptionField.getX(), labelY);
            }
        }
        currentFieldY += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;

        if (personalityField != null) {
            personalityField.setY(currentFieldY);
            int widgetBottom = currentFieldY + FIELD_HEIGHT;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            personalityField.setVisible(isVisible);
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.profile.label.personality"),
                        personalityField.getX(), labelY);
            }
        }
        currentFieldY += ROW_SPACING;

        if (appearanceField != null) {
            appearanceField.setY(currentFieldY);
            int fieldHeight = FIELD_HEIGHT * 3;
            int widgetBottom = currentFieldY + fieldHeight;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            appearanceField.visible = isVisible;
            appearanceField.active = isVisible;
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.profile.label.appearance"),
                        appearanceField.getX(), labelY);
            }
        }
        currentFieldY += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;

        if (oocNotesField != null) {
            oocNotesField.setY(currentFieldY);
            int fieldHeight = FIELD_HEIGHT * 3;
            int widgetBottom = currentFieldY + fieldHeight;
            boolean isVisible = widgetBottom > scrollAreaTop && widgetBottom <= scrollAreaBottom;
            oocNotesField.visible = isVisible;
            oocNotesField.active = isVisible;
            int labelY = currentFieldY - LABEL_HEIGHT - LABEL_GAP;
            if (labelY >= scissorTop && labelY + LABEL_HEIGHT <= scissorBottom) {
                drawLabel(g, Component.translatable("bellamod.character.profile.label.ooc_notes"),
                        oocNotesField.getX(), labelY);
            }
        }

        g.disableScissor();

        for (FieldArea area : fieldAreas) {
            int areaY = area.y - scrollOffset;
            if (mouseX >= area.x && mouseX <= area.x + area.w &&
                    mouseY >= areaY && mouseY <= areaY + area.h &&
                    areaY >= scrollAreaTop && areaY + area.h < scrollAreaBottom) {
                List<Component> tooltip = new ArrayList<>();
                tooltip.add(area.tooltip);
                g.renderTooltip(Minecraft.getInstance().font, tooltip, Optional.empty(), mouseX, mouseY);
                break;
            }
        }
    }

    private void drawLabel(GuiGraphics g, Component text, int labelX, int labelY) {
        g.drawString(Minecraft.getInstance().font, text, labelX, labelY, 0xA0A0A0, false);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        var font = Minecraft.getInstance().font;
        int infoY = topPos + 35;
        String descText = Component.translatable("bellamod.character.creation.generic_info.description").getString();
        List<FormattedCharSequence> descLines = font.split(Component.literal(descText), panelWidth - 40);
        for (@SuppressWarnings("unused")
        FormattedCharSequence line : descLines) {
            infoY += font.lineHeight + 2;
        }
        int scrollAreaTop = infoY + 20;
        int scrollAreaBottom = topPos + panelHeight - 35;
        if (mouseX >= leftPos + 18 && mouseX < leftPos + panelWidth - 18 &&
                mouseY >= scrollAreaTop && mouseY < scrollAreaBottom) {
            int totalHeight = calculateHeight();
            int maxScroll = Math.max(0, totalHeight - (scrollAreaBottom - scrollAreaTop));
            scrollOffset = (int) Math.max(0,
                    Math.min(maxScroll, scrollOffset - delta * 10));
            return true;
        }
        return false;
    }

    private int calculateHeight() {
        final int FIELD_HEIGHT = 18;
        final int LABEL_HEIGHT = 10;
        final int LABEL_GAP = 2;
        final int ROW_SPACING = FIELD_HEIGHT + LABEL_GAP + LABEL_HEIGHT + 6;

        int height = 0;
        height += ROW_SPACING;
        height += ROW_SPACING;
        height += ROW_SPACING;
        height += ROW_SPACING;
        height += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;
        height += ROW_SPACING;
        height += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;
        height += FIELD_HEIGHT * 3 + LABEL_GAP + LABEL_HEIGHT + 6;
        return height;
    }

    public boolean validate() {
        if (nameField == null || nameField.getValue().trim().isEmpty()) {
            return false;
        }
        if (ageField == null || ageField.getValue().trim().isEmpty()) {
            return false;
        }
        return true;
    }

    public String getDescription() {
        return descriptionField != null ? descriptionField.getValue() : "";
    }

    public String getAppearance() {
        return appearanceField != null ? appearanceField.getValue() : "";
    }

    public String getOocNotes() {
        return oocNotesField != null ? oocNotesField.getValue() : "";
    }

    private static class FieldArea {
        final int x, y, w, h;
        final Component tooltip;

        FieldArea(int x, int y, int w, int h, Component tooltip) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.tooltip = tooltip;
        }
    }
}
