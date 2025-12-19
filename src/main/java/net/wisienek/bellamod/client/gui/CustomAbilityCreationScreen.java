package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.CreateCustomAbilityPacket;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomAbilityCreationScreen extends Screen {

        private static final int POPUP_WIDTH = 400;
        private static final int POPUP_HEIGHT = 410;

        private final Screen parent;
        private final UUID targetPlayerUUID;

        private int leftPos;
        private int topPos;

        private EditBox idField;
        private EditBox nameField;
        private MultilineEditBox descriptionField;
        private CycleButton<AbilityType> typeButton;
        private EditBox strengthPerLevelField;
        private EditBox agilityPerLevelField;
        private EditBox intelligencePerLevelField;
        private EditBox baseCostField;
        private EditBox costPerLevelField;
        private EditBox levelField;
        private EditBox abilityCostField;
        private EditBox whitelistField;

        private Button createButton;
        private Button cancelButton;
        private String errorMessage = null;
        private final List<FieldArea> fieldAreas = new ArrayList<>();

        public CustomAbilityCreationScreen(Screen parent, UUID targetPlayerUUID) {
                super(Component.translatable("bellamod.admin.ability.create_custom.title"));
                this.parent = parent;
                this.targetPlayerUUID = targetPlayerUUID;
        }

        @Override
        protected void init() {
                super.init();
                Minecraft mc = Minecraft.getInstance();
                this.leftPos = (mc.getWindow().getGuiScaledWidth() - POPUP_WIDTH) / 2;
                this.topPos = (mc.getWindow().getGuiScaledHeight() - POPUP_HEIGHT) / 2;

                int x = leftPos + 10;
                int y = topPos + 30;
                int fieldWidth = POPUP_WIDTH - 40;
                int fieldHeight = 18;
                int spacing = 24;

                idField = new EditBox(font, x, y, fieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.id"));
                idField.setMaxLength(64);
                idField.setHint(Component.translatable("bellamod.admin.ability.create_custom.id.hint"));
                addRenderableWidget(idField);
                fieldAreas.add(new FieldArea(x, y, fieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.id.hint")));
                y += spacing;

                nameField = new EditBox(font, x, y, fieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.name"));
                nameField.setMaxLength(64);
                nameField.setHint(Component.translatable("bellamod.admin.ability.create_custom.name"));
                addRenderableWidget(nameField);
                fieldAreas.add(new FieldArea(x, y, fieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.name")));
                y += spacing;

                int descHeight = fieldHeight * 3;
                descriptionField = new MultilineEditBox(font, x, y, fieldWidth, descHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.description"));
                descriptionField.setMaxLength(512);
                addRenderableWidget(descriptionField);
                fieldAreas.add(new FieldArea(x, y, fieldWidth, descHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.description")));
                y += descHeight + 8;

                typeButton = CycleButton
                                .<AbilityType>builder(
                                                type -> Component.translatable(
                                                                "bellamod.ability.type." + type.name().toLowerCase()))
                                .withValues(AbilityType.values())
                                .withInitialValue(AbilityType.OFFENSIVE)
                                .create(x, y, fieldWidth, fieldHeight,
                                                Component.translatable("bellamod.admin.ability.create_custom.type"),
                                                (button, type) -> {
                                                });
                addRenderableWidget(typeButton);
                fieldAreas.add(new FieldArea(x, y, fieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.type")));
                y += spacing;

                int statFieldWidth = (fieldWidth - 10) / 3;
                strengthPerLevelField = new EditBox(font, x, y, statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.strength_per_level"));
                strengthPerLevelField.setMaxLength(5);
                strengthPerLevelField.setFilter(s -> s.matches("-?[0-9]*"));
                strengthPerLevelField.setValue("0");
                strengthPerLevelField.setHint(
                                Component.translatable("bellamod.admin.ability.create_custom.strength_per_level"));
                addRenderableWidget(strengthPerLevelField);
                fieldAreas.add(new FieldArea(x, y, statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.strength_per_level")));

                agilityPerLevelField = new EditBox(font, x + statFieldWidth + 5, y, statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.agility_per_level"));
                agilityPerLevelField.setMaxLength(5);
                agilityPerLevelField.setFilter(s -> s.matches("-?[0-9]*"));
                agilityPerLevelField.setValue("0");
                agilityPerLevelField
                                .setHint(Component.translatable(
                                                "bellamod.admin.ability.create_custom.agility_per_level"));
                addRenderableWidget(agilityPerLevelField);
                fieldAreas.add(new FieldArea(x + statFieldWidth + 5, y, statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.agility_per_level")));

                intelligencePerLevelField = new EditBox(font, x + (statFieldWidth + 5) * 2, y, statFieldWidth,
                                fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.intelligence_per_level"));
                intelligencePerLevelField.setMaxLength(5);
                intelligencePerLevelField.setFilter(s -> s.matches("-?[0-9]*"));
                intelligencePerLevelField.setValue("0");
                intelligencePerLevelField
                                .setHint(Component.translatable(
                                                "bellamod.admin.ability.create_custom.intelligence_per_level"));
                addRenderableWidget(intelligencePerLevelField);
                fieldAreas.add(new FieldArea(x + (statFieldWidth + 5) * 2, y, statFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.intelligence_per_level")));
                y += spacing;

                int costFieldWidth = (fieldWidth - 10) / 2;
                baseCostField = new EditBox(font, x, y, costFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.base_cost"));
                baseCostField.setMaxLength(5);
                baseCostField.setFilter(s -> s.matches("[0-9]*"));
                baseCostField.setValue("1");
                baseCostField.setHint(Component.translatable("bellamod.admin.ability.create_custom.base_cost"));
                addRenderableWidget(baseCostField);
                fieldAreas.add(new FieldArea(x, y, costFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.base_cost")));

                costPerLevelField = new EditBox(font, x + costFieldWidth + 5, y, costFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.cost_per_level"));
                costPerLevelField.setMaxLength(5);
                costPerLevelField.setFilter(s -> s.matches("[0-9]*"));
                costPerLevelField.setValue("1");
                costPerLevelField
                                .setHint(Component.translatable("bellamod.admin.ability.create_custom.cost_per_level"));
                addRenderableWidget(costPerLevelField);
                fieldAreas.add(new FieldArea(x + costFieldWidth + 5, y, costFieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.cost_per_level")));
                y += spacing;

                levelField = new EditBox(font, x, y, 80, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.level"));
                levelField.setMaxLength(1);
                levelField.setFilter(s -> s.matches("[1-5]"));
                levelField.setValue("1");
                levelField.setHint(Component.translatable("bellamod.admin.ability.create_custom.level"));
                addRenderableWidget(levelField);
                fieldAreas.add(new FieldArea(x, y, 80, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.level")));
                y += spacing;

                abilityCostField = new EditBox(font, x, y, 80, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.ability_cost"));
                abilityCostField.setMaxLength(5);
                abilityCostField.setFilter(s -> s.matches("[0-9]*"));
                abilityCostField.setValue("0");
                abilityCostField.setHint(Component.translatable("bellamod.admin.ability.create_custom.ability_cost"));
                addRenderableWidget(abilityCostField);
                fieldAreas.add(new FieldArea(x, y, 80, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.ability_cost")));
                y += spacing;

                whitelistField = new EditBox(font, x, y, fieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.whitelist"));
                whitelistField.setMaxLength(512);
                whitelistField.setHint(Component.translatable("bellamod.admin.ability.create_custom.whitelist.hint"));
                addRenderableWidget(whitelistField);
                fieldAreas.add(new FieldArea(x, y, fieldWidth, fieldHeight,
                                Component.translatable("bellamod.admin.ability.create_custom.whitelist.hint")));
                y += spacing + 10;

                int buttonWidth = 80;
                int buttonSpacing = 10;
                int buttonY = topPos + POPUP_HEIGHT - 30;

                cancelButton = Button.builder(Component.translatable("bellamod.gui.cancel"), b -> onClose())
                                .bounds(x, buttonY, buttonWidth, 20)
                                .build();
                addRenderableWidget(cancelButton);

                createButton = Button
                                .builder(Component.translatable("bellamod.admin.ability.create_custom.create"),
                                                b -> createAbility())
                                .bounds(x + buttonWidth + buttonSpacing, buttonY, buttonWidth, 20)
                                .build();
                addRenderableWidget(createButton);
        }

        private void createAbility() {
                errorMessage = null;

                String id = idField.getValue().trim();
                if (id.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.ability.create_custom.error.no_id")
                                        .getString();
                        return;
                }

                String name = nameField.getValue().trim();
                if (name.isEmpty()) {
                        errorMessage = Component.translatable("bellamod.admin.ability.create_custom.error.no_name")
                                        .getString();
                        return;
                }

                String description = descriptionField.getValue().trim();
                AbilityType type = typeButton.getValue();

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

                int level = parseInt(levelField.getValue(), 1);
                if (level < 1 || level > 5) {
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

                // Parse whitelist (comma-separated player names or UUIDs)
                String whitelistText = whitelistField.getValue().trim();
                List<String> whitelist = new ArrayList<>();
                if (!whitelistText.isEmpty()) {
                        String[] parts = whitelistText.split(",");
                        for (String part : parts) {
                                String trimmed = part.trim();
                                if (!trimmed.isEmpty()) {
                                        whitelist.add(trimmed);
                                }
                        }
                }

                CreateCustomAbilityPacket packet = new CreateCustomAbilityPacket(
                                targetPlayerUUID, id, name, description, type,
                                strengthPerLevel, agilityPerLevel, intelligencePerLevel,
                                baseCost, costPerLevel, level, abilityCost, whitelist);
                NetworkHandler.sendToServer(packet);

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
                g.fill(leftPos, topPos, leftPos + POPUP_WIDTH, topPos + POPUP_HEIGHT, borderColor);
                g.fill(leftPos + 1, topPos + 1, leftPos + POPUP_WIDTH - 1, topPos + POPUP_HEIGHT - 1, bgColor);

                g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

                int x = leftPos + 10;
                int y = topPos + 30;
                int spacing = 24;
                int fieldHeight = 18;
                int descHeight = fieldHeight * 3;

                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.id"), x, y - 10,
                                0xA0A0A0,
                                false);
                y += spacing;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.name"), x, y - 10,
                                0xA0A0A0,
                                false);
                y += spacing;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.description"), x,
                                y - 10,
                                0xA0A0A0, false);
                y += descHeight + 8;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.type"), x, y - 10,
                                0xA0A0A0,
                                false);
                y += spacing;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.modifiers_per_level"),
                                x,
                                y - 10, 0xA0A0A0, false);
                y += spacing;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.cost"), x, y - 10,
                                0xA0A0A0,
                                false);
                y += spacing;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.level"), x, y - 10,
                                0xA0A0A0,
                                false);
                y += spacing;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.ability_cost"), x,
                                y - 10,
                                0xA0A0A0, false);
                y += spacing;
                g.drawString(font, Component.translatable("bellamod.admin.ability.create_custom.whitelist"), x, y - 10,
                                0xA0A0A0, false);

                if (errorMessage != null) {
                        int errorY = topPos + POPUP_HEIGHT - 50;
                        int errorWidth = font.width(errorMessage);
                        int errorX = leftPos + (POPUP_WIDTH - errorWidth) / 2;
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
