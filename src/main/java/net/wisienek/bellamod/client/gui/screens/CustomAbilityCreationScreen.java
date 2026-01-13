package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.CreateCustomAbilityPacket;
import net.wisienek.bellamod.network.packets.UpdateCustomAbilityPacket;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomAbilityCreationScreen extends Screen {

        private static final int BASE_POPUP_WIDTH = 420;
        private static final int BASE_POPUP_HEIGHT = 400;
        private static final int LABEL_COLOR = 0xA0A0A0;

        private final Screen parent;
        private final UUID targetPlayerUUID;
        private final boolean isEdit;
        private final String editTemplateId;

        private int leftPos;
        private int topPos;
        private int popupWidth;
        private int popupHeight;

        private EditBox idField;
        private EditBox nameField;
        private MultilineEditBox descriptionField;
        private CycleButton<AbilityType> typeButton;
        private EditBox strengthPerLevelField;
        private EditBox agilityPerLevelField;
        private EditBox intelligencePerLevelField;
        private EditBox baseCostField;
        private EditBox costPerLevelField;
        private EditBox maxLevelField;
        private EditBox abilityCostField;
        private IconButton whitelistButton;

        private IconButton createButton;
        private IconButton cancelButton;
        private List<UUID> selectedPlayers = new ArrayList<>();
        private boolean whitelistMode = true;
        private String errorMessage = null;
        private final List<FieldArea> fieldAreas = new ArrayList<>();
        private String cachedName = "";
        private String cachedDescription = "";
        private AbilityType cachedType = AbilityType.OFFENSIVE;
        private String cachedStr = "0";
        private String cachedAgi = "0";
        private String cachedInt = "0";
        private String cachedBaseCost = "1";
        private String cachedCostPerLevel = "1";
        private String cachedMaxLevel = "1";
        private String cachedAbilityCost = "0";

        public CustomAbilityCreationScreen(Screen parent, UUID targetPlayerUUID) {
                super(Component.translatable("bellamod.admin.ability.create_custom.title"));
                this.parent = parent;
                this.targetPlayerUUID = targetPlayerUUID;
                this.isEdit = false;
                this.editTemplateId = null;
        }

        public CustomAbilityCreationScreen(Screen parent, AbilityTemplate template) {
                super(Component.translatable("bellamod.admin.ability.edit_custom.title"));
                this.parent = parent;
                this.targetPlayerUUID = null;
                this.isEdit = true;
                this.editTemplateId = template != null ? template.getId() : null;
                if (template != null) {
                        this.whitelistMode = template.isWhitelistMode();
                        this.selectedPlayers = template.getWhitelist();
                }
        }

        @Override
        protected void init() {
                super.init();
                fieldAreas.clear();
                this.popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
                this.popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
                this.leftPos = GuiScaleHelper.centerX(popupWidth);
                this.topPos = GuiScaleHelper.centerY(popupHeight);

                AbilityTemplate editTemplate = null;
                if (isEdit && editTemplateId != null) {
                        editTemplate = AbilityTemplateManager.getInstance().get(editTemplateId);
                        if (editTemplate != null) {
                                whitelistMode = editTemplate.isWhitelistMode();
                                selectedPlayers = editTemplate.getWhitelist();
                                cachedName = editTemplate.getName() != null ? editTemplate.getName() : "";
                                cachedDescription = editTemplate.getDescription() != null
                                                ? editTemplate.getDescription()
                                                : "";
                                cachedType = editTemplate.getType();
                                cachedStr = String.valueOf(editTemplate.getStrengthPerLevel());
                                cachedAgi = String.valueOf(editTemplate.getAgilityPerLevel());
                                cachedInt = String.valueOf(editTemplate.getIntelligencePerLevel());
                                cachedBaseCost = String.valueOf(editTemplate.getBaseCost());
                                cachedCostPerLevel = String.valueOf(editTemplate.getCostPerLevel());
                                cachedMaxLevel = "5";
                                cachedAbilityCost = "0";
                        }
                }

                int contentX = leftPos + 12;
                int contentY = topPos + 44;
                int contentWidth = popupWidth - 24;
                int fieldHeight = 18;
                int rowSpacing = 38;
                int columnGap = 12;
                int columnWidth = (contentWidth - columnGap) / 2;

                nameField = new EditBox(font, contentX, contentY, contentWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.name"));
                nameField.setMaxLength(64);
                nameField.setHint(Component.translatable("bellamod.admin.ability.create_custom.name"));
                nameField.setValue(cachedName);
                nameField.setResponder(v -> {
                        cachedName = v;
                        updateSlugFromName();
                });
                addRenderableWidget(nameField);
                fieldAreas.add(new FieldArea(contentX, contentY, contentWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.name")));
                contentY += rowSpacing;

                idField = new EditBox(font, contentX, contentY, contentWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.id"));
                idField.setEditable(false);
                idField.setMaxLength(64);
                idField.setHint(Component.translatable("bellamod.admin.ability.create_custom.id.hint"));
                if (editTemplate != null) {
                        idField.setValue(editTemplate.getId());
                }
                addRenderableWidget(idField);
                fieldAreas.add(new FieldArea(contentX, contentY, contentWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.id.hint")));
                contentY += rowSpacing;

                int typeY = contentY;
                typeButton = CycleButton
                                .<AbilityType>builder(
                                                type -> Component.translatable(
                                                                "bellamod.ability.type." + type.name().toLowerCase()))
                                .withValues(AbilityType.values())
                                .withInitialValue(cachedType)
                                .create(contentX, typeY, columnWidth, fieldHeight,
                                                Component.translatable("bellamod.admin.ability.create_custom.type"),
                                                (button, type) -> cachedType = type);
                addRenderableWidget(typeButton);
                fieldAreas.add(new FieldArea(contentX, typeY, columnWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.type")));

                int rightColX = contentX + columnWidth + columnGap;
                int rightColWidth = columnWidth;
                maxLevelField = new EditBox(font, rightColX, typeY, 70, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.max_level"));
                maxLevelField.setMaxLength(1);
                maxLevelField.setFilter(s -> s.isEmpty() || s.matches("[1-5]"));
                maxLevelField.setValue(cachedMaxLevel);
                maxLevelField.setHint(Component.translatable("bellamod.admin.ability.create_custom.max_level"));
                maxLevelField.setResponder(v -> cachedMaxLevel = v);
                addRenderableWidget(maxLevelField);
                fieldAreas.add(new FieldArea(rightColX, typeY, 70, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.max_level")));

                int abilityCostX = rightColX + 70 + 8;
                int abilityCostWidth = Math.max(80, rightColWidth - 70 - 8);
                abilityCostField = new EditBox(font, abilityCostX, typeY, abilityCostWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.ability_cost"));
                abilityCostField.setMaxLength(5);
                abilityCostField.setFilter(s -> s.matches("[0-9]*"));
                abilityCostField.setValue(cachedAbilityCost);
                abilityCostField
                                .setHint(Component.translatable("bellamod.admin.ability.create_custom.ability_cost"));
                abilityCostField.setResponder(v -> cachedAbilityCost = v);
                addRenderableWidget(abilityCostField);
                fieldAreas.add(new FieldArea(abilityCostX, typeY, abilityCostWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.ability_cost")));
                contentY += rowSpacing;

                int statGap = 8;
                int statFieldWidth = (contentWidth - statGap * 2) / 3;
                strengthPerLevelField = new EditBox(font, contentX, contentY, statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.strength_per_level"));
                strengthPerLevelField.setMaxLength(5);
                strengthPerLevelField.setFilter(s -> s.matches("-?[0-9]*"));
                strengthPerLevelField.setValue(cachedStr);
                strengthPerLevelField.setHint(
                                Component.translatable("bellamod.admin.ability.create_custom.strength_per_level"));
                strengthPerLevelField.setResponder(v -> cachedStr = v);
                addRenderableWidget(strengthPerLevelField);
                fieldAreas.add(new FieldArea(contentX, contentY, statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.strength_per_level")));

                agilityPerLevelField = new EditBox(font, contentX + statFieldWidth + statGap, contentY,
                                statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.agility_per_level"));
                agilityPerLevelField.setMaxLength(5);
                agilityPerLevelField.setFilter(s -> s.matches("-?[0-9]*"));
                agilityPerLevelField.setValue(cachedAgi);
                agilityPerLevelField
                                .setHint(Component.translatable(
                                                "bellamod.admin.ability.create_custom.agility_per_level"));
                agilityPerLevelField.setResponder(v -> cachedAgi = v);
                addRenderableWidget(agilityPerLevelField);
                fieldAreas.add(new FieldArea(contentX + statFieldWidth + statGap, contentY, statFieldWidth,
                                fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.agility_per_level")));

                intelligencePerLevelField = new EditBox(font,
                                contentX + (statFieldWidth + statGap) * 2, contentY, statFieldWidth,
                                fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.intelligence_per_level"));
                intelligencePerLevelField.setMaxLength(5);
                intelligencePerLevelField.setFilter(s -> s.matches("-?[0-9]*"));
                intelligencePerLevelField.setValue(cachedInt);
                intelligencePerLevelField
                                .setHint(Component.translatable(
                                                "bellamod.admin.ability.create_custom.intelligence_per_level"));
                intelligencePerLevelField.setResponder(v -> cachedInt = v);
                addRenderableWidget(intelligencePerLevelField);
                fieldAreas.add(new FieldArea(contentX + (statFieldWidth + statGap) * 2, contentY, statFieldWidth,
                                fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.intelligence_per_level")));
                contentY += rowSpacing;

                int costGap = 8;
                int costFieldWidth = (contentWidth - costGap) / 2;
                baseCostField = new EditBox(font, contentX, contentY, costFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.base_cost"));
                baseCostField.setMaxLength(5);
                baseCostField.setFilter(s -> s.matches("[0-9]*"));
                baseCostField.setValue(cachedBaseCost);
                baseCostField.setHint(Component.translatable("bellamod.admin.ability.create_custom.base_cost"));
                baseCostField.setResponder(v -> cachedBaseCost = v);
                addRenderableWidget(baseCostField);
                fieldAreas.add(new FieldArea(contentX, contentY, costFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.base_cost")));

                costPerLevelField = new EditBox(font, contentX + costFieldWidth + costGap, contentY, costFieldWidth,
                                fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.cost_per_level"));
                costPerLevelField.setMaxLength(5);
                costPerLevelField.setFilter(s -> s.matches("[0-9]*"));
                costPerLevelField.setValue(cachedCostPerLevel);
                costPerLevelField
                                .setHint(Component.translatable("bellamod.admin.ability.create_custom.cost_per_level"));
                costPerLevelField.setResponder(v -> cachedCostPerLevel = v);
                addRenderableWidget(costPerLevelField);
                fieldAreas.add(new FieldArea(contentX + costFieldWidth + costGap, contentY, costFieldWidth,
                                fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.cost_per_level")));
                contentY += rowSpacing;

                int descHeight = fieldHeight * 3;
                descriptionField = new MultilineEditBox(font, contentX, contentY, contentWidth, descHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.description"));
                descriptionField.setMaxLength(512);
                descriptionField.setValue(cachedDescription);
                addRenderableWidget(descriptionField);
                fieldAreas.add(new FieldArea(contentX, contentY, contentWidth, descHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.description")));
                contentY += descHeight + 20;

                int buttonSize = 20;
                int buttonSpacing = 6;
                int buttonsWidth = buttonSize * 2 + buttonSpacing;
                int buttonsX = leftPos + popupWidth - buttonsWidth - 12;
                int buttonY = topPos + popupHeight - buttonSize - 10;

                whitelistButton = new IconButton(leftPos + popupWidth - buttonSize - 12, topPos + 16, buttonSize,
                                buttonSize,
                                Component.translatable("bellamod.admin.ability.create_custom.open_whitelist"),
                                () -> {
                                        cacheCurrentValues();
                                        Minecraft.getInstance().setScreen(
                                                        new WhitelistSelectionScreen(this, selectedPlayers,
                                                                        whitelistMode,
                                                                        (uuids, mode) -> {
                                                                                this.selectedPlayers = new ArrayList<>(
                                                                                                uuids);
                                                                                this.whitelistMode = mode;
                                                                        }));
                                },
                                new ItemStack(Items.WRITABLE_BOOK));
                addRenderableWidget(whitelistButton);

                cancelButton = new IconButton(buttonsX, buttonY, buttonSize, buttonSize,
                                Component.translatable("bellamod.gui.cancel"),
                                this::onClose, new ItemStack(Items.BARRIER));
                addRenderableWidget(cancelButton);

                Component createLabel = isEdit ? Component.translatable("bellamod.gui.save")
                                : Component.translatable("bellamod.admin.ability.create_custom.create");
                createButton = new IconButton(buttonsX + buttonSize + buttonSpacing, buttonY, buttonSize, buttonSize,
                                createLabel,
                                this::createAbility, new ItemStack(Items.EMERALD));
                addRenderableWidget(createButton);

                updateSlugFromName();
        }

        private void cacheCurrentValues() {
                if (nameField != null) {
                        cachedName = nameField.getValue();
                }
                if (descriptionField != null) {
                        cachedDescription = descriptionField.getValue();
                }
                if (typeButton != null) {
                        cachedType = typeButton.getValue();
                }
                if (strengthPerLevelField != null) {
                        cachedStr = strengthPerLevelField.getValue();
                }
                if (agilityPerLevelField != null) {
                        cachedAgi = agilityPerLevelField.getValue();
                }
                if (intelligencePerLevelField != null) {
                        cachedInt = intelligencePerLevelField.getValue();
                }
                if (baseCostField != null) {
                        cachedBaseCost = baseCostField.getValue();
                }
                if (costPerLevelField != null) {
                        cachedCostPerLevel = costPerLevelField.getValue();
                }
                if (maxLevelField != null) {
                        cachedMaxLevel = maxLevelField.getValue();
                }
                if (abilityCostField != null) {
                        cachedAbilityCost = abilityCostField.getValue();
                }
        }

        private void createAbility() {
                errorMessage = null;

                String name = nameField.getValue().trim();
                if (name.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.ability.create_custom.error.no_name")
                                        .getString();
                        return;
                }

                // Only sluggify the ID (strips formatting), preserve formatting in
                // name/description
                String generatedSlug = TextSanitizer.slugify(name);
                if (generatedSlug.isEmpty()) {
                        generatedSlug = idField.getValue().trim();
                }
                if (generatedSlug.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.ability.create_custom.error.no_id")
                                        .getString();
                        return;
                }
                if (!isEdit) {
                        idField.setValue(generatedSlug);
                }

                // Preserve all formatting codes - normalize & to § but keep existing § codes
                String description = TextSanitizer.colorizeLegacy(descriptionField.getValue().trim());
                AbilityType type = typeButton.getValue();
                String coloredName = TextSanitizer.colorizeLegacy(name);

                int strengthPerLevel = parseInt(strengthPerLevelField.getValue(), 0);
                int agilityPerLevel = parseInt(agilityPerLevelField.getValue(), 0);
                int intelligencePerLevel = parseInt(intelligencePerLevelField.getValue(), 0);

                int baseCost = parseInt(baseCostField.getValue(), 1);
                if (baseCost < 0) {
                        errorMessage = Component.translatable("bellamod.admin.ability.create_custom.error.invalid_cost")
                                        .getString();
                        return;
                }

                int costPerLevel = parseInt(costPerLevelField.getValue(), 1);
                if (costPerLevel < 0) {
                        errorMessage = Component.translatable("bellamod.admin.ability.create_custom.error.invalid_cost")
                                        .getString();
                        return;
                }

                String rawMaxLevel = maxLevelField.getValue().trim();
                if (rawMaxLevel.isEmpty()) {
                        errorMessage = Component
                                        .translatable("bellamod.admin.ability.create_custom.error.invalid_level")
                                        .getString();
                        return;
                }
                int maxLevel = parseInt(rawMaxLevel, -1);
                if (maxLevel < 1 || maxLevel > 5) {
                        errorMessage = Component
                                        .translatable("bellamod.admin.ability.create_custom.error.invalid_level")
                                        .getString();
                        return;
                }

                int abilityCost = parseInt(abilityCostField.getValue(), 0);
                if (abilityCost < 0) {
                        errorMessage = Component
                                        .translatable("bellamod.admin.ability.create_custom.error.invalid_ability_cost")
                                        .getString();
                        return;
                }

                List<String> whitelist = selectedPlayers.stream().map(UUID::toString).toList();

                if (isEdit) {
                        if (editTemplateId == null || editTemplateId.isBlank()) {
                                errorMessage = Component
                                                .translatable("bellamod.admin.ability.create_custom.error.no_id")
                                                .getString();
                                return;
                        }
                        UpdateCustomAbilityPacket packet = new UpdateCustomAbilityPacket(editTemplateId, coloredName,
                                        description, type, strengthPerLevel, agilityPerLevel, intelligencePerLevel,
                                        baseCost,
                                        costPerLevel, maxLevel, abilityCost, whitelist, whitelistMode);
                        NetworkHandler.sendToServer(packet);
                } else {
                        CreateCustomAbilityPacket packet = new CreateCustomAbilityPacket(
                                        targetPlayerUUID, generatedSlug, coloredName, description, type,
                                        strengthPerLevel, agilityPerLevel, intelligencePerLevel,
                                        baseCost, costPerLevel, maxLevel, abilityCost, whitelist, whitelistMode);
                        NetworkHandler.sendToServer(packet);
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

        private void updateSlugFromName() {
                if (isEdit || nameField == null || idField == null) {
                        return;
                }
                String slug = TextSanitizer.slugify(nameField.getValue());
                idField.setValue(slug);
        }

        @Override
        public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                renderBackground(g);

                int bgColor = 0xFF2B2B2B;
                int borderColor = 0xFF000000;
                g.fill(leftPos, topPos, leftPos + popupWidth, topPos + popupHeight, borderColor);
                g.fill(leftPos + 1, topPos + 1, leftPos + popupWidth - 1, topPos + popupHeight - 1, bgColor);

                g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

                int contentAreaTop = topPos + 44;
                int contentAreaBottom = topPos + popupHeight - 60;
                g.enableScissor(leftPos + 8, contentAreaTop, leftPos + popupWidth - 8, contentAreaBottom);

                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.name"),
                                nameField.getX(), nameField.getY() - 10);
                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.id"), idField.getX(),
                                idField.getY() - 10);
                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.type"),
                                typeButton.getX(), typeButton.getY() - 10);
                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.max_level"),
                                maxLevelField.getX(), maxLevelField.getY() - 10);
                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.ability_cost"),
                                abilityCostField.getX(), abilityCostField.getY() - 10);
                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.modifiers_per_level"),
                                strengthPerLevelField.getX(), strengthPerLevelField.getY() - 12);
                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.cost"),
                                baseCostField.getX(), baseCostField.getY() - 12);
                drawLabel(g, Component.translatable("bellamod.admin.ability.create_custom.description"),
                                descriptionField.getX(), descriptionField.getY() - 12);

                g.disableScissor();

                if (errorMessage != null) {
                        int errorY = topPos + popupHeight - 50;
                        int errorWidth = font.width(errorMessage);
                        int errorX = leftPos + (popupWidth - errorWidth) / 2;
                        g.fill(errorX - 2, errorY - 1, errorX + errorWidth + 2, errorY + 9, 0xCC000000);
                        g.drawString(font, errorMessage, errorX, errorY, 0xFFFF5555, false);
                }

                super.render(g, mouseX, mouseY, partialTick);

                for (FieldArea area : fieldAreas) {
                        if (mouseX >= area.x && mouseX <= area.x + area.w && mouseY >= area.y
                                        && mouseY <= area.y + area.h) {
                                g.renderTooltip(font, area.tooltip, mouseX, mouseY);
                                break;
                        }
                }
        }

        @Override
        public void onClose() {
                Minecraft.getInstance().setScreen(parent);
        }

        @Override
        public boolean isPauseScreen() {
                return false;
        }

        private void drawLabel(GuiGraphics g, Component text, int x, int y) {
                g.drawString(font, text, x, y, LABEL_COLOR, false);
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
