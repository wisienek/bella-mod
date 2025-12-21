package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.AbilityRequestCache;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestAbilityPacket;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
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
    private AbilityEntry hoveredEntry = null;
    private int hoveredX = 0;
    private int hoveredY = 0;
    private String errorMessage = null;
    private int errorMessageTimer = 0;
    private Integer hoveredLegendColor = null;
    private int hoveredLegendX = 0;
    private int hoveredLegendY = 0;
    private Component cooldownLegendTooltip = null;
    private Integer activeLegendColor = null;

    private static final int LEGEND_SQUARE_SIZE = 12;
    private static final int LEGEND_SQUARE_SPACING = 14;
    private static final int LEGEND_MARGIN = 5;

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

        AbilityRequestCache.getInstance().clearExpired();

        filterBox = new EditBox(Minecraft.getInstance().font, leftPos + 10, topPos + 30, POPUP_WIDTH - 20, 18,
                Component.translatable("bellamod.ability.selection.filter"));
        filterBox.setMaxLength(256);
        filterBox.setResponder(text -> {
            scrollOffset = 0;
            updateFilteredAbilities();
        });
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
        if (data == null) {
            net.wisienek.bellamod.BellaMod.LOGGER.warn("No character data available for ability selection");
            return;
        }

        List<CharacterAbility> playerAbilities = data.getAbilities();
        if (playerAbilities == null)
            playerAbilities = List.of();

        AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
        Collection<AbilityTemplate> allTemplates = manager.getAll();

        LocalPlayer player = Minecraft.getInstance().player;
        UUID playerUUID = player != null ? player.getUUID() : null;

        net.wisienek.bellamod.BellaMod.LOGGER.info("Loading abilities: {} templates found", allTemplates.size());

        if (allTemplates.isEmpty()) {
            net.wisienek.bellamod.BellaMod.LOGGER
                    .warn("No ability templates loaded! Check if datapacks are loaded correctly.");
            return;
        }

        for (AbilityTemplate template : allTemplates) {
            if (template.isCustom() && playerUUID != null && !template.isWhitelisted(playerUUID)) {
                continue;
            }

            List<CharacterAbility> matchingAbilities = playerAbilities.stream()
                    .filter(a -> template.getId().equals(a.getTemplateId()))
                    .collect(Collectors.toList());

            CharacterAbility approvedAbility = matchingAbilities.stream()
                    .filter(a -> a.getStatus() == AbilityStatus.APPROVED)
                    .max(Comparator.comparingInt(CharacterAbility::getLevel))
                    .orElse(null);

            CharacterAbility pendingAbility = matchingAbilities.stream()
                    .filter(a -> a.getStatus() == AbilityStatus.PENDING)
                    .max(Comparator.comparingInt(CharacterAbility::getLevel))
                    .orElse(null);

            CharacterAbility rejectedAbility = matchingAbilities.stream()
                    .filter(a -> a.getStatus() == AbilityStatus.REJECTED)
                    .max(Comparator.comparingInt(CharacterAbility::getLevel))
                    .orElse(null);

            if (approvedAbility != null) {
                int currentLevel = approvedAbility.getLevel();
                // If there's a rejected ability at a higher level, show that instead
                if (rejectedAbility != null && rejectedAbility.getLevel() > currentLevel) {
                    int rejectedLevel = rejectedAbility.getLevel();
                    int cost = template.calculateCost(rejectedLevel);
                    availableAbilities
                            .add(new AbilityEntry(template, rejectedAbility, rejectedLevel, cost, false, true, false));
                } else if (currentLevel < 5) {
                    int nextLevel = currentLevel + 1;
                    int cost = template.calculateCost(nextLevel);
                    availableAbilities
                            .add(new AbilityEntry(template, approvedAbility, nextLevel, cost, true, false, false));
                }
            } else if (pendingAbility != null) {
                int pendingLevel = pendingAbility.getLevel();
                int cost = template.calculateCost(pendingLevel);
                availableAbilities.add(
                        new AbilityEntry(template, pendingAbility, pendingLevel, cost, false, false, true));
            } else if (rejectedAbility != null) {
                // Show the rejected ability at its actual level
                int rejectedLevel = rejectedAbility.getLevel();
                int cost = template.calculateCost(rejectedLevel);
                availableAbilities
                        .add(new AbilityEntry(template, rejectedAbility, rejectedLevel, cost, false, true, false));
            } else {
                int cost = template.calculateCost(1);
                availableAbilities.add(new AbilityEntry(template, null, 1, cost, false, false, false));
            }
        }

        availableAbilities.sort(
                Comparator.comparing(e -> TextSanitizer.stripLegacyFormatting(e.template.getName()).toLowerCase()));
        net.wisienek.bellamod.BellaMod.LOGGER.info("Available abilities: {} entries", availableAbilities.size());
    }

    private void updateFilteredAbilities() {
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + POPUP_WIDTH, topPos + POPUP_HEIGHT, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + POPUP_WIDTH - 1, topPos + POPUP_HEIGHT - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availablePoints = data != null ? data.getAvailableSkillPoints() : 0;
        String pointsText = Component.translatable("bellamod.ability.selection.points_available", availablePoints)
                .getString();
        int pointsTextX = leftPos + POPUP_WIDTH - font.width(pointsText) - 10;
        g.drawString(font, pointsText, pointsTextX, topPos + 10, 0xFFFFFF, false);

        String filterText = filterBox.getValue().toLowerCase();
        List<AbilityEntry> filtered = getFilteredAbilities(filterText);

        hoveredEntry = null;

        g.enableScissor(leftPos + 8, topPos + LIST_TOP, leftPos + POPUP_WIDTH - 8, topPos + LIST_BOTTOM);

        int y = topPos + LIST_TOP - scrollOffset;
        if (filtered.isEmpty()) {
            String message = availableAbilities.isEmpty()
                    ? Component.translatable("bellamod.ability.selection.no_abilities").getString()
                    : Component.translatable("bellamod.ability.selection.no_matches").getString();
            g.drawString(font, message, leftPos + 10, topPos + LIST_TOP + 10, 0xAAAAAA, false);
        } else {
            for (AbilityEntry entry : filtered) {
                if (y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + LIST_BOTTOM) {
                    renderAbilityEntry(g, entry, leftPos + 10, y, mouseX, mouseY);
                }
                y += ITEM_HEIGHT;
            }
        }

        g.disableScissor();

        renderLegend(g, mouseX, mouseY);

        if (errorMessage != null && errorMessageTimer > 0) {
            int errorY = topPos + POPUP_HEIGHT - 45;
            int errorWidth = font.width(errorMessage);
            int errorX = leftPos + (POPUP_WIDTH - errorWidth) / 2;
            g.fill(errorX - 2, errorY - 1, errorX + errorWidth + 2, errorY + 9, 0xCC000000);
            g.drawString(font, errorMessage, errorX, errorY, 0xFFFF5555, false);
            errorMessageTimer--;
            if (errorMessageTimer <= 0) {
                errorMessage = null;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);

        if (hoveredEntry != null) {
            List<Component> tooltip = new ArrayList<>();
            String description = TextSanitizer.colorizeLegacy(hoveredEntry.template.getDescription());
            if (!description.isEmpty()) {
                List<Component> wrappedLines = wrapTooltipText(description);
                tooltip.addAll(wrappedLines);
            }
            if (hoveredEntry.isLevelUp) {
                tooltip.add(Component.translatable("bellamod.ability.selection.level_up"));
            }

            if (hoveredEntry.isRejected) {
                tooltip.add(Component.literal(" "));
                tooltip.add(Component.translatable("bellamod.ability.selection.rejected_status"));
                if (data != null) {
                    boolean isAdmin = parent instanceof AdminPanelScreen;
                    boolean isWhitelisted = hoveredEntry.template.isCustom()
                            && !hoveredEntry.template.getWhitelist().isEmpty();
                    if (isWhitelisted && !isAdmin && !data.canApplyForAbility(hoveredEntry.template.getId())) {
                        long nextAvailable = data.getNextAvailableTime(hoveredEntry.template.getId());
                        java.util.TimeZone tz = java.util.TimeZone.getTimeZone("UTC");
                        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                        formatter.setTimeZone(tz);
                        Date date = new Date(nextAvailable);
                        String dateStr = formatter.format(date);
                        tooltip.add(Component.translatable("bellamod.ability.selection.cooldown_until", dateStr));
                    } else if (!isAdmin) {
                        tooltip.add(Component.translatable("bellamod.ability.selection.can_reapply"));
                    }
                }
            } else if (data != null && !hoveredEntry.isLevelUp) {
                boolean isAdmin = parent instanceof AdminPanelScreen;
                boolean isWhitelisted = hoveredEntry.template.isCustom()
                        && !hoveredEntry.template.getWhitelist().isEmpty();
                if (isWhitelisted && !isAdmin && !data.canApplyForAbility(hoveredEntry.template.getId())) {
                    long nextAvailable = data.getNextAvailableTime(hoveredEntry.template.getId());
                    java.util.TimeZone tz = java.util.TimeZone.getTimeZone("UTC");
                    SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                    formatter.setTimeZone(tz);
                    Date date = new Date(nextAvailable);
                    String dateStr = formatter.format(date);
                    tooltip.add(Component.literal(" "));
                    tooltip.add(Component.translatable("bellamod.ability.selection.cooldown_until", dateStr));
                }
            }

            g.renderTooltip(font, tooltip, Optional.empty(), hoveredX, hoveredY);
        }

        if (hoveredLegendColor != null) {
            Component tooltipText = getLegendTooltip(hoveredLegendColor);
            if (tooltipText != null) {
                List<Component> tooltip = wrapTooltipText(tooltipText.getString());
                g.renderTooltip(font, tooltip, Optional.empty(), hoveredLegendX, hoveredLegendY);
            }
        }
    }

    private void renderAbilityEntry(GuiGraphics g, AbilityEntry entry, int x, int y, int mouseX, int mouseY) {
        AbilityTemplate template = entry.template;
        boolean isLevelUp = entry.isLevelUp;
        int level = entry.level;
        int cost = entry.cost;

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availablePoints = data != null ? data.getAvailableSkillPoints() : 0;
        boolean canAfford = availablePoints >= cost;
        boolean isAdmin = parent instanceof AdminPanelScreen;
        boolean onCooldown = !isLevelUp && data != null && !isAdmin && !data.canApplyForAbility(template.getId());

        AbilityStatus status = entry.existing != null ? entry.existing.getStatus() : null;
        int nameColor = getAbilityNameColor(entry, status, canAfford, onCooldown);

        // Only allow hover if the entry is actually visible in the scissor area
        // The entry is visible if its Y position is within the visible bounds
        boolean isVisible = y >= topPos + LIST_TOP && y < topPos + LIST_BOTTOM;
        boolean hovered = isVisible && mouseX >= x && mouseX < x + POPUP_WIDTH - 20 && mouseY >= y
                && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, x + POPUP_WIDTH - 20, y + ITEM_HEIGHT, 0x33FFFFFF);
            if (!template.getDescription().isEmpty() || onCooldown) {
                hoveredEntry = entry;
                hoveredX = mouseX;
                hoveredY = mouseY;
            }
        }

        String resetCode = "§r";
        String name = TextSanitizer.colorizeLegacy(template.getName());
        if (isLevelUp) {
            name += resetCode + " " + Component.translatable("bellamod.ability.level", level).getString();
        }
        if (entry.isRejected) {
            name += resetCode + " " + Component.translatable("bellamod.ability.status.rejected").getString();
        } else if (status == AbilityStatus.PENDING || entry.hasPending) {
            name += resetCode + " " + Component.translatable("bellamod.ability.status.pending").getString();
        }
        if (onCooldown) {
            name += resetCode + " " + Component.translatable("bellamod.ability.status.cooldown").getString();
        }
        g.drawString(font, name, x, y + 4, nameColor, false);

        String costText = cost + " AP";
        int costColor = canAfford ? 0xFF55FF55 : 0xFFFF5555;
        int costX = leftPos + POPUP_WIDTH - 10 - font.width(costText);
        g.drawString(font, costText, costX, y + 4, costColor, false);
    }

    private int getAbilityNameColor(AbilityEntry entry, AbilityStatus status, boolean canAfford, boolean onCooldown) {
        if (entry.isRejected) {
            return 0xFFFF5555;
        }

        if (status == net.wisienek.bellamod.data.AbilityStatus.APPROVED) {
            return 0xFF5555FF; // Blue - already have
        }

        if (status == net.wisienek.bellamod.data.AbilityStatus.PENDING || entry.hasPending) {
            return 0xFFFFFF55; // Yellow - pending
        }

        // Check if on cooldown
        if (onCooldown) {
            return 0xFFFFAA00; // Orange - on cooldown
        }

        // Check if player cannot afford it
        if (!canAfford) {
            return 0xFF888888; // Gray - cannot afford
        }

        // Check if it was recently requested
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            AbilityRequestCache cache = AbilityRequestCache.getInstance();
            if (cache.hasRecentRequest(player.getUUID(), entry.template.getId())) {
                return 0xFFFFFF55; // Yellow - recently requested
            }
        }

        // Default - available and affordable
        return 0xFFFFFF; // White - default/available
    }

    private void renderLegend(GuiGraphics g, int mouseX, int mouseY) {
        int legendX = leftPos - LEGEND_SQUARE_SIZE - LEGEND_MARGIN;
        int legendStartY = topPos + LIST_TOP;

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        boolean isAdmin = parent instanceof AdminPanelScreen;
        boolean hasCooldownAbility = false;
        cooldownLegendTooltip = null;
        if (data != null && !isAdmin) {
            long nextAvailableMin = Long.MAX_VALUE;
            for (AbilityEntry entry : availableAbilities) {
                if (!entry.isLevelUp && !data.canApplyForAbility(entry.template.getId())) {
                    hasCooldownAbility = true;
                    long nextAvail = data.getNextAvailableTime(entry.template.getId());
                    nextAvailableMin = Math.min(nextAvailableMin, nextAvail);
                    break;
                }
            }
            if (hasCooldownAbility && nextAvailableMin != Long.MAX_VALUE) {
                SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
                String dateStr = formatter.format(new Date(nextAvailableMin));
                cooldownLegendTooltip = Component.translatable("bellamod.ability.selection.cooldown_until", dateStr);
            }
        }

        List<LegendEntry> legendEntries = new ArrayList<>();
        legendEntries.add(new LegendEntry(0xFFFFFF, null)); // White - Available
        legendEntries.add(new LegendEntry(0xFF5555FF, null)); // Blue - Already have
        legendEntries.add(new LegendEntry(0xFFFFFF55, null)); // Yellow - Awaiting/Recently requested
        legendEntries.add(new LegendEntry(0xFF888888, null)); // Gray - Cannot afford
        if (hasCooldownAbility) {
            legendEntries.add(new LegendEntry(0xFFFFAA00, new ItemStack(Items.CLOCK))); // Orange - On cooldown (clock
                                                                                        // icon)
        }

        hoveredLegendColor = null;

        for (int i = 0; i < legendEntries.size(); i++) {
            int currentY = legendStartY;
            for (int j = 0; j < i; j++) {
                int spacing = LEGEND_SQUARE_SPACING;
                if (legendEntries.get(j).iconStack != null && !legendEntries.get(j).iconStack.isEmpty()) {
                    spacing = LEGEND_SQUARE_SPACING + 10;
                }
                currentY += spacing;
            }
            int squareY = currentY;
            int squareX = legendX;

            ItemStack iconStack = legendEntries.get(i).iconStack;
            if (iconStack != null && !iconStack.isEmpty()) {
                int iconX = squareX + (LEGEND_SQUARE_SIZE - 16) / 2;
                int iconY = squareY + (LEGEND_SQUARE_SIZE - 16) / 2;
                g.renderItem(iconStack, iconX, iconY);
            } else {
                g.fill(squareX, squareY, squareX + LEGEND_SQUARE_SIZE, squareY + LEGEND_SQUARE_SIZE, 0xFF000000);
                g.fill(squareX + 1, squareY + 1, squareX + LEGEND_SQUARE_SIZE - 1, squareY + LEGEND_SQUARE_SIZE - 1,
                        legendEntries.get(i).color | 0xFF000000);
            }

            if (activeLegendColor != null && activeLegendColor == legendEntries.get(i).color) {
                // draw a thicker border to show active filter
                g.fill(squareX - 1, squareY - 1, squareX + LEGEND_SQUARE_SIZE + 1, squareY, 0xFFFFFFFF);
                g.fill(squareX - 1, squareY + LEGEND_SQUARE_SIZE, squareX + LEGEND_SQUARE_SIZE + 1,
                        squareY + LEGEND_SQUARE_SIZE + 1, 0xFFFFFFFF);
                g.fill(squareX - 1, squareY, squareX, squareY + LEGEND_SQUARE_SIZE, 0xFFFFFFFF);
                g.fill(squareX + LEGEND_SQUARE_SIZE, squareY, squareX + LEGEND_SQUARE_SIZE + 1,
                        squareY + LEGEND_SQUARE_SIZE, 0xFFFFFFFF);
            }

            if (mouseX >= squareX && mouseX < squareX + LEGEND_SQUARE_SIZE &&
                    mouseY >= squareY && mouseY < squareY + LEGEND_SQUARE_SIZE) {
                hoveredLegendColor = legendEntries.get(i).color;
                hoveredLegendX = mouseX;
                hoveredLegendY = mouseY;
            }
        }
    }

    private Component getLegendTooltip(int color) {
        if (color == 0xFFFFFF) {
            return Component.translatable("bellamod.ability.selection.legend.white");
        } else if (color == 0xFF5555FF) {
            return Component.translatable("bellamod.ability.selection.legend.blue");
        } else if (color == 0xFFFFFF55) {
            return Component.translatable("bellamod.ability.selection.legend.yellow");
        } else if (color == 0xFF888888) {
            return Component.translatable("bellamod.ability.selection.legend.gray");
        } else if (color == 0xFFFFAA00) {
            if (cooldownLegendTooltip != null) {
                return cooldownLegendTooltip;
            }
            return Component.translatable("bellamod.ability.selection.legend.cooldown");
        }
        return null;
    }

    private boolean handleLegendClick(double mouseX, double mouseY) {
        int legendX = leftPos - LEGEND_SQUARE_SIZE - LEGEND_MARGIN;
        int legendStartY = topPos + LIST_TOP;

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        boolean isAdmin = parent instanceof AdminPanelScreen;
        boolean hasCooldownAbility = false;
        if (data != null && !isAdmin) {
            for (AbilityEntry entry : availableAbilities) {
                if (!entry.isLevelUp && !data.canApplyForAbility(entry.template.getId())) {
                    hasCooldownAbility = true;
                    break;
                }
            }
        }

        List<LegendEntry> legendEntries = new ArrayList<>();
        legendEntries.add(new LegendEntry(0xFFFFFF, null)); // White - Available
        legendEntries.add(new LegendEntry(0xFF5555FF, null)); // Blue - Already have
        legendEntries.add(new LegendEntry(0xFFFFFF55, null)); // Yellow - Awaiting/Recently requested/Pending
        legendEntries.add(new LegendEntry(0xFF888888, null)); // Gray - Cannot afford
        if (hasCooldownAbility) {
            legendEntries.add(new LegendEntry(0xFFFFAA00, new ItemStack(Items.CLOCK))); // Orange - On cooldown
        }

        for (int i = 0; i < legendEntries.size(); i++) {
            int currentY = legendStartY;
            for (int j = 0; j < i; j++) {
                int spacing = LEGEND_SQUARE_SPACING;
                if (legendEntries.get(j).iconStack != null && !legendEntries.get(j).iconStack.isEmpty()) {
                    spacing = LEGEND_SQUARE_SPACING + 10;
                }
                currentY += spacing;
            }
            int squareY = currentY;
            int squareX = legendX;

            if (mouseX >= squareX && mouseX < squareX + LEGEND_SQUARE_SIZE &&
                    mouseY >= squareY && mouseY < squareY + LEGEND_SQUARE_SIZE) {
                int color = legendEntries.get(i).color;
                if (activeLegendColor != null && activeLegendColor == color) {
                    activeLegendColor = null; // toggle off
                } else {
                    activeLegendColor = color;
                }
                return true;
            }
        }
        return false;
    }

    private List<Component> wrapTooltipText(String text) {
        List<Component> lines = new ArrayList<>();
        int maxWidth = 200;

        if (text == null || text.isEmpty()) {
            return lines;
        }

        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            int wordWidth = font.width(word);
            if (wordWidth > maxWidth) {
                if (!currentLine.isEmpty()) {
                    lines.add(Component.literal(currentLine.toString()));
                    currentLine = new StringBuilder();
                }
                String remainingWord = word;
                while (!remainingWord.isEmpty()) {
                    StringBuilder wordLine = new StringBuilder();
                    for (int i = 0; i < remainingWord.length(); i++) {
                        char c = remainingWord.charAt(i);
                        String testChar = wordLine.toString() + c;
                        if (font.width(testChar) > maxWidth && !wordLine.isEmpty()) {
                            lines.add(Component.literal(wordLine.toString()));
                            remainingWord = remainingWord.substring(i);
                            wordLine = new StringBuilder();
                            i = -1;
                        } else {
                            wordLine.append(c);
                        }
                    }
                    if (!wordLine.isEmpty()) {
                        currentLine = wordLine;
                        remainingWord = "";
                    }
                }
            } else {
                String testLine = currentLine.isEmpty() ? word : currentLine + " " + word;
                int width = font.width(testLine);

                if (width > maxWidth && !currentLine.isEmpty()) {
                    lines.add(Component.literal(currentLine.toString()));
                    currentLine = new StringBuilder(word);
                } else {
                    currentLine = new StringBuilder(testLine);
                }
            }
        }

        if (!currentLine.isEmpty()) {
            lines.add(Component.literal(currentLine.toString()));
        }

        return lines;
    }

    private static class LegendEntry {
        final int color;
        final ItemStack iconStack;

        LegendEntry(int color, ItemStack iconStack) {
            this.color = color;
            this.iconStack = iconStack;
        }
    }

    private void showErrorMessage(String message) {
        this.errorMessage = message;
        this.errorMessageTimer = 100;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;

        if (button == 0) {
            // Legend click detection
            if (handleLegendClick(mouseX, mouseY)) {
                return true;
            }

            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = getFilteredAbilities(filterText);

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

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return;

        if (entry.hasPending || (entry.existing != null && entry.existing.getStatus() == AbilityStatus.PENDING)) {
            showErrorMessage(Component.translatable("bellamod.ability.selection.error.already_pending").getString());
            return;
        }

        int availablePoints = data.getAvailableSkillPoints();
        if (availablePoints < entry.cost) {
            showErrorMessage(Component.translatable("bellamod.ability.selection.error.insufficient_points",
                    entry.cost, availablePoints).getString());
            return;
        }

        if (data.hasAnyPendingAbility()) {
            showErrorMessage(
                    Component.translatable("bellamod.ability.selection.error.one_pending_at_a_time").getString());
            return;
        }

        boolean isAdmin = parent instanceof AdminPanelScreen;
        boolean isWhitelisted = entry.template.isCustom() && !entry.template.getWhitelist().isEmpty();
        if (!entry.isLevelUp && isWhitelisted && !isAdmin && !data.canApplyForAbility(entry.template.getId())) {
            long nextAvailable = data.getNextAvailableTime(entry.template.getId());
            TimeZone tz = TimeZone.getTimeZone("UTC");
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            formatter.setTimeZone(tz);
            Date date = new Date(nextAvailable);
            String dateStr = formatter.format(date);
            showErrorMessage(
                    Component.translatable("bellamod.ability.selection.error.on_cooldown", dateStr).getString());
            return;
        }

        NetworkHandler.sendToServer(
                new RequestAbilityPacket(entry.template.getId(), entry.level, entry.isLevelUp));

        AbilityRequestCache cache = AbilityRequestCache.getInstance();
        cache.addRequest(player.getUUID(), entry.template.getId(), entry.level, entry.isLevelUp);

        onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= leftPos + 8 && mouseX < leftPos + POPUP_WIDTH - 8 &&
                mouseY >= topPos + LIST_TOP && mouseY < topPos + LIST_BOTTOM) {
            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = getFilteredAbilities(filterText);

            int maxScroll = Math.max(0, filtered.size() * ITEM_HEIGHT - (LIST_BOTTOM - LIST_TOP));
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * 10));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private List<AbilityEntry> getFilteredAbilities(String filterText) {
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        return availableAbilities.stream()
                .filter(e -> {
                    if (!filterText.isEmpty()) {
                        String name = TextSanitizer.stripLegacyFormatting(e.template.getName()).toLowerCase();
                        String desc = TextSanitizer.stripLegacyFormatting(e.template.getDescription()).toLowerCase();
                        if (!name.contains(filterText) && !desc.contains(filterText)) {
                            return false;
                        }
                    }
                    if (activeLegendColor == null || data == null) {
                        return true;
                    }
                    int availablePoints = data.getAvailableSkillPoints();
                    boolean canAfford = availablePoints >= e.cost;
                    boolean isAdmin = parent instanceof AdminPanelScreen;
                    boolean onCooldown = !e.isLevelUp && !isAdmin && !data.canApplyForAbility(e.template.getId());
                    AbilityStatus status = e.existing != null ? e.existing.getStatus() : null;
                    int color = getAbilityNameColor(e, status, canAfford, onCooldown);
                    return color == activeLegendColor;
                })
                .collect(Collectors.toList());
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
        final boolean isRejected;
        final boolean hasPending;

        AbilityEntry(AbilityTemplate template, CharacterAbility existing, int level, int cost, boolean isLevelUp,
                boolean isRejected, boolean hasPending) {
            this.template = template;
            this.existing = existing;
            this.level = level;
            this.cost = cost;
            this.isLevelUp = isLevelUp;
            this.isRejected = isRejected;
            this.hasPending = hasPending;
        }
    }
}
