package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;

/**
 * Screen for editing a race specialization.
 */
public class SpecializationEditScreen extends Screen {

        private static final int BASE_POPUP_WIDTH = 400;
        private static final int BASE_POPUP_HEIGHT = 500;
        private static final int LABEL_COLOR = 0xA0A0A0;
        private static final int FIELD_HEIGHT = 18;
        private static final int LABEL_HEIGHT = 10;
        private static final int LABEL_GAP = 2;
        private static final int ROW_SPACING = FIELD_HEIGHT + LABEL_GAP + LABEL_HEIGHT + 6;

        private final RaceCreationScreen parent;
        private final RaceSpecialization spec;

        private int leftPos;
        private int topPos;
        private int popupWidth;
        private int popupHeight;

        private EditBox idField;
        private EditBox nameField;
        private MultilineEditBox descriptionField;
        private EditBox puCostField;
        private EditBox strengthBonusField;
        private EditBox agilityBonusField;
        private EditBox intelligenceBonusField;
        private MultilineEditBox abilitiesField;
        private MultilineEditBox restrictionsField;

        private IconButton saveButton;
        private IconButton cancelButton;

        private String errorMessage = null;

        public SpecializationEditScreen(RaceCreationScreen parent, RaceSpecialization spec) {
                super(Component.translatable("bellamod.admin.race.create.edit_specialization"));
                this.parent = parent;
                this.spec = spec;
        }

        @Override
        protected void init() {
                super.init();
                this.popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
                this.popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
                this.leftPos = GuiScaleHelper.centerX(popupWidth);
                this.topPos = GuiScaleHelper.centerY(popupHeight);

                int contentX = leftPos + 12;
                int contentY = topPos + 50;
                int contentWidth = popupWidth - 24;

                // ID field
                idField = new EditBox(font, contentX, contentY, contentWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.specialization.id"));
                idField.setMaxLength(64);
                idField.setValue(spec.getId() != null ? spec.getId() : "");
                idField.setTooltip(
                                Tooltip.create(Component
                                                .translatable("bellamod.admin.race.create.specialization.id.tooltip")));
                addRenderableWidget(idField);
                contentY += ROW_SPACING;

                // Name field
                nameField = new EditBox(font, contentX, contentY, contentWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.specialization.name"));
                nameField.setMaxLength(64);
                nameField.setValue(spec.getName() != null ? spec.getName() : "");
                nameField.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.specialization.name.tooltip")));
                addRenderableWidget(nameField);
                contentY += ROW_SPACING;

                // Description field
                int descHeight = FIELD_HEIGHT * 3;
                descriptionField = new MultilineEditBox(font, contentX, contentY, contentWidth, descHeight,
                                Component.translatable("bellamod.admin.race.create.common.description"));
                descriptionField.setMaxLength(512);
                descriptionField.setValue(spec.getDescription() != null ? spec.getDescription() : "");
                descriptionField.setTooltip(Tooltip
                                .create(Component.translatable(
                                                "bellamod.admin.race.create.specialization.description.tooltip")));
                addRenderableWidget(descriptionField);
                contentY += descHeight + LABEL_GAP + LABEL_HEIGHT + 6;

                // PU Cost
                puCostField = new EditBox(font, contentX, contentY, contentWidth / 2 - 4, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.pu_cost"));
                puCostField.setMaxLength(5);
                puCostField.setFilter(s -> s.matches("-?[0-9]*"));
                puCostField.setValue(String.valueOf(spec.getPuCost()));
                puCostField.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.specialization.pu_cost.tooltip")));
                addRenderableWidget(puCostField);

                // Stat bonuses
                int statWidth = (contentWidth / 2 - 4) / 3;
                int statStartX = contentX + contentWidth / 2 + 4;

                strengthBonusField = new EditBox(font, statStartX, contentY, statWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.strength_bonus"));
                strengthBonusField.setMaxLength(5);
                strengthBonusField.setFilter(s -> s.matches("-?[0-9]*"));
                strengthBonusField.setValue(String.valueOf(spec.getStrengthBonus()));
                strengthBonusField.setTooltip(Tooltip
                                .create(Component.translatable(
                                                "bellamod.admin.race.create.specialization.strength_bonus.tooltip")));
                addRenderableWidget(strengthBonusField);

                agilityBonusField = new EditBox(font, statStartX + statWidth, contentY, statWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.agility_bonus"));
                agilityBonusField.setMaxLength(5);
                agilityBonusField.setFilter(s -> s.matches("-?[0-9]*"));
                agilityBonusField.setValue(String.valueOf(spec.getAgilityBonus()));
                agilityBonusField.setTooltip(Tooltip
                                .create(Component.translatable(
                                                "bellamod.admin.race.create.specialization.agility_bonus.tooltip")));
                addRenderableWidget(agilityBonusField);

                intelligenceBonusField = new EditBox(font, statStartX + statWidth * 2, contentY, statWidth,
                                FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.intelligence_bonus"));
                intelligenceBonusField.setMaxLength(5);
                intelligenceBonusField.setFilter(s -> s.matches("-?[0-9]*"));
                intelligenceBonusField.setValue(String.valueOf(spec.getIntelligenceBonus()));
                intelligenceBonusField.setTooltip(Tooltip.create(
                                Component.translatable(
                                                "bellamod.admin.race.create.specialization.intelligence_bonus.tooltip")));
                addRenderableWidget(intelligenceBonusField);
                contentY += ROW_SPACING;

                // Abilities field
                abilitiesField = new MultilineEditBox(font, contentX, contentY, contentWidth, descHeight,
                                Component.translatable("bellamod.admin.race.create.specialization.abilities"));
                abilitiesField.setMaxLength(512);
                String[] abilities = spec.getAbilities();
                abilitiesField.setValue(abilities != null ? String.join("\n", abilities) : "");
                abilitiesField.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.specialization.abilities.tooltip")));
                addRenderableWidget(abilitiesField);
                contentY += descHeight + LABEL_GAP + LABEL_HEIGHT + 6;

                // Restrictions field
                restrictionsField = new MultilineEditBox(font, contentX, contentY, contentWidth, descHeight,
                                Component.translatable("bellamod.admin.race.create.specialization.restrictions"));
                restrictionsField.setMaxLength(512);
                String[] restrictions = spec.getRestrictions();
                restrictionsField.setValue(restrictions != null ? String.join("\n", restrictions) : "");
                restrictionsField.setTooltip(Tooltip
                                .create(Component.translatable(
                                                "bellamod.admin.race.create.specialization.restrictions.tooltip")));
                addRenderableWidget(restrictionsField);

                // Buttons
                initActionButtons();
        }

        private void initActionButtons() {
                int buttonSize = 20;
                int buttonSpacing = 6;
                int buttonsX = leftPos + popupWidth - buttonSize * 2 - buttonSpacing - 12;
                int buttonY = topPos + popupHeight - buttonSize - 10;

                cancelButton = new IconButton(buttonsX, buttonY, buttonSize, buttonSize,
                                Component.translatable("bellamod.gui.cancel"),
                                () -> onClose(), new ItemStack(Items.BARRIER));
                addRenderableWidget(cancelButton);

                saveButton = new IconButton(buttonsX + buttonSize + buttonSpacing, buttonY, buttonSize, buttonSize,
                                Component.translatable("bellamod.gui.save"),
                                () -> saveSpecialization(), new ItemStack(Items.EMERALD));
                addRenderableWidget(saveButton);
        }

        private void saveSpecialization() {
                errorMessage = null;

                String id = idField.getValue().trim();
                String name = nameField.getValue().trim();
                String description = descriptionField.getValue().trim();

                if (id.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.race.create.specialization.error.no_id")
                                        .getString();
                        return;
                }
                if (name.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.race.create.specialization.error.no_name")
                                        .getString();
                        return;
                }

                int puCost = parseInt(puCostField.getValue(), 0);
                int strengthBonus = parseInt(strengthBonusField.getValue(), 0);
                int agilityBonus = parseInt(agilityBonusField.getValue(), 0);
                int intelligenceBonus = parseInt(intelligenceBonusField.getValue(), 0);

                String[] abilities = abilitiesField.getValue().trim().isEmpty() ? new String[0]
                                : abilitiesField.getValue().trim().split("\n");
                String[] restrictions = restrictionsField.getValue().trim().isEmpty() ? new String[0]
                                : restrictionsField.getValue().trim().split("\n");

                spec.setId(id);
                spec.setName(TextSanitizer.colorizeLegacy(name));
                spec.setDescription(TextSanitizer.colorizeLegacy(description));
                spec.setPuCost(puCost);
                spec.setStrengthBonus(strengthBonus);
                spec.setAgilityBonus(agilityBonus);
                spec.setIntelligenceBonus(intelligenceBonus);
                spec.setAbilities(abilities);
                spec.setRestrictions(restrictions);

                onClose();
        }

        private int parseInt(String value, int defaultValue) {
                if (value == null || value.trim().isEmpty()) {
                        return defaultValue;
                }
                try {
                        return Integer.parseInt(value.trim());
                } catch (NumberFormatException e) {
                        return defaultValue;
                }
        }

        @Override
        public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                renderBackground(g);

                int bgColor = 0xFF2B2B2B;
                int borderColor = 0xFF000000;
                g.fill(leftPos, topPos, leftPos + popupWidth, topPos + popupHeight, borderColor);
                g.fill(leftPos + 1, topPos + 1, leftPos + popupWidth - 1, topPos + popupHeight - 1, bgColor);

                g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

                int contentAreaTop = topPos + 35;
                int contentAreaBottom = topPos + popupHeight - 35;
                g.enableScissor(leftPos + 8, contentAreaTop, leftPos + popupWidth - 8, contentAreaBottom);

                // Draw labels
                drawLabel(g, Component.translatable("bellamod.admin.race.create.specialization.id"),
                                idField.getX(), idField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.specialization.name"),
                                nameField.getX(), nameField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.common.description"),
                                descriptionField.getX(), descriptionField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.common.pu_cost"),
                                puCostField.getX(), puCostField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.common.stat_bonuses"),
                                strengthBonusField.getX(), strengthBonusField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.specialization.abilities"),
                                abilitiesField.getX(), abilitiesField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.specialization.restrictions"),
                                restrictionsField.getX(), restrictionsField.getY() - LABEL_HEIGHT - LABEL_GAP);

                g.disableScissor();

                if (errorMessage != null) {
                        int errorY = topPos + popupHeight - 50;
                        int errorWidth = font.width(errorMessage);
                        int errorX = leftPos + (popupWidth - errorWidth) / 2;
                        g.fill(errorX - 2, errorY - 1, errorX + errorWidth + 2, errorY + 9, 0xCC000000);
                        g.drawString(font, errorMessage, errorX, errorY, 0xFFFF5555, false);
                }

                super.render(g, mouseX, mouseY, partialTick);
        }

        private void drawLabel(GuiGraphics g, Component text, int x, int y) {
                g.drawString(font, text, x, y, LABEL_COLOR, false);
        }

        @Override
        public void onClose() {
                Minecraft.getInstance().setScreen(parent);
                parent.refreshCurrentPageList();
        }

        @Override
        public boolean isPauseScreen() {
                return false;
        }
}