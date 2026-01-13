package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.RaceCreationData;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.data.RaceType;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Main page for race creation - handles basic info, stats, and descriptions.
 */
public class RaceMainPage {

        private static final int LABEL_COLOR = 0xA0A0A0;
        private static final int FIELD_HEIGHT = 18;
        private static final int LABEL_HEIGHT = 10;
        private static final int LABEL_GAP = 2;
        private static final int ROW_SPACING = FIELD_HEIGHT + LABEL_GAP + LABEL_HEIGHT + 6;

        private final RaceCreationScreen parent;
        private final RaceCreationData data;
        private final Font font;
        private final int x;
        private int y;
        private final int width;
        private final boolean isEdit;
        private final String editRaceId;
        private int contentHeight = 0;

        private EditBox idField;
        private EditBox nameField;
        private MultilineEditBox descriptionField;
        private CycleButton<RaceType> raceTypeButton;
        private CycleButton<String> parentRaceIdButton;
        private CycleButton<String> parentRace1IdButton;
        private CycleButton<String> parentRace2IdButton;
        private EditBox playerModelTemplateField;
        private EditBox baseStrengthField;
        private EditBox baseAgilityField;
        private EditBox baseIntelligenceField;
        private EditBox averageLifespanField;
        private EditBox heightMinField;
        private EditBox heightMaxField;
        private MultilineEditBox appearanceTraitsField;
        private MultilineEditBox distinguishingFeaturesField;

        private final List<String> availableRaceIds = new ArrayList<>();
        private final List<FieldArea> fieldAreas = new ArrayList<>();

        public RaceMainPage(RaceCreationScreen parent, RaceCreationData data, Font font,
                        int x, int y, int width, boolean isEdit, String editRaceId) {
                this.parent = parent;
                this.data = data;
                this.font = font;
                this.x = x;
                this.y = y;
                this.width = width;
                this.isEdit = isEdit;
                this.editRaceId = editRaceId;

                buildAvailableRaceIds();
        }

        private void buildAvailableRaceIds() {
                availableRaceIds.clear();
                availableRaceIds.add(""); // Empty option for "None"
                RaceTemplateManager manager = RaceTemplateManager.getInstance();
                for (RaceTemplate race : manager.getAll()) {
                        if (!isEdit || !race.getId().equals(editRaceId)) {
                                availableRaceIds.add(race.getId());
                        }
                }
        }

        public void init(Consumer<Renderable> addWidget) {
                fieldAreas.clear();
                int currentY = y;

                currentY = createEditBox(addWidget, currentY, "name",
                                nameField = new EditBox(font, x, currentY, width, FIELD_HEIGHT,
                                                Component.translatable("bellamod.admin.race.create.name")),
                                data.getName(), data::setName, 64);

                idField = new EditBox(font, x, currentY, width, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.id"));
                idField.setEditable(!isEdit);
                idField.setMaxLength(64);
                if (isEdit && editRaceId != null) {
                        idField.setValue(editRaceId);
                }
                addWidget.accept(idField);
                fieldAreas.add(new FieldArea(x, currentY, width, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.id.tooltip")));
                currentY += ROW_SPACING;

                raceTypeButton = CycleButton.<RaceType>builder(
                                type -> Component.translatable("bellamod.race.type." + type.name().toLowerCase()))
                                .withValues(RaceType.values())
                                .withInitialValue(data.getRaceType())
                                .create(x, currentY, width / 2, FIELD_HEIGHT,
                                                Component.translatable("bellamod.admin.race.create.race_type"),
                                                (button, type) -> {
                                                        data.setRaceType(type);
                                                        updateParentRaceFieldsVisibility();
                                                        repositionFieldsAfterRaceType();
                                                });
                addWidget.accept(raceTypeButton);
                fieldAreas.add(new FieldArea(x, currentY, width / 2, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.race_type.tooltip")));
                currentY += ROW_SPACING;

                currentY = initParentRaceFields(addWidget, currentY);

                currentY = createEditBox(addWidget, currentY, "player_model_template",
                                playerModelTemplateField = new EditBox(font, x, currentY, width, FIELD_HEIGHT,
                                                Component.translatable(
                                                                "bellamod.admin.race.create.player_model_template")),
                                data.getPlayerModelTemplate(), data::setPlayerModelTemplate, 128);

                // Base stats
                currentY = initBaseStatsFields(addWidget, currentY);

                // Lifespan and height
                currentY = initLifespanAndHeightFields(addWidget, currentY);

                // Description
                currentY = createMultilineEditBox(addWidget, currentY, "description",
                                descriptionField = new MultilineEditBox(font, x, currentY, width, FIELD_HEIGHT * 3,
                                                Component.translatable("bellamod.admin.race.create.description")),
                                data.getDescription(), 512);

                // Appearance traits
                currentY = createMultilineEditBox(addWidget, currentY + 6, "appearance_traits",
                                appearanceTraitsField = new MultilineEditBox(font, x, currentY + 6, width,
                                                FIELD_HEIGHT * 3,
                                                Component.translatable("bellamod.admin.race.create.appearance_traits")),
                                data.getAppearanceTraits(), 512);

                // Distinguishing features
                int finalY = createMultilineEditBox(addWidget, currentY + 6, "distinguishing_features",
                                distinguishingFeaturesField = new MultilineEditBox(font, x, currentY + 6, width,
                                                FIELD_HEIGHT * 3,
                                                Component.translatable(
                                                                "bellamod.admin.race.create.distinguishing_features")),
                                data.getDistinguishingFeatures(), 512);
                contentHeight = finalY - y + 20;

                updateParentRaceFieldsVisibility();
                if (!isEdit) {
                        nameField.setResponder(v -> {
                                data.setName(v);
                                updateSlugFromName();
                        });
                }
        }

        private int createEditBox(Consumer<Renderable> addWidget, int currentY, String key,
                        EditBox field, String initialValue,
                        Consumer<String> responder, int maxLength) {
                field.setMaxLength(maxLength);
                field.setValue(initialValue);
                field.setResponder(responder);
                addWidget.accept(field);
                fieldAreas.add(new FieldArea(x, currentY, width, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create." + key + ".tooltip")));
                return currentY + ROW_SPACING;
        }

        private int createMultilineEditBox(Consumer<Renderable> addWidget, int currentY, String key,
                        MultilineEditBox field, String initialValue, int maxLength) {
                int height = FIELD_HEIGHT * 3;
                field.setMaxLength(maxLength);
                field.setValue(initialValue);
                addWidget.accept(field);
                fieldAreas.add(new FieldArea(x, currentY, width, height,
                                Component.translatable("bellamod.admin.race.create." + key + ".tooltip")));
                return currentY + height + LABEL_GAP + LABEL_HEIGHT;
        }

        private int initParentRaceFields(Consumer<Renderable> addWidget, int currentY) {
                String initialParentRaceId = availableRaceIds.contains(data.getParentRaceId())
                                ? data.getParentRaceId()
                                : "";
                parentRaceIdButton = createParentRaceButton(addWidget, currentY, width, "parent_race_id",
                                initialParentRaceId, data::setParentRaceId);

                String initialParentRace1Id = availableRaceIds.contains(data.getParentRace1Id())
                                ? data.getParentRace1Id()
                                : "";
                parentRace1IdButton = createParentRaceButton(addWidget, currentY, width / 2 - 4, "parent_race_1_id",
                                initialParentRace1Id, data::setParentRace1Id);

                String initialParentRace2Id = availableRaceIds.contains(data.getParentRace2Id())
                                ? data.getParentRace2Id()
                                : "";
                parentRace2IdButton = CycleButton.<String>builder(
                                raceId -> getRaceDisplayName(raceId))
                                .withValues(availableRaceIds)
                                .withInitialValue(initialParentRace2Id)
                                .create(x + width / 2 + 4, currentY, width / 2 - 4, FIELD_HEIGHT,
                                                Component.translatable("bellamod.admin.race.create.parent_race_2_id"),
                                                (button, raceId) -> data
                                                                .setParentRace2Id(raceId != null ? raceId : ""));
                addWidget.accept(parentRace2IdButton);
                fieldAreas.add(new FieldArea(x + width / 2 + 4, currentY, width / 2 - 4, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.parent_race_2_id.tooltip")));

                return data.getRaceType() == RaceType.SUB_RACE || data.getRaceType() == RaceType.MIXED
                                ? currentY + ROW_SPACING
                                : currentY;
        }

        private CycleButton<String> createParentRaceButton(Consumer<Renderable> addWidget, int currentY,
                        int fieldWidth, String key, String initialValue,
                        Consumer<String> onChange) {
                CycleButton<String> button = CycleButton.<String>builder(
                                raceId -> getRaceDisplayName(raceId))
                                .withValues(availableRaceIds)
                                .withInitialValue(initialValue)
                                .create(x, currentY, fieldWidth, FIELD_HEIGHT,
                                                Component.translatable("bellamod.admin.race.create." + key),
                                                (btn, raceId) -> onChange.accept(raceId != null ? raceId : ""));
                addWidget.accept(button);
                fieldAreas.add(new FieldArea(x, currentY, fieldWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create." + key + ".tooltip")));
                return button;
        }

        private Component getRaceDisplayName(String raceId) {
                if (raceId == null || raceId.isEmpty()) {
                        return Component.translatable("bellamod.admin.race.create.parent_race.none");
                }
                RaceTemplate race = RaceTemplateManager.getInstance().get(raceId);
                if (race != null) {
                        return Component.literal(TextSanitizer.stripLegacyFormatting(race.getName()));
                }
                return Component.literal(raceId);
        }

        private int initBaseStatsFields(Consumer<Renderable> addWidget, int currentY) {
                int statGap = 8;
                int statFieldWidth = (width - statGap * 2) / 3;

                baseStrengthField = createStatField(addWidget, x, currentY, statFieldWidth, "base_strength",
                                data.getStrength(), data::setStrength);
                baseAgilityField = createStatField(addWidget, x + statFieldWidth + statGap, currentY,
                                statFieldWidth, "base_agility", data.getAgility(), data::setAgility);
                baseIntelligenceField = createStatField(addWidget, x + (statFieldWidth + statGap) * 2, currentY,
                                statFieldWidth, "base_intelligence", data.getIntelligence(), data::setIntelligence);

                return currentY + ROW_SPACING;
        }

        private EditBox createStatField(Consumer<Renderable> addWidget, int fieldX, int fieldY,
                        int fieldWidth, String key, String initialValue,
                        Consumer<String> responder) {
                EditBox field = new EditBox(font, fieldX, fieldY, fieldWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create." + key));
                field.setMaxLength(5);
                field.setFilter(s -> s.matches("-?[0-9]*"));
                field.setValue(initialValue);
                field.setResponder(responder);
                addWidget.accept(field);
                fieldAreas.add(new FieldArea(fieldX, fieldY, fieldWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create." + key + ".tooltip")));
                return field;
        }

        private int initLifespanAndHeightFields(Consumer<Renderable> addWidget, int currentY) {
                averageLifespanField = new EditBox(font, x, currentY, width / 3, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.average_lifespan"));
                averageLifespanField.setMaxLength(10);
                averageLifespanField.setValue(data.getLifespan());
                averageLifespanField.setResponder(data::setLifespan);
                addWidget.accept(averageLifespanField);
                fieldAreas.add(new FieldArea(x, currentY, width / 3, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.average_lifespan.tooltip")));

                heightMinField = createHeightField(addWidget, x + width / 3 + 4, currentY, width / 3 - 4,
                                "height_min", data.getHeightMin(), data::setHeightMin);
                heightMaxField = createHeightField(addWidget, x + (width / 3) * 2 + 4, currentY, width / 3 - 4,
                                "height_max", data.getHeightMax(), data::setHeightMax);

                return currentY + ROW_SPACING;
        }

        private EditBox createHeightField(Consumer<Renderable> addWidget, int fieldX, int fieldY,
                        int fieldWidth, String key, String initialValue,
                        Consumer<String> responder) {
                EditBox field = new EditBox(font, fieldX, fieldY, fieldWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create." + key));
                field.setMaxLength(5);
                field.setFilter(s -> s.matches("[0-9]*"));
                field.setValue(initialValue);
                field.setResponder(responder);
                addWidget.accept(field);
                fieldAreas.add(new FieldArea(fieldX, fieldY, fieldWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create." + key + ".tooltip")));
                return field;
        }

        private void updateParentRaceFieldsVisibility() {
                boolean showSubRace = data.getRaceType() == RaceType.SUB_RACE;
                boolean showMixed = data.getRaceType() == RaceType.MIXED;

                if (parentRaceIdButton != null)
                        parentRaceIdButton.visible = showSubRace;
                if (parentRace1IdButton != null)
                        parentRace1IdButton.visible = showMixed;
                if (parentRace2IdButton != null)
                        parentRace2IdButton.visible = showMixed;
        }

        private void repositionFieldsAfterRaceType() {
                int baseY = raceTypeButton.getY() + ROW_SPACING;

                if (data.getRaceType() == RaceType.SUB_RACE && parentRaceIdButton != null) {
                        parentRaceIdButton.setY(baseY);
                        baseY += ROW_SPACING;
                } else if (data.getRaceType() == RaceType.MIXED && parentRace1IdButton != null
                                && parentRace2IdButton != null) {
                        parentRace1IdButton.setY(baseY);
                        parentRace2IdButton.setY(baseY);
                        baseY += ROW_SPACING;
                }

                repositionField(playerModelTemplateField, baseY);
                baseY += ROW_SPACING;

                repositionField(baseStrengthField, baseY);
                repositionField(baseAgilityField, baseY);
                repositionField(baseIntelligenceField, baseY);
                baseY += ROW_SPACING;

                repositionField(averageLifespanField, baseY);
                repositionField(heightMinField, baseY);
                repositionField(heightMaxField, baseY);
                baseY += ROW_SPACING;

                int descHeight = FIELD_HEIGHT * 3;
                repositionField(descriptionField, baseY);
                baseY += descHeight + LABEL_GAP + LABEL_HEIGHT;

                repositionField(appearanceTraitsField, baseY);
                baseY += descHeight + LABEL_GAP + LABEL_HEIGHT;

                repositionField(distinguishingFeaturesField, baseY);
        }

        private void repositionField(EditBox field, int newY) {
                if (field != null)
                        field.setY(newY);
        }

        private void repositionField(MultilineEditBox field, int newY) {
                if (field != null)
                        field.setY(newY);
        }

        private void updateSlugFromName() {
                if (idField != null && nameField != null) {
                        String slug = TextSanitizer.slugify(nameField.getValue());
                        idField.setValue(slug);
                }
        }

        public void renderLabels(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                if (nameField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.name"),
                                        nameField.getX(), nameField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (idField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.id"),
                                        idField.getX(), idField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (raceTypeButton != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.race_type"),
                                        raceTypeButton.getX(), raceTypeButton.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (parentRaceIdButton != null && parentRaceIdButton.visible) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.parent_race_id"),
                                        parentRaceIdButton.getX(),
                                        parentRaceIdButton.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (parentRace1IdButton != null && parentRace1IdButton.visible) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.parent_race_1_id"),
                                        parentRace1IdButton.getX(),
                                        parentRace1IdButton.getY() - LABEL_HEIGHT - LABEL_GAP);
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.parent_race_2_id"),
                                        parentRace2IdButton.getX(),
                                        parentRace2IdButton.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (playerModelTemplateField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.player_model_template"),
                                        playerModelTemplateField.getX(),
                                        playerModelTemplateField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (baseStrengthField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.base_stats"),
                                        baseStrengthField.getX(), baseStrengthField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (averageLifespanField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.average_lifespan"),
                                        averageLifespanField.getX(),
                                        averageLifespanField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (heightMinField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.height_min"),
                                        heightMinField.getX(), heightMinField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (heightMaxField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.height_max"),
                                        heightMaxField.getX(), heightMaxField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (descriptionField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.description"),
                                        descriptionField.getX(), descriptionField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (appearanceTraitsField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.appearance_traits"),
                                        appearanceTraitsField.getX(),
                                        appearanceTraitsField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
                if (distinguishingFeaturesField != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.distinguishing_features"),
                                        distinguishingFeaturesField.getX(),
                                        distinguishingFeaturesField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }
        }

        public void renderTooltips(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick,
                        int contentAreaTop, int contentAreaBottom, int scrollOffset) {
                if (mouseY < contentAreaTop || mouseY >= contentAreaBottom) {
                        return;
                }
                int adjustedMouseY = mouseY + scrollOffset;
                for (FieldArea area : fieldAreas) {
                        int areaTop = area.y - scrollOffset;
                        int areaBottom = area.y + area.h - scrollOffset;
                        if (areaTop >= contentAreaTop && areaBottom <= contentAreaBottom) {
                                if (mouseX >= area.x && mouseX <= area.x + area.w &&
                                                adjustedMouseY >= area.y && adjustedMouseY <= area.y + area.h) {
                                        g.renderTooltip(font, area.tooltip, mouseX, mouseY);
                                        break;
                                }
                        }
                }
        }

        public void renderWidgets(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                if (nameField != null)
                        nameField.render(g, mouseX, mouseY, partialTick);
                if (idField != null)
                        idField.render(g, mouseX, mouseY, partialTick);
                if (raceTypeButton != null)
                        raceTypeButton.render(g, mouseX, mouseY, partialTick);
                if (parentRaceIdButton != null && parentRaceIdButton.visible)
                        parentRaceIdButton.render(g, mouseX, mouseY, partialTick);
                if (parentRace1IdButton != null && parentRace1IdButton.visible)
                        parentRace1IdButton.render(g, mouseX, mouseY, partialTick);
                if (parentRace2IdButton != null && parentRace2IdButton.visible)
                        parentRace2IdButton.render(g, mouseX, mouseY, partialTick);
                if (playerModelTemplateField != null)
                        playerModelTemplateField.render(g, mouseX, mouseY, partialTick);
                if (baseStrengthField != null)
                        baseStrengthField.render(g, mouseX, mouseY, partialTick);
                if (baseAgilityField != null)
                        baseAgilityField.render(g, mouseX, mouseY, partialTick);
                if (baseIntelligenceField != null)
                        baseIntelligenceField.render(g, mouseX, mouseY, partialTick);
                if (averageLifespanField != null)
                        averageLifespanField.render(g, mouseX, mouseY, partialTick);
                if (heightMinField != null)
                        heightMinField.render(g, mouseX, mouseY, partialTick);
                if (heightMaxField != null)
                        heightMaxField.render(g, mouseX, mouseY, partialTick);
                if (descriptionField != null)
                        descriptionField.render(g, mouseX, mouseY, partialTick);
                if (appearanceTraitsField != null)
                        appearanceTraitsField.render(g, mouseX, mouseY, partialTick);
                if (distinguishingFeaturesField != null)
                        distinguishingFeaturesField.render(g, mouseX, mouseY, partialTick);
        }

        private void drawLabel(GuiGraphics g, Component text, int labelX, int labelY) {
                g.drawString(font, text, labelX, labelY, LABEL_COLOR, false);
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

        public int getContentHeight() {
                return contentHeight;
        }
}