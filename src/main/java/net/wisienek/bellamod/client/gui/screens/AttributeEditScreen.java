package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;

/**
 * Screen for editing a race attribute.
 */
public class AttributeEditScreen extends Screen {

        private static final int BASE_POPUP_WIDTH = 400;
        private static final int BASE_POPUP_HEIGHT = 500;
        private static final int LABEL_COLOR = 0xA0A0A0;
        private static final int FIELD_HEIGHT = 18;
        private static final int LABEL_HEIGHT = 10;
        private static final int LABEL_GAP = 2;
        private static final int ROW_SPACING = FIELD_HEIGHT + LABEL_GAP + LABEL_HEIGHT + 6;

        private final RaceCreationScreen parent;
        private final RaceAttribute attr;
        private final boolean initialIsPositive;

        private int leftPos;
        private int topPos;
        private int popupWidth;
        private int popupHeight;

        private EditBox idField;
        private EditBox nameField;
        private MultilineEditBox descriptionField;
        private CycleButton<Boolean> isPositiveButton;
        private CycleButton<Boolean> isGeneticButton;
        private EditBox puCostField;
        private EditBox strengthBonusField;
        private EditBox agilityBonusField;
        private EditBox intelligenceBonusField;
        private MultilineEditBox prerequisitesField;

        private IconButton saveButton;
        private IconButton cancelButton;

        private String errorMessage = null;

        public AttributeEditScreen(RaceCreationScreen parent, RaceAttribute attr, boolean isPositive) {
                super(Component.translatable("bellamod.admin.race.create.edit_attribute"));
                this.parent = parent;
                this.attr = attr;
                this.initialIsPositive = isPositive;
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
                                Component.translatable("bellamod.admin.race.create.attribute.id"));
                idField.setMaxLength(64);
                idField.setValue(attr.getId() != null ? attr.getId() : "");
                idField.setTooltip(Tooltip
                                .create(Component.translatable("bellamod.admin.race.create.attribute.id.tooltip")));
                addRenderableWidget(idField);
                contentY += ROW_SPACING;

                // Name field
                nameField = new EditBox(font, contentX, contentY, contentWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.attribute.name"));
                nameField.setMaxLength(64);
                nameField.setValue(attr.getName() != null ? attr.getName() : "");
                nameField.setTooltip(
                                Tooltip.create(Component
                                                .translatable("bellamod.admin.race.create.attribute.name.tooltip")));
                addRenderableWidget(nameField);
                contentY += ROW_SPACING;

                // Description field
                int descHeight = FIELD_HEIGHT * 3;
                descriptionField = new MultilineEditBox(font, contentX, contentY, contentWidth, descHeight,
                                Component.translatable("bellamod.admin.race.create.common.description"));
                descriptionField.setMaxLength(512);
                descriptionField.setValue(attr.getDescription() != null ? attr.getDescription() : "");
                descriptionField.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.attribute.description.tooltip")));
                addRenderableWidget(descriptionField);
                contentY += descHeight + LABEL_GAP + LABEL_HEIGHT + 6;

                // Is Positive button (toggle between positive/negative)
                isPositiveButton = CycleButton.<Boolean>builder(
                                positive -> Component.translatable(positive
                                                ? "bellamod.admin.race.create.attributes.positive"
                                                : "bellamod.admin.race.create.attributes.negative"))
                                .withValues(true, false)
                                .withInitialValue(attr.isPositive())
                                .create(contentX, contentY, contentWidth / 2 - 4, FIELD_HEIGHT,
                                                Component.translatable(
                                                                "bellamod.admin.race.create.attribute.is_positive"),
                                                (button, positive) -> updatePuCostVisibility(positive));
                isPositiveButton.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.attribute.is_positive.tooltip")));
                addRenderableWidget(isPositiveButton);

                // Is Genetic button
                isGeneticButton = CycleButton.<Boolean>builder(
                                genetic -> Component.translatable(genetic
                                                ? "bellamod.admin.race.create.attribute.genetic"
                                                : "bellamod.admin.race.create.attribute.learnable"))
                                .withValues(true, false)
                                .withInitialValue(attr.isGenetic())
                                .create(contentX + contentWidth / 2 + 4, contentY, contentWidth / 2 - 4, FIELD_HEIGHT,
                                                Component.translatable(
                                                                "bellamod.admin.race.create.attribute.is_genetic"),
                                                (button, genetic) -> {
                                                });
                isGeneticButton.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.attribute.is_genetic.tooltip")));
                addRenderableWidget(isGeneticButton);
                contentY += ROW_SPACING;

                // PU Cost (only for positive attributes)
                puCostField = new EditBox(font, contentX, contentY, contentWidth / 2 - 4, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.pu_cost"));
                puCostField.setMaxLength(5);
                puCostField.setFilter(s -> s.matches("[0-9]*"));
                puCostField.setValue(String.valueOf(attr.getPuCost()));
                puCostField.setTooltip(
                                Tooltip.create(Component
                                                .translatable("bellamod.admin.race.create.attribute.pu_cost.tooltip")));
                puCostField.visible = isPositiveButton.getValue();
                addRenderableWidget(puCostField);

                // Stat bonuses
                int statWidth = (contentWidth / 2 - 4) / 3;
                int statStartX = isPositiveButton.getValue() ? contentX + contentWidth / 2 + 4 : contentX;

                strengthBonusField = new EditBox(font, statStartX, contentY, statWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.strength_bonus"));
                strengthBonusField.setMaxLength(5);
                strengthBonusField.setFilter(s -> s.matches("-?[0-9]*"));
                strengthBonusField.setValue(String.valueOf(attr.getStrengthBonus()));
                strengthBonusField.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.attribute.strength_bonus.tooltip")));
                addRenderableWidget(strengthBonusField);

                agilityBonusField = new EditBox(font, statStartX + statWidth, contentY, statWidth, FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.agility_bonus"));
                agilityBonusField.setMaxLength(5);
                agilityBonusField.setFilter(s -> s.matches("-?[0-9]*"));
                agilityBonusField.setValue(String.valueOf(attr.getAgilityBonus()));
                agilityBonusField.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.attribute.agility_bonus.tooltip")));
                addRenderableWidget(agilityBonusField);

                intelligenceBonusField = new EditBox(font, statStartX + statWidth * 2, contentY, statWidth,
                                FIELD_HEIGHT,
                                Component.translatable("bellamod.admin.race.create.common.intelligence_bonus"));
                intelligenceBonusField.setMaxLength(5);
                intelligenceBonusField.setFilter(s -> s.matches("-?[0-9]*"));
                intelligenceBonusField.setValue(String.valueOf(attr.getIntelligenceBonus()));
                intelligenceBonusField.setTooltip(Tooltip
                                .create(Component.translatable(
                                                "bellamod.admin.race.create.attribute.intelligence_bonus.tooltip")));
                addRenderableWidget(intelligenceBonusField);
                contentY += ROW_SPACING;

                // Prerequisites field
                prerequisitesField = new MultilineEditBox(font, contentX, contentY, contentWidth, descHeight,
                                Component.translatable("bellamod.admin.race.create.attribute.prerequisites"));
                prerequisitesField.setMaxLength(512);
                String[] prerequisites = attr.getPrerequisites();
                prerequisitesField.setValue(prerequisites != null ? String.join("\n", prerequisites) : "");
                prerequisitesField.setTooltip(
                                Tooltip.create(Component.translatable(
                                                "bellamod.admin.race.create.attribute.prerequisites.tooltip")));
                addRenderableWidget(prerequisitesField);

                // Buttons
                initActionButtons();
        }

        private void updatePuCostVisibility(boolean isPositive) {
                if (puCostField != null) {
                        puCostField.visible = isPositive;
                }

                // Reposition stat fields based on PU cost visibility
                int statWidth = (popupWidth - 24) / 2 - 4;
                statWidth = statWidth / 3;
                int contentX = leftPos + 12;
                int statStartX = isPositive ? contentX + (popupWidth - 24) / 2 + 4 : contentX;

                if (strengthBonusField != null)
                        strengthBonusField.setX(statStartX);
                if (agilityBonusField != null)
                        agilityBonusField.setX(statStartX + statWidth);
                if (intelligenceBonusField != null)
                        intelligenceBonusField.setX(statStartX + statWidth * 2);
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
                                () -> saveAttribute(), new ItemStack(Items.EMERALD));
                addRenderableWidget(saveButton);
        }

        private void saveAttribute() {
                errorMessage = null;

                String id = idField.getValue().trim();
                String name = nameField.getValue().trim();
                String description = descriptionField.getValue().trim();

                if (id.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.race.create.attribute.error.no_id")
                                        .getString();
                        return;
                }
                if (name.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.race.create.attribute.error.no_name")
                                        .getString();
                        return;
                }

                boolean isPositive = isPositiveButton.getValue();
                int puCost = isPositive ? parseInt(puCostField.getValue(), 0) : 0;
                int strengthBonus = parseInt(strengthBonusField.getValue(), 0);
                int agilityBonus = parseInt(agilityBonusField.getValue(), 0);
                int intelligenceBonus = parseInt(intelligenceBonusField.getValue(), 0);

                String[] prerequisites = prerequisitesField.getValue().trim().isEmpty() ? new String[0]
                                : prerequisitesField.getValue().trim().split("\n");

                attr.setId(id);
                attr.setName(TextSanitizer.colorizeLegacy(name));
                attr.setDescription(TextSanitizer.colorizeLegacy(description));
                attr.setPositive(isPositive);
                attr.setGenetic(isGeneticButton.getValue());
                attr.setPuCost(puCost);
                attr.setStrengthBonus(strengthBonus);
                attr.setAgilityBonus(agilityBonus);
                attr.setIntelligenceBonus(intelligenceBonus);
                attr.setPrerequisites(prerequisites);

                if (initialIsPositive != isPositive) {
                        if (initialIsPositive) {
                                parent.getData().getPositiveAttributes().remove(attr);
                                parent.getData().getNegativeAttributes().add(attr);
                        } else {
                                parent.getData().getNegativeAttributes().remove(attr);
                                parent.getData().getPositiveAttributes().add(attr);
                        }
                }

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
                drawLabel(g, Component.translatable("bellamod.admin.race.create.attribute.id"),
                                idField.getX(), idField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.attribute.name"),
                                nameField.getX(), nameField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.common.description"),
                                descriptionField.getX(), descriptionField.getY() - LABEL_HEIGHT - LABEL_GAP);
                if (isPositiveButton != null) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.attribute.type"),
                                        isPositiveButton.getX(), isPositiveButton.getY() - LABEL_HEIGHT - LABEL_GAP);
                }

                if (puCostField.visible) {
                        drawLabel(g, Component.translatable("bellamod.admin.race.create.common.pu_cost"),
                                        puCostField.getX(), puCostField.getY() - LABEL_HEIGHT - LABEL_GAP);
                }

                drawLabel(g, Component.translatable("bellamod.admin.race.create.common.stat_bonuses"),
                                strengthBonusField.getX(), strengthBonusField.getY() - LABEL_HEIGHT - LABEL_GAP);
                drawLabel(g, Component.translatable("bellamod.admin.race.create.attribute.prerequisites"),
                                prerequisitesField.getX(), prerequisitesField.getY() - LABEL_HEIGHT - LABEL_GAP);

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