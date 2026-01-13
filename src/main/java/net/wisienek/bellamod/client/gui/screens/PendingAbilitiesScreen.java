package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientPendingAbilitiesCache;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.network.packets.AdminActionPacket;
import net.wisienek.bellamod.network.packets.RequestAdminPanelPacket;
import net.wisienek.bellamod.network.packets.RequestPendingAbilitiesPacket;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.stream.Collectors;

public class PendingAbilitiesScreen extends Screen {

    private static final int BASE_POPUP_WIDTH = 500;
    private static final int BASE_POPUP_HEIGHT = 350;

    private final Screen parent;
    private final int leftPos;
    private final int topPos;
    private final int popupWidth;
    private final int popupHeight;

    private List<ClientPendingAbilitiesCache.PendingAbility> pendingAbilities = new ArrayList<>();
    private Map<UUID, List<ClientPendingAbilitiesCache.PendingAbility>> groupedByPlayer = new HashMap<>();
    private final List<Button> abilityButtons = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ITEM_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private int listBottom;
    private boolean dataRequested = false;

    public PendingAbilitiesScreen(Screen parent) {
        super(Component.translatable("bellamod.admin.pending_abilities.title"));
        this.parent = parent;
        this.popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
        this.popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
        this.leftPos = GuiScaleHelper.centerX(popupWidth);
        this.topPos = GuiScaleHelper.centerY(popupHeight);
        this.listBottom = popupHeight - 60;
    }

    @Override
    protected void init() {
        super.init();

        if (!dataRequested) {
            dataRequested = true;
            NetworkHandler.sendToServer(new RequestPendingAbilitiesPacket());
        }

        updatePendingAbilities();
        updateAbilityButtons();

        Button closeButton = Button.builder(Component.translatable("bellamod.gui.close"), b -> onClose())
                .bounds(leftPos + popupWidth - 70, topPos + popupHeight - 25, 60, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.close")))
                .build();
        addRenderableWidget(closeButton);

        // Bulk approve/reject buttons
        Button approveAllBtn = Button.builder(
                Component.translatable("bellamod.admin.pending_abilities.approve_all"),
                b -> approveAll())
                .bounds(leftPos + 10, topPos + popupHeight - 25, 100, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.admin.pending_abilities.approve_all.tooltip")))
                .build();
        approveAllBtn.setFGColor(0xFF55FF55);
        addRenderableWidget(approveAllBtn);

        Button rejectAllBtn = Button.builder(
                Component.translatable("bellamod.admin.pending_abilities.reject_all"),
                b -> rejectAll())
                .bounds(leftPos + 120, topPos + popupHeight - 25, 100, 18)
                .tooltip(Tooltip.create(Component.translatable("bellamod.admin.pending_abilities.reject_all.tooltip")))
                .build();
        rejectAllBtn.setFGColor(0xFFFF5555);
        addRenderableWidget(rejectAllBtn);
    }

    @Override
    public void tick() {
        super.tick();
        List<ClientPendingAbilitiesCache.PendingAbility> current = ClientPendingAbilitiesCache.get();
        if (current.size() != pendingAbilities.size()) {
            updatePendingAbilities();
        }
    }

    private void updatePendingAbilities() {
        pendingAbilities = new ArrayList<>(ClientPendingAbilitiesCache.get());
        groupedByPlayer.clear();

        for (ClientPendingAbilitiesCache.PendingAbility ability : pendingAbilities) {
            groupedByPlayer.computeIfAbsent(ability.playerUUID(), k -> new ArrayList<>()).add(ability);
        }

        updateAbilityButtons();
    }

    private void approveAll() {
        for (ClientPendingAbilitiesCache.PendingAbility ability : pendingAbilities) {
            NetworkHandler.sendToServer(new AdminActionPacket(ability.playerUUID(),
                    AdminActionPacket.ActionType.APPROVE_ABILITY, ability.abilityId(), 0));
        }
        onClose();
    }

    private void rejectAll() {
        for (ClientPendingAbilitiesCache.PendingAbility ability : pendingAbilities) {
            NetworkHandler.sendToServer(new AdminActionPacket(ability.playerUUID(),
                    AdminActionPacket.ActionType.REJECT_ABILITY, ability.abilityId(), 0));
        }
        onClose();
    }

    private void updateAbilityButtons() {
        // Remove old buttons
        for (Button btn : abilityButtons) {
            removeWidget(btn);
        }
        abilityButtons.clear();

        int buttonX = leftPos + popupWidth - 10 - 50;
        int buttonWidth = 20;
        int buttonSpacing = 5;
        int buttonHeight = 14;

        List<UUID> sortedPlayers = groupedByPlayer.keySet().stream()
                .sorted(Comparator.comparing(uuid -> {
                    List<ClientPendingAbilitiesCache.PendingAbility> abilities = groupedByPlayer.get(uuid);
                    String name = abilities.get(0).playerName();
                    return name.isEmpty() ? uuid.toString() : name;
                }))
                .collect(Collectors.toList());

        int y = topPos + LIST_TOP - scrollOffset;
        for (UUID playerUUID : sortedPlayers) {
            y += ITEM_HEIGHT; // Skip player name

            List<ClientPendingAbilitiesCache.PendingAbility> playerAbilities = groupedByPlayer.get(playerUUID);
            for (ClientPendingAbilitiesCache.PendingAbility ability : playerAbilities) {
                if (y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + listBottom) {
                    int buttonY = y + 3;

                    // Approve button
                    Button approveBtn = Button
                            .builder(Component.translatable("bellamod.admin.stats.approve_button"),
                                    b -> {
                                        NetworkHandler.sendToServer(new AdminActionPacket(ability.playerUUID(),
                                                AdminActionPacket.ActionType.APPROVE_ABILITY, ability.abilityId(), 0));
                                        updatePendingAbilities();
                                    })
                            .bounds(buttonX, buttonY, buttonWidth, buttonHeight)
                            .tooltip(Tooltip.create(Component.translatable("bellamod.admin.stats.approve_ability")))
                            .build();
                    approveBtn.setFGColor(0xFF55FF55);
                    addRenderableWidget(approveBtn);
                    abilityButtons.add(approveBtn);

                    // Reject button
                    Button rejectBtn = Button
                            .builder(Component.translatable("bellamod.admin.stats.reject_button"),
                                    b -> {
                                        NetworkHandler.sendToServer(new AdminActionPacket(ability.playerUUID(),
                                                AdminActionPacket.ActionType.REJECT_ABILITY, ability.abilityId(), 0));
                                        updatePendingAbilities();
                                    })
                            .bounds(buttonX + buttonWidth + buttonSpacing, buttonY, buttonWidth, buttonHeight)
                            .tooltip(Tooltip.create(Component.translatable("bellamod.admin.stats.reject_ability")))
                            .build();
                    rejectBtn.setFGColor(0xFFFF5555);
                    addRenderableWidget(rejectBtn);
                    abilityButtons.add(rejectBtn);
                }
                y += ITEM_HEIGHT;
            }
            y += 5; // Spacing between players
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int borderThickness = 3;
        int goldColor = 0xFFFFD700;
        int darkGoldColor = 0xFFB8860B;

        g.fill(leftPos - borderThickness, topPos - borderThickness,
                leftPos + popupWidth + borderThickness, topPos, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos + popupHeight,
                leftPos + popupWidth + borderThickness, topPos + popupHeight + borderThickness, darkGoldColor);
        g.fill(leftPos - borderThickness, topPos,
                leftPos, topPos + popupHeight, darkGoldColor);
        g.fill(leftPos + popupWidth, topPos,
                leftPos + popupWidth + borderThickness, topPos + popupHeight, darkGoldColor);

        g.fill(leftPos - borderThickness + 1, topPos - borderThickness + 1,
                leftPos + popupWidth + borderThickness - 1, topPos + 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + popupHeight - 1,
                leftPos + popupWidth + borderThickness - 1, topPos + popupHeight + borderThickness - 1, goldColor);
        g.fill(leftPos - borderThickness + 1, topPos + 1,
                leftPos + 1, topPos + popupHeight - 1, goldColor);
        g.fill(leftPos + popupWidth - 1, topPos + 1,
                leftPos + popupWidth + borderThickness - 1, topPos + popupHeight - 1, goldColor);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + popupWidth, topPos + popupHeight, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + popupWidth - 1, topPos + popupHeight - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        String countText = Component.translatable("bellamod.admin.pending_abilities.count", pendingAbilities.size())
                .getString();
        g.drawString(font, countText, leftPos + popupWidth - 10 - font.width(countText), topPos + 10, 0xAAAAAA, false);

        g.enableScissor(leftPos + 8, topPos + LIST_TOP, leftPos + popupWidth - 8, topPos + listBottom);

        int y = topPos + LIST_TOP - scrollOffset;
        int buttonX = leftPos + popupWidth - 10 - 50;
        int nameMaxWidth = buttonX - leftPos - 20;

        if (groupedByPlayer.isEmpty()) {
            String message = Component.translatable("bellamod.admin.pending_abilities.none").getString();
            g.drawString(font, message, leftPos + 10, topPos + LIST_TOP + 10, 0xAAAAAA, false);
        } else {
            List<UUID> sortedPlayers = groupedByPlayer.keySet().stream()
                    .sorted(Comparator.comparing(uuid -> {
                        List<ClientPendingAbilitiesCache.PendingAbility> abilities = groupedByPlayer.get(uuid);
                        String name = abilities.get(0).playerName();
                        return name.isEmpty() ? uuid.toString() : name;
                    }))
                    .collect(Collectors.toList());

            for (UUID playerUUID : sortedPlayers) {
                List<ClientPendingAbilitiesCache.PendingAbility> playerAbilities = groupedByPlayer.get(playerUUID);
                String playerName = playerAbilities.get(0).playerName();
                if (playerName.isEmpty()) {
                    playerName = playerUUID.toString();
                }

                // Render player name (clickable)
                boolean playerHovered = mouseX >= leftPos + 10 && mouseX < leftPos + nameMaxWidth &&
                        mouseY >= y && mouseY < y + ITEM_HEIGHT;
                if (playerHovered) {
                    g.fill(leftPos + 8, y, leftPos + nameMaxWidth, y + ITEM_HEIGHT, 0x33FFFFFF);
                }
                g.drawString(font, Component.literal("§l" + playerName), leftPos + 10, y + 4, 0xFF55AAFF, false);
                y += ITEM_HEIGHT;

                // Render abilities for this player
                for (ClientPendingAbilitiesCache.PendingAbility ability : playerAbilities) {
                    if (y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + listBottom) {
                        renderAbilityEntry(g, ability, leftPos + 20, y, mouseX, mouseY, nameMaxWidth - 10);
                    }
                    y += ITEM_HEIGHT;
                }
                y += 5; // Spacing between players
            }
        }

        g.disableScissor();

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderAbilityEntry(GuiGraphics g, ClientPendingAbilitiesCache.PendingAbility ability, int x, int y,
            int mouseX, int mouseY, int nameMaxWidth) {
        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        AbilityTemplate template = manager.get(ability.templateId());
        String name = template != null ? TextSanitizer.colorizeLegacy(template.getName()) : ability.templateId();

        boolean hovered = mouseX >= x && mouseX < x + nameMaxWidth && mouseY >= y && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, x + nameMaxWidth, y + ITEM_HEIGHT, 0x33FFFFFF);
        }

        String displayName = name + " (Level " + ability.level() + ")";
        int nameWidth = font.width(displayName);
        if (nameWidth > nameMaxWidth) {
            displayName = font.plainSubstrByWidth(displayName, nameMaxWidth - 10) + "...";
        }
        g.drawString(font, displayName, x, y + 4, 0xFFFFFF55, false);

        // Show tooltip on hover
        if (hovered && template != null) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(template.getName())));
            if (template.getDescription() != null && !template.getDescription().isEmpty()) {
                tooltip.add(Component.literal(" "));
                for (String line : template.getDescription().split("\n")) {
                    tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(line)));
                }
            }
            g.renderTooltip(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;

        int nameMaxWidth = leftPos + popupWidth - 10 - 50 - leftPos - 20;

        List<UUID> sortedPlayers = groupedByPlayer.keySet().stream()
                .sorted(Comparator.comparing(uuid -> {
                    List<ClientPendingAbilitiesCache.PendingAbility> abilities = groupedByPlayer.get(uuid);
                    String name = abilities.get(0).playerName();
                    return name.isEmpty() ? uuid.toString() : name;
                }))
                .collect(Collectors.toList());

        int currentY = topPos + LIST_TOP - scrollOffset;
        for (UUID playerUUID : sortedPlayers) {
            if (mouseY >= currentY && mouseY < currentY + ITEM_HEIGHT &&
                    mouseX >= leftPos + 10 && mouseX < leftPos + nameMaxWidth) {
                // Clicked on player name - open admin panel
                NetworkHandler.sendToServer(new RequestAdminPanelPacket(playerUUID));
                onClose();
                return true;
            }
            currentY += ITEM_HEIGHT;

            List<ClientPendingAbilitiesCache.PendingAbility> playerAbilities = groupedByPlayer.get(playerUUID);
            currentY += playerAbilities.size() * ITEM_HEIGHT;
            currentY += 5; // Spacing between players
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= leftPos + 8 && mouseX < leftPos + popupWidth - 8 &&
                mouseY >= topPos + LIST_TOP && mouseY < topPos + listBottom) {
            int totalHeight = calculateTotalHeight();
            int maxScroll = Math.max(0, totalHeight - (listBottom - LIST_TOP));
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * 10));
            updateAbilityButtons();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private int calculateTotalHeight() {
        int height = 0;
        for (List<ClientPendingAbilitiesCache.PendingAbility> abilities : groupedByPlayer.values()) {
            height += ITEM_HEIGHT; // Player name
            height += abilities.size() * ITEM_HEIGHT; // Abilities
            height += 5; // Spacing
        }
        return height;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
