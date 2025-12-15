package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AbilitySelectionScreen extends Screen {

    private static final int POPUP_WIDTH = 300;
    private static final int POPUP_HEIGHT = 200;

    private final Screen parent;
    private final int leftPos;
    private final int topPos;

    private EditBox filterBox;
    private List<AbilityEntry> availableAbilities = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ITEM_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private static final int LIST_BOTTOM = POPUP_HEIGHT - 30;

    public AbilitySelectionScreen(Screen parent) {
        super(Component.translatable("bellamod.ability.selection.title"));
        this.parent = parent;
        Minecraft mc = Minecraft.getInstance();
        this.leftPos = (mc.getWindow().getGuiScaledWidth() - POPUP_WIDTH) / 2;
        this.topPos = (mc.getWindow().getGuiScaledHeight() - POPUP_HEIGHT) / 2;
    }

    @Override
    protected void init() {
        super.init();

        filterBox = new EditBox(Minecraft.getInstance().font, leftPos + 10, topPos + 30, POPUP_WIDTH - 20, 18,
                Component.translatable("bellamod.ability.selection.filter"));
        filterBox.setMaxLength(256);
        filterBox.setResponder(text -> updateFilteredAbilities());
        addRenderableWidget(filterBox);

        Button closeButton = Button.builder(Component.translatable("bellamod.gui.close"), b -> onClose())
                .bounds(leftPos + POPUP_WIDTH - 70, topPos + POPUP_HEIGHT - 25, 60, 18).build();
        addRenderableWidget(closeButton);

        updateAvailableAbilities();
        updateFilteredAbilities();
    }

    private void updateAvailableAbilities() {
        availableAbilities.clear();
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        if (data == null)
            return;

        List<CharacterAbility> playerAbilities = data.getAbilities();
        if (playerAbilities == null)
            playerAbilities = List.of();

        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        for (AbilityTemplate template : manager.getAll()) {
            CharacterAbility existing = playerAbilities.stream()
                    .filter(a -> template.getId().equals(getTemplateId(a)))
                    .findFirst()
                    .orElse(null);

            if (existing != null) {
                int currentLevel = getLevel(existing);
                if (currentLevel < 5) {
                    int nextLevel = currentLevel + 1;
                    int cost = template.calculateCost(nextLevel);
                    availableAbilities.add(new AbilityEntry(template, existing, nextLevel, cost, true));
                }
            } else {
                int cost = template.calculateCost(1);
                availableAbilities.add(new AbilityEntry(template, null, 1, cost, false));
            }
        }

        availableAbilities.sort(Comparator.comparing(e -> e.template.getName().toLowerCase()));
    }

    private void updateFilteredAbilities() {
    }

    private String getTemplateId(CharacterAbility ability) {
        try {
            return (String) ability.getClass().getMethod("getTemplateId").invoke(ability);
        } catch (Exception e) {
            return "";
        }
    }

    private int getLevel(CharacterAbility ability) {
        try {
            return (int) ability.getClass().getMethod("getLevel").invoke(ability);
        } catch (Exception e) {
            return 1;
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

        String filterText = filterBox.getValue().toLowerCase();
        List<AbilityEntry> filtered = availableAbilities.stream()
                .filter(e -> {
                    if (filterText.isEmpty())
                        return true;
                    String name = e.template.getName().toLowerCase();
                    String desc = e.template.getDescription().toLowerCase();
                    return name.contains(filterText) || desc.contains(filterText);
                })
                .collect(Collectors.toList());

        g.enableScissor(leftPos + 8, topPos + LIST_TOP, leftPos + POPUP_WIDTH - 8, topPos + LIST_BOTTOM);

        int y = topPos + LIST_TOP - scrollOffset;
        for (AbilityEntry entry : filtered) {
            if (y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + LIST_BOTTOM) {
                renderAbilityEntry(g, entry, leftPos + 10, y, mouseX, mouseY);
            }
            y += ITEM_HEIGHT;
        }

        g.disableScissor();

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderAbilityEntry(GuiGraphics g, AbilityEntry entry, int x, int y, int mouseX, int mouseY) {
        AbilityTemplate template = entry.template;
        boolean isLevelUp = entry.isLevelUp;
        int level = entry.level;
        int cost = entry.cost;

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availablePoints = data != null ? data.getAvailableSkillPoints() : 0;
        boolean canAfford = availablePoints >= cost;

        boolean hovered = mouseX >= x && mouseX < x + POPUP_WIDTH - 20 && mouseY >= y && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, x + POPUP_WIDTH - 20, y + ITEM_HEIGHT, 0x33FFFFFF);
        }

        String name = template.getName();
        if (isLevelUp) {
            name += " (Level " + level + ")";
        }
        int nameColor = canAfford ? 0xFFFFFF : 0xFF888888;
        g.drawString(font, name, x, y + 4, nameColor, false);

        String costText = cost + " PU";
        int costX = x + POPUP_WIDTH - 80;
        int costColor = canAfford ? 0xFF55FF55 : 0xFFFF5555;
        g.drawString(font, costText, costX, y + 4, costColor, false);

        if (hovered && !template.getDescription().isEmpty()) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal(template.getDescription()));
            if (isLevelUp) {
                tooltip.add(Component.translatable("bellamod.ability.selection.level_up"));
            }
            g.renderTooltip(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;

        if (button == 0) {
            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = availableAbilities.stream()
                    .filter(e -> {
                        if (filterText.isEmpty())
                            return true;
                        String name = e.template.getName().toLowerCase();
                        String desc = e.template.getDescription().toLowerCase();
                        return name.contains(filterText) || desc.contains(filterText);
                    })
                    .collect(Collectors.toList());

            int y = topPos + LIST_TOP - scrollOffset;
            for (AbilityEntry entry : filtered) {
                if (mouseY >= y && mouseY < y + ITEM_HEIGHT) {
                    if (mouseX >= leftPos + 10 && mouseX < leftPos + POPUP_WIDTH - 10) {
                        requestAbility(entry);
                        return true;
                    }
                }
                y += ITEM_HEIGHT;
            }
        }

        return false;
    }

    private void requestAbility(AbilityEntry entry) {
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        if (data == null)
            return;

        int availablePoints = data.getAvailableSkillPoints();
        if (availablePoints < entry.cost) {
            // Not enough points
            return;
        }

        // TODO: Send packet to server to request ability purchase/level up
        // For now, just close the screen
        onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= leftPos + 8 && mouseX < leftPos + POPUP_WIDTH - 8 &&
                mouseY >= topPos + LIST_TOP && mouseY < topPos + LIST_BOTTOM) {
            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = availableAbilities.stream()
                    .filter(e -> {
                        if (filterText.isEmpty())
                            return true;
                        String name = e.template.getName().toLowerCase();
                        String desc = e.template.getDescription().toLowerCase();
                        return name.contains(filterText) || desc.contains(filterText);
                    })
                    .collect(Collectors.toList());

            int maxScroll = Math.max(0, filtered.size() * ITEM_HEIGHT - (LIST_BOTTOM - LIST_TOP));
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * 10));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class AbilityEntry {
        final AbilityTemplate template;
        final CharacterAbility existing;
        final int level;
        final int cost;
        final boolean isLevelUp;

        AbilityEntry(AbilityTemplate template, CharacterAbility existing, int level, int cost, boolean isLevelUp) {
            this.template = template;
            this.existing = existing;
            this.level = level;
            this.cost = cost;
            this.isLevelUp = isLevelUp;
        }
    }
}
