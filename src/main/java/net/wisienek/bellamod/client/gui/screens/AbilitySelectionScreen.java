package net.wisienek.bellamod.client.gui.screens;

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
import net.wisienek.bellamod.client.ClientServerConfigCache;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.BatchApplyAbilityPacket;
import net.wisienek.bellamod.network.packets.RequestAbilityPacket;
import net.wisienek.bellamod.util.TextSanitizer;

import javax.annotation.Nonnull;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
import java.util.stream.Collectors;

public class AbilitySelectionScreen extends Screen {

    private static final int POPUP_WIDTH = 400;
    private static final int POPUP_HEIGHT = 280;

    private final Screen parent;
    private final int leftPos;
    private final int topPos;

    private EditBox filterBox;
    private List<AbilityEntry> availableAbilities = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ITEM_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private static final int LIST_BOTTOM = POPUP_HEIGHT - 55;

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

    /** templateId → staged target level (absent = not staged) */
    private final Map<String, Integer> stagedLevels = new HashMap<>();
    private final List<Button> stagingButtons = new ArrayList<>();
    private Button applyAllButton;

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
            rebuildStagingButtons();
        });
        addRenderableWidget(filterBox);

        Button closeButton = Button.builder(Component.translatable("bellamod.gui.close"), b -> onClose())
                .bounds(leftPos + POPUP_WIDTH - 70, topPos + POPUP_HEIGHT - 25, 60, 18).build();
        addRenderableWidget(closeButton);

        applyAllButton = Button.builder(
                Component.translatable("bellamod.ability.selection.apply_all", stagedLevels.size()),
                b -> applyAllStaged())
                .bounds(leftPos + 10, topPos + POPUP_HEIGHT - 25, 120, 18).build();
        applyAllButton.visible = false;
        addRenderableWidget(applyAllButton);

        updateAvailableAbilities();
        rebuildStagingButtons();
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
        LocalPlayer player = Minecraft.getInstance().player;
        UUID playerUUID = player != null ? player.getUUID() : null;
        Collection<AbilityTemplate> allTemplates = manager.getAllForPlayer(playerUUID);

        if (allTemplates.isEmpty()) {
            net.wisienek.bellamod.BellaMod.LOGGER
                    .warn("No ability templates loaded! Check if datapacks are loaded correctly.");
            return;
        }

        for (AbilityTemplate template : allTemplates) {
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
                if (rejectedAbility != null && rejectedAbility.getLevel() > currentLevel) {
                    int rejectedLevel = rejectedAbility.getLevel();
                    int cost = template.calculateCost(rejectedLevel);
                    availableAbilities
                            .add(new AbilityEntry(template, rejectedAbility, rejectedLevel, cost, false, true, false));
                } else if (currentLevel < template.getMaxLevel()) {
                    int nextLevel = currentLevel + 1;
                    int cost = template.calculateCost(nextLevel);
                    availableAbilities
                            .add(new AbilityEntry(template, approvedAbility, nextLevel, cost, true, false, false));
                }
            } else if (pendingAbility != null) {
                int pendingLevel = pendingAbility.getLevel();
                int cost = template.calculateCost(pendingLevel);
                availableAbilities
                        .add(new AbilityEntry(template, pendingAbility, pendingLevel, cost, false, false, true));
            } else if (rejectedAbility != null) {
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
    }

    // -----------------------------------------------------------------------
    // Staging helpers
    // -----------------------------------------------------------------------

    /** Returns true when a row should show +/- staging controls. */
    private boolean isStagingEligible(AbilityEntry entry) {
        if (parent instanceof AdminPanelScreen)
            return false;
        if (entry.hasPending)
            return false;
        if (entry.existing != null && entry.existing.getStatus() == AbilityStatus.PENDING)
            return false;
        if (entry.isRejected)
            return false;
        if (entry.template.alwaysRequiresApproval())
            return false;
        int currentApproved = entry.isLevelUp && entry.existing != null ? entry.existing.getLevel() : 0;
        return currentApproved < entry.template.effectiveAutoApproveUpTo();
    }

    /** Current approved level for the entry (0 if no approved ability). */
    private int approvedLevel(AbilityEntry entry) {
        if (entry.existing == null)
            return 0;
        if (entry.existing.getStatus() == AbilityStatus.APPROVED)
            return entry.existing.getLevel();
        return 0;
    }

    private int maxStagingLevel(AbilityEntry entry) {
        int autoCap = entry.template.effectiveAutoApproveUpTo();
        int requestStep = autoCap < entry.template.getMaxLevel() ? autoCap + 1 : autoCap;
        return Math.min(entry.template.getMaxLevel(), requestStep);
    }

    /**
     * Sum of costs for all currently staged abilities, accounting for existing
     * approved levels.
     */
    private int stagedCostTotal() {
        int total = 0;
        for (Map.Entry<String, Integer> e : stagedLevels.entrySet()) {
            AbilityEntry abilityEntry = availableAbilities.stream()
                    .filter(a -> a.template.getId().equals(e.getKey()))
                    .findFirst().orElse(null);
            if (abilityEntry == null)
                continue;
            int from = approvedLevel(abilityEntry);
            int to = e.getValue();
            for (int lvl = from + 1; lvl <= to; lvl++) {
                total += abilityEntry.template.calculateCost(lvl);
            }
        }
        return total;
    }

    /** Available points minus all staged costs. */
    private int pointBudget(PlayerCharacterData data) {
        if (data == null)
            return 0;
        return data.getAvailableSkillPoints() - stagedCostTotal();
    }

    /** Cost of incrementing the staged level for entry by one more step. */
    private int costOfNextStagedLevel(AbilityEntry entry) {
        int staged = stagedLevels.getOrDefault(entry.template.getId(), approvedLevel(entry));
        return entry.template.calculateCost(staged + 1);
    }

    private void rebuildStagingButtons() {
        for (Button btn : stagingButtons)
            removeWidget(btn);
        stagingButtons.clear();

        String filterText = filterBox != null ? filterBox.getValue().toLowerCase() : "";
        List<AbilityEntry> filtered = getFilteredAbilities(filterText);

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int budget = pointBudget(data);

        int y = topPos + LIST_TOP - scrollOffset;
        for (AbilityEntry entry : filtered) {
            boolean visible = y + ITEM_HEIGHT >= topPos + LIST_TOP && y < topPos + LIST_BOTTOM;
            if (visible && isStagingEligible(entry)) {
                int baseLevel = approvedLevel(entry);
                int staged = stagedLevels.getOrDefault(entry.template.getId(), baseLevel);
                int maxLevel = maxStagingLevel(entry);

                int btnSize = 14;
                int btnY = y + 3;
                int rightEdge = leftPos + POPUP_WIDTH - 10;
                int costWidth = font.width(costLabel(stagedDisplayCost(entry))) + 4;

                int confirmX = rightEdge - costWidth - btnSize - 2;
                int plusX = confirmX - btnSize - 2;
                int minusX = plusX - btnSize - 16;

                final AbilityEntry fe = entry;

                Button minusBtn = Button.builder(Component.literal("-"), b -> decrementStaged(fe))
                        .bounds(minusX, btnY, btnSize, btnSize).build();
                minusBtn.active = staged > baseLevel;
                minusBtn.setFGColor(0xFFFF5555);
                addRenderableWidget(minusBtn);
                stagingButtons.add(minusBtn);

                Button plusBtn = Button.builder(Component.literal("+"), b -> incrementStaged(fe))
                        .bounds(plusX, btnY, btnSize, btnSize).build();
                plusBtn.active = staged < maxLevel && budget >= costOfNextStagedLevel(fe);
                plusBtn.setFGColor(0xFF55FF55);
                addRenderableWidget(plusBtn);
                stagingButtons.add(plusBtn);

                if (staged > baseLevel) {
                    Button confirmBtn = Button
                            .builder(Component.translatable("bellamod.ability.selection.confirm_button"),
                                    b -> applyStaged(fe))
                            .bounds(confirmX, btnY, btnSize, btnSize).build();
                    confirmBtn.setFGColor(0xFF55FFFF);
                    addRenderableWidget(confirmBtn);
                    stagingButtons.add(confirmBtn);
                }
            }
            y += ITEM_HEIGHT;
        }

        updateApplyAllButton();
    }

    private void updateApplyAllButton() {
        if (applyAllButton == null)
            return;
        int count = stagedLevels.size();
        applyAllButton.visible = count > 0;
        applyAllButton.setMessage(Component.translatable("bellamod.ability.selection.apply_all", count));
    }

    private void incrementStaged(AbilityEntry entry) {
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int budget = pointBudget(data);
        int nextCost = costOfNextStagedLevel(entry);
        if (budget < nextCost) {
            showErrorMessage(
                    Component.translatable("bellamod.ability.selection.error.insufficient_budget").getString());
            return;
        }
        int baseLevel = approvedLevel(entry);
        int current = stagedLevels.getOrDefault(entry.template.getId(), baseLevel);
        if (current >= maxStagingLevel(entry))
            return;
        stagedLevels.put(entry.template.getId(), current + 1);
        rebuildStagingButtons();
    }

    private void decrementStaged(AbilityEntry entry) {
        int baseLevel = approvedLevel(entry);
        int current = stagedLevels.getOrDefault(entry.template.getId(), baseLevel);
        if (current <= baseLevel) {
            stagedLevels.remove(entry.template.getId());
        } else {
            int newLevel = current - 1;
            if (newLevel <= baseLevel) {
                stagedLevels.remove(entry.template.getId());
            } else {
                stagedLevels.put(entry.template.getId(), newLevel);
            }
        }
        rebuildStagingButtons();
    }

    private void applyStaged(AbilityEntry entry) {
        Integer targetLevel = stagedLevels.get(entry.template.getId());
        if (targetLevel == null)
            return;
        List<BatchApplyAbilityPacket.BatchEntry> batch = List.of(
                new BatchApplyAbilityPacket.BatchEntry(entry.template.getId(), targetLevel));
        if (!validateAndSendBatch(batch))
            return;
        stagedLevels.remove(entry.template.getId());
        onClose();
    }

    private void applyAllStaged() {
        List<BatchApplyAbilityPacket.BatchEntry> batch = stagedLevels.entrySet().stream()
                .map(e -> new BatchApplyAbilityPacket.BatchEntry(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
        if (!validateAndSendBatch(batch))
            return;
        stagedLevels.clear();
        onClose();
    }

    private boolean validateAndSendBatch(List<BatchApplyAbilityPacket.BatchEntry> batch) {
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        if (data == null)
            return false;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return false;

        int pendingLimit = ClientServerConfigCache.getMaxPendingAbilities();
        long newPendingCount = batch.stream().filter(e -> {
            AbilityTemplate template = availableAbilities.stream()
                    .filter(a -> a.template.getId().equals(e.templateId()))
                    .map(a -> a.template)
                    .findFirst()
                    .orElse(null);
            return template != null && template.needsApproval(e.targetLevel());
        }).count();
        if (pendingLimit >= 0 && data.getPendingAbilityCount() + newPendingCount > pendingLimit) {
            showErrorMessage(Component.translatable("bellamod.ability.selection.error.pending_limit_reached",
                    pendingLimit).getString());
            return false;
        }

        NetworkHandler.sendToServer(new BatchApplyAbilityPacket(batch));
        return true;
    }

    // -----------------------------------------------------------------------
    // Display helpers
    // -----------------------------------------------------------------------

    private String costLabel(int cost) {
        return cost + " " + Component.translatable("bellamod.character.creation.points_unit").getString();
    }

    /** Total cost to display for a staged/unstaged row. */
    private int stagedDisplayCost(AbilityEntry entry) {
        String id = entry.template.getId();
        if (!stagedLevels.containsKey(id))
            return entry.cost;
        int from = approvedLevel(entry);
        int to = stagedLevels.get(id);
        int cost = 0;
        for (int lvl = from + 1; lvl <= to; lvl++)
            cost += entry.template.calculateCost(lvl);
        return cost;
    }

    // -----------------------------------------------------------------------
    // Render
    // -----------------------------------------------------------------------

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        g.fill(leftPos, topPos, leftPos + POPUP_WIDTH, topPos + POPUP_HEIGHT, 0xFF000000);
        g.fill(leftPos + 1, topPos + 1, leftPos + POPUP_WIDTH - 1, topPos + POPUP_HEIGHT - 1, 0xFF2B2B2B);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int availablePoints = data != null ? data.getAvailableSkillPoints() : 0;
        int budget = pointBudget(data);

        String pointsText = Component.translatable("bellamod.ability.selection.points_available", availablePoints)
                .getString();
        int pointsX = leftPos + POPUP_WIDTH - font.width(pointsText) - 10;
        g.drawString(font, pointsText, pointsX, topPos + 10, 0xFFFFFF, false);

        if (!stagedLevels.isEmpty()) {
            String budgetText = Component.translatable("bellamod.ability.selection.budget", budget).getString();
            int budgetX = leftPos + POPUP_WIDTH - font.width(budgetText) - 10;
            int budgetColor = budget >= 0 ? 0xFF55FF55 : 0xFFFF5555;
            g.drawString(font, budgetText, budgetX, topPos + 20, budgetColor, false);
        }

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
            int errorY = topPos + POPUP_HEIGHT - 70;
            int errorWidth = font.width(errorMessage);
            int errorX = leftPos + (POPUP_WIDTH - errorWidth) / 2;
            g.fill(errorX - 2, errorY - 1, errorX + errorWidth + 2, errorY + 9, 0xCC000000);
            g.drawString(font, errorMessage, errorX, errorY, 0xFFFF5555, false);
            errorMessageTimer--;
            if (errorMessageTimer <= 0)
                errorMessage = null;
        }

        super.render(g, mouseX, mouseY, partialTick);

        if (hoveredEntry != null) {
            List<Component> tooltip = new ArrayList<>();
            String description = TextSanitizer.colorizeLegacy(hoveredEntry.template.getDescription());
            if (!description.isEmpty())
                tooltip.addAll(wrapTooltipText(description));
            tooltip.addAll(net.wisienek.bellamod.client.gui.AbilityUiText.ruleLines(hoveredEntry.template));
            if (hoveredEntry.isLevelUp)
                tooltip.add(Component.translatable("bellamod.ability.selection.level_up"));

            if (hoveredEntry.isRejected) {
                tooltip.add(Component.literal(" "));
                tooltip.add(Component.translatable("bellamod.ability.selection.rejected_status"));
                if (data != null) {
                    boolean isAdmin = parent instanceof AdminPanelScreen;
                    boolean isWhitelisted = hoveredEntry.template.alwaysRequiresApproval();
                    if (isWhitelisted && !isAdmin && !data.canApplyForAbility(hoveredEntry.template.getId())) {
                        long nextAvailable = data.getNextAvailableTime(hoveredEntry.template.getId());
                        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                        formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
                        tooltip.add(Component.translatable("bellamod.ability.selection.cooldown_until",
                                formatter.format(new Date(nextAvailable))));
                    } else if (!isAdmin) {
                        tooltip.add(Component.translatable("bellamod.ability.selection.can_reapply"));
                    }
                }
            } else if (data != null && !hoveredEntry.isLevelUp) {
                boolean isAdmin = parent instanceof AdminPanelScreen;
                boolean isWhitelisted = hoveredEntry.template.alwaysRequiresApproval();
                if (isWhitelisted && !isAdmin && !data.canApplyForAbility(hoveredEntry.template.getId())) {
                    long nextAvailable = data.getNextAvailableTime(hoveredEntry.template.getId());
                    SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                    formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
                    tooltip.add(Component.literal(" "));
                    tooltip.add(Component.translatable("bellamod.ability.selection.cooldown_until",
                            formatter.format(new Date(nextAvailable))));
                }
            }

            if (!tooltip.isEmpty())
                g.renderTooltip(font, tooltip, Optional.empty(), hoveredX, hoveredY);
        }

        if (hoveredLegendColor != null) {
            Component tooltipText = getLegendTooltip(hoveredLegendColor);
            if (tooltipText != null) {
                g.renderTooltip(font, wrapTooltipText(tooltipText.getString()), Optional.empty(), hoveredLegendX,
                        hoveredLegendY);
            }
        }
    }

    private void renderAbilityEntry(GuiGraphics g, AbilityEntry entry, int x, int y, int mouseX, int mouseY) {
        AbilityTemplate template = entry.template;
        int cost = stagedDisplayCost(entry);

        PlayerCharacterData data = ClientCharacterDataCache.getData();
        int budget = pointBudget(data);
        boolean canAffordCost = budget >= 0 && (data != null && data.getAvailableSkillPoints() >= cost);
        boolean isAdmin = parent instanceof AdminPanelScreen;
        boolean onCooldown = !entry.isLevelUp && data != null && !isAdmin && !data.canApplyForAbility(template.getId());
        boolean staged = stagedLevels.containsKey(template.getId());

        AbilityStatus status = entry.existing != null ? entry.existing.getStatus() : null;
        int nameColor = getAbilityNameColor(entry, status, canAffordCost, onCooldown, staged);

        boolean isVisible = y >= topPos + LIST_TOP && y < topPos + LIST_BOTTOM;
        int rowWidth = POPUP_WIDTH - 20;
        boolean hovered = isVisible && mouseX >= x && mouseX < x + rowWidth && mouseY >= y && mouseY < y + ITEM_HEIGHT;
        if (hovered) {
            g.fill(x - 2, y, x + rowWidth, y + ITEM_HEIGHT, 0x33FFFFFF);
            hoveredEntry = entry;
            hoveredX = mouseX;
            hoveredY = mouseY;
        }

        String resetCode = "§r";
        String name = TextSanitizer.colorizeLegacy(template.getName());
        String costTextPreview = costLabel(cost);
        int nameMaxWidth = leftPos + POPUP_WIDTH - 10 - font.width(costTextPreview) - x - 8;
        if (isStagingEligible(entry)) {
            nameMaxWidth -= 52;
        }

        if (staged) {
            int baseLevel = approvedLevel(entry);
            int targetLevel = stagedLevels.get(template.getId());
            if (baseLevel > 0) {
                name += resetCode + " §e" + Component.translatable("bellamod.ability.selection.staged_level",
                        baseLevel, targetLevel).getString();
            } else {
                name += resetCode + " §e" + Component.translatable("bellamod.ability.selection.staged_level_new",
                        targetLevel).getString();
            }
        } else if (entry.isLevelUp) {
            name += resetCode + " " + Component.translatable("bellamod.ability.level", entry.level).getString();
        }

        if (entry.isRejected) {
            name += resetCode + " " + Component.translatable("bellamod.ability.status.rejected").getString();
        } else if (status == AbilityStatus.PENDING || entry.hasPending) {
            name += resetCode + " " + Component.translatable("bellamod.ability.status.pending").getString();
        }
        if (onCooldown) {
            name += resetCode + " " + Component.translatable("bellamod.ability.status.cooldown").getString();
        }
        if (font.width(name) > nameMaxWidth) {
            name = font.plainSubstrByWidth(name, Math.max(12, nameMaxWidth - 8)) + "...";
        }
        g.drawString(font, name, x, y + 4, nameColor, false);

        String costText = costLabel(cost);
        boolean canAffordAll = data != null && data.getAvailableSkillPoints() >= cost;
        int costColor = canAffordAll ? 0xFF55FF55 : 0xFFFF5555;
        int costX = leftPos + POPUP_WIDTH - 10 - font.width(costText);
        g.drawString(font, costText, costX, y + 4, costColor, false);
    }

    private int getAbilityNameColor(AbilityEntry entry, AbilityStatus status, boolean canAfford, boolean onCooldown,
            boolean staged) {
        if (staged)
            return 0xFF55FFFF;
        if (entry.isRejected)
            return 0xFFFF5555;
        if (status == AbilityStatus.APPROVED)
            return 0xFF5555FF;
        if (status == AbilityStatus.PENDING || entry.hasPending)
            return 0xFFFFFF55;
        if (onCooldown)
            return 0xFFFFAA00;
        if (!canAfford)
            return 0xFF888888;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null
                && AbilityRequestCache.getInstance().hasRecentRequest(player.getUUID(), entry.template.getId())) {
            return 0xFFFFFF55;
        }
        return 0xFFFFFF;
    }

    // -----------------------------------------------------------------------
    // Mouse clicks (non-staged rows use existing single-click flow)
    // -----------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;

        if (button == 0) {
            if (handleLegendClick(mouseX, mouseY)) {
                rebuildStagingButtons();
                return true;
            }

            String filterText = filterBox.getValue().toLowerCase();
            List<AbilityEntry> filtered = getFilteredAbilities(filterText);

            int y = topPos + LIST_TOP - scrollOffset;
            for (AbilityEntry entry : filtered) {
                if (mouseY >= y && mouseY < y + ITEM_HEIGHT) {
                    if (mouseX >= leftPos + 10 && mouseX < leftPos + POPUP_WIDTH - 10) {
                        if (!isStagingEligible(entry)) {
                            requestAbility(entry);
                            return true;
                        }
                        // staging row clicks are handled by the registered buttons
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

        int pendingLimit = ClientServerConfigCache.getMaxPendingAbilities();
        if (pendingLimit >= 0 && data.getPendingAbilityCount() >= pendingLimit) {
            showErrorMessage(Component.translatable("bellamod.ability.selection.error.pending_limit_reached",
                    pendingLimit).getString());
            return;
        }

        boolean isAdmin = parent instanceof AdminPanelScreen;
        boolean isWhitelisted = entry.template.alwaysRequiresApproval();
        if (!entry.isLevelUp && isWhitelisted && !isAdmin && !data.canApplyForAbility(entry.template.getId())) {
            long nextAvailable = data.getNextAvailableTime(entry.template.getId());
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
            showErrorMessage(Component.translatable("bellamod.ability.selection.error.on_cooldown",
                    formatter.format(new Date(nextAvailable))).getString());
            return;
        }

        NetworkHandler.sendToServer(new RequestAbilityPacket(entry.template.getId(), entry.level, entry.isLevelUp));
        AbilityRequestCache.getInstance().addRequest(player.getUUID(), entry.template.getId(), entry.level,
                entry.isLevelUp);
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
            rebuildStagingButtons();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    // -----------------------------------------------------------------------
    // Legend
    // -----------------------------------------------------------------------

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
                cooldownLegendTooltip = Component.translatable("bellamod.ability.selection.cooldown_until",
                        formatter.format(new Date(nextAvailableMin)));
            }
        }

        List<LegendEntry> legendEntries = new ArrayList<>();
        legendEntries.add(new LegendEntry(0xFFFFFF, null));
        legendEntries.add(new LegendEntry(0xFF5555FF, null));
        legendEntries.add(new LegendEntry(0xFFFFFF55, null));
        legendEntries.add(new LegendEntry(0xFF888888, null));
        legendEntries.add(new LegendEntry(0xFF55FFFF, null));
        if (hasCooldownAbility)
            legendEntries.add(new LegendEntry(0xFFFFAA00, new ItemStack(Items.CLOCK)));

        hoveredLegendColor = null;

        for (int i = 0; i < legendEntries.size(); i++) {
            int currentY = legendStartY;
            for (int j = 0; j < i; j++) {
                currentY += (legendEntries.get(j).iconStack != null && !legendEntries.get(j).iconStack.isEmpty())
                        ? LEGEND_SQUARE_SPACING + 10
                        : LEGEND_SQUARE_SPACING;
            }
            int squareX = legendX;
            int squareY = currentY;

            ItemStack iconStack = legendEntries.get(i).iconStack;
            if (iconStack != null && !iconStack.isEmpty()) {
                g.renderItem(iconStack, squareX + (LEGEND_SQUARE_SIZE - 16) / 2,
                        squareY + (LEGEND_SQUARE_SIZE - 16) / 2);
            } else {
                g.fill(squareX, squareY, squareX + LEGEND_SQUARE_SIZE, squareY + LEGEND_SQUARE_SIZE, 0xFF000000);
                g.fill(squareX + 1, squareY + 1, squareX + LEGEND_SQUARE_SIZE - 1, squareY + LEGEND_SQUARE_SIZE - 1,
                        legendEntries.get(i).color | 0xFF000000);
            }

            if (activeLegendColor != null && activeLegendColor == legendEntries.get(i).color) {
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
        return switch (color) {
            case 0xFFFFFF -> Component.translatable("bellamod.ability.selection.legend.white");
            case 0xFF5555FF -> Component.translatable("bellamod.ability.selection.legend.blue");
            case 0xFFFFFF55 -> Component.translatable("bellamod.ability.selection.legend.yellow");
            case 0xFF888888 -> Component.translatable("bellamod.ability.selection.legend.gray");
            case 0xFF55FFFF -> Component.translatable("bellamod.ability.selection.legend.cyan");
            case 0xFFFFAA00 -> cooldownLegendTooltip != null
                    ? cooldownLegendTooltip
                    : Component.translatable("bellamod.ability.selection.legend.cooldown");
            default -> null;
        };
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
        legendEntries.add(new LegendEntry(0xFFFFFF, null));
        legendEntries.add(new LegendEntry(0xFF5555FF, null));
        legendEntries.add(new LegendEntry(0xFFFFFF55, null));
        legendEntries.add(new LegendEntry(0xFF888888, null));
        legendEntries.add(new LegendEntry(0xFF55FFFF, null));
        if (hasCooldownAbility)
            legendEntries.add(new LegendEntry(0xFFFFAA00, new ItemStack(Items.CLOCK)));

        for (int i = 0; i < legendEntries.size(); i++) {
            int currentY = legendStartY;
            for (int j = 0; j < i; j++) {
                currentY += (legendEntries.get(j).iconStack != null && !legendEntries.get(j).iconStack.isEmpty())
                        ? LEGEND_SQUARE_SPACING + 10
                        : LEGEND_SQUARE_SPACING;
            }
            if (mouseX >= legendX && mouseX < legendX + LEGEND_SQUARE_SIZE &&
                    mouseY >= currentY && mouseY < currentY + LEGEND_SQUARE_SIZE) {
                int color = legendEntries.get(i).color;
                activeLegendColor = (activeLegendColor != null && activeLegendColor == color) ? null : color;
                return true;
            }
        }
        return false;
    }

    // -----------------------------------------------------------------------
    // Util
    // -----------------------------------------------------------------------

    private List<AbilityEntry> getFilteredAbilities(String filterText) {
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        return availableAbilities.stream()
                .filter(e -> {
                    if (!filterText.isEmpty()) {
                        String name = TextSanitizer.stripLegacyFormatting(e.template.getName()).toLowerCase();
                        String desc = TextSanitizer.stripLegacyFormatting(e.template.getDescription()).toLowerCase();
                        if (!name.contains(filterText) && !desc.contains(filterText))
                            return false;
                    }
                    if (activeLegendColor == null || data == null)
                        return true;
                    int availablePoints = data.getAvailableSkillPoints();
                    boolean canAfford = availablePoints >= e.cost;
                    boolean isAdmin = parent instanceof AdminPanelScreen;
                    boolean onCooldown = !e.isLevelUp && !isAdmin && !data.canApplyForAbility(e.template.getId());
                    boolean staged = stagedLevels.containsKey(e.template.getId());
                    AbilityStatus status = e.existing != null ? e.existing.getStatus() : null;
                    int color = getAbilityNameColor(e, status, canAfford, onCooldown, staged);
                    return color == activeLegendColor;
                })
                .collect(Collectors.toList());
    }

    private List<Component> wrapTooltipText(String text) {
        List<Component> lines = new ArrayList<>();
        int maxWidth = 200;
        if (text == null || text.isEmpty())
            return lines;

        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            int wordWidth = font.width(word);
            if (wordWidth > maxWidth) {
                if (!currentLine.isEmpty()) {
                    lines.add(Component.literal(currentLine.toString()));
                    currentLine = new StringBuilder();
                }
                String remaining = word;
                while (!remaining.isEmpty()) {
                    StringBuilder wl = new StringBuilder();
                    for (int i = 0; i < remaining.length(); i++) {
                        String test = wl + String.valueOf(remaining.charAt(i));
                        if (font.width(test) > maxWidth && !wl.isEmpty()) {
                            lines.add(Component.literal(wl.toString()));
                            remaining = remaining.substring(i);
                            wl = new StringBuilder();
                            i = -1;
                        } else {
                            wl.append(remaining.charAt(i));
                        }
                    }
                    if (!wl.isEmpty()) {
                        currentLine = wl;
                        remaining = "";
                    }
                }
            } else {
                String testLine = currentLine.isEmpty() ? word : currentLine + " " + word;
                if (font.width(testLine) > maxWidth && !currentLine.isEmpty()) {
                    lines.add(Component.literal(currentLine.toString()));
                    currentLine = new StringBuilder(word);
                } else {
                    currentLine = new StringBuilder(testLine);
                }
            }
        }
        if (!currentLine.isEmpty())
            lines.add(Component.literal(currentLine.toString()));
        return lines;
    }

    private void showErrorMessage(String message) {
        this.errorMessage = message;
        this.errorMessageTimer = 100;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // -----------------------------------------------------------------------
    // Inner classes
    // -----------------------------------------------------------------------

    private static class LegendEntry {
        final int color;
        final ItemStack iconStack;

        LegendEntry(int color, ItemStack iconStack) {
            this.color = color;
            this.iconStack = iconStack;
        }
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
