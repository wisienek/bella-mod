package net.wisienek.bellamod.client.gui.extensions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.components.StarRenderer;
import net.wisienek.bellamod.client.gui.screens.AdminAbilitySelectionScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.AdminActionPacket;
import net.wisienek.bellamod.util.TextSanitizer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class AdminStatsTabContent {
    private final TabbedCharacterScreen screen;
    private final int leftPos;
    private final int topPos;
    private final int width;
    private final int height;
    private final UUID targetPlayerUUID;

    private int scroll;
    private int maxScroll;
    private Button addPUButton;
    private Button removePUButton;
    private IconButton abilitySelectButton;
    private final List<AbilityActionButton> abilityButtons = new ArrayList<>();

    public AdminStatsTabContent(TabbedCharacterScreen screen, int leftPos, int topPos, int width, int height,
            UUID targetPlayerUUID) {
        this.screen = screen;
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.width = width;
        this.height = height;
        this.targetPlayerUUID = targetPlayerUUID;
    }

    public void init() {
        scroll = 0;
        maxScroll = 0;

        int buttonSize = 20;
        int buttonY = topPos + 6;

        int abilityButtonX = leftPos + width - buttonSize - 8;
        ItemStack icon = new ItemStack(Items.ENCHANTED_BOOK);
        Component tooltip = Component.translatable("bellamod.character.stats.select_ability");
        abilitySelectButton = new IconButton(abilityButtonX, buttonY, buttonSize, buttonSize, tooltip,
                () -> {
                    Minecraft.getInstance().setScreen(new AdminAbilitySelectionScreen(screen, targetPlayerUUID));
                }, icon);
        screen.addPublicWidget(abilitySelectButton);

        int buttonX = abilityButtonX - buttonSize * 2 - 4;
        addPUButton = Button.builder(Component.translatable("bellamod.admin.stats.add_pu_button"), b -> addPU())
                .bounds(buttonX, buttonY, buttonSize, buttonSize)
                .tooltip(Tooltip
                        .create(Component.translatable("bellamod.admin.stats.add_pu")))
                .build();
        screen.addPublicWidget(addPUButton);

        removePUButton = Button
                .builder(Component.translatable("bellamod.admin.stats.remove_pu_button"), b -> removePU())
                .bounds(buttonX + buttonSize + 2, buttonY, buttonSize, buttonSize)
                .tooltip(Tooltip
                        .create(Component.translatable("bellamod.admin.stats.remove_pu")))
                .build();
        screen.addPublicWidget(removePUButton);

        addPUButton.setFGColor(0xFF55FF55);
        removePUButton.setFGColor(0xFFFF5555);
    }

    private void addPU() {
        NetworkHandler.sendToServer(
                new AdminActionPacket(targetPlayerUUID, AdminActionPacket.ActionType.ADD_PU, UUID.randomUUID(), 1));
    }

    private void removePU() {
        NetworkHandler.sendToServer(
                new AdminActionPacket(targetPlayerUUID, AdminActionPacket.ActionType.REMOVE_PU, UUID.randomUUID(), 1));
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = leftPos + 10;
        int y = topPos + 24;

        g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.title"), x,
                topPos + 6, 0xFFFFFF, false);

        PlayerCharacterData data = screen.getData();
        if (data == null) {
            g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.loading"), x, y,
                    0xAAAAAA, false);
            return;
        }

        int availablePoints = data.getAvailableSkillPoints();
        String pointsText = Component.translatable("bellamod.character.stats.points_available", availablePoints)
                .getString();
        g.drawString(Minecraft.getInstance().font, pointsText, x, topPos + 18,
                availablePoints > 0 ? 0xFF55FF55 : 0xFFFF5555, false);

        int statY = y + 12;

        // Get race template and calculate actual base stats
        RaceTemplate raceTemplate = null;
        int raceBaseStrength = data.getBaseStrength();
        int raceBaseAgility = data.getBaseAgility();
        int raceBaseIntelligence = data.getBaseIntelligence();

        if (data.getRaceId() != null && !data.getRaceId().isEmpty()) {
            raceTemplate = RaceTemplateManager.getInstance().get(data.getRaceId());
            if (raceTemplate != null) {
                raceBaseStrength = raceTemplate.getBaseStrength();
                raceBaseAgility = raceTemplate.getBaseAgility();
                raceBaseIntelligence = raceTemplate.getBaseIntelligence();
            }
        }

        statY = renderStatLine(g, mouseX, mouseY, x, statY, "bellamod.stat.strength", raceBaseStrength,
                data.getStrength(), buildSources(data, StatKey.STRENGTH, raceTemplate), raceTemplate);

        statY = renderStatLine(g, mouseX, mouseY, x, statY, "bellamod.stat.agility", raceBaseAgility,
                data.getAgility(), buildSources(data, StatKey.AGILITY, raceTemplate), raceTemplate);

        statY = renderStatLine(g, mouseX, mouseY, x, statY, "bellamod.stat.intelligence", raceBaseIntelligence,
                data.getIntelligence(), buildSources(data, StatKey.INTELLIGENCE, raceTemplate), raceTemplate);

        int listTop = statY + 10;
        g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.abilities"), x,
                listTop, 0xFFFFFF, false);

        int clipX1 = leftPos + 8;
        int clipY1 = listTop + 14;
        int clipX2 = leftPos + width - 8;
        int clipY2 = topPos + height - 10;

        for (AbilityActionButton btn : abilityButtons) {
            screen.removePublicWidget(btn.button);
        }
        abilityButtons.clear();

        List<CharacterAbility> abilities = data.getAbilities();
        if (abilities == null)
            abilities = List.of();

        abilities = abilities.stream()
                .filter(a -> a.getStatus() != AbilityStatus.REJECTED)
                .collect(Collectors.toList());

        Map<String, CharacterAbility> groupedAbilities = new HashMap<>();
        for (CharacterAbility ability : abilities) {
            String templateId = ability.getTemplateId();
            if (templateId == null || templateId.isEmpty())
                continue;

            CharacterAbility existing = groupedAbilities.get(templateId);
            if (existing == null) {
                groupedAbilities.put(templateId, ability);
            } else {
                if (ability.getLevel() > existing.getLevel()) {
                    groupedAbilities.put(templateId, ability);
                }
            }
        }

        abilities = new ArrayList<>(groupedAbilities.values());

        int adjustedClipY1 = clipY1 - 12;
        g.enableScissor(clipX1, adjustedClipY1, clipX2, clipY2);

        int innerY = clipY1 - scroll;
        int buttonX = clipX2 - 62;

        if (abilities.isEmpty()) {
            g.drawString(Minecraft.getInstance().font, Component.translatable("bellamod.character.stats.no_abilities"),
                    x, innerY, 0xAAAAAA, false);
            int contentHeight = 16;
            int viewHeight = (clipY2 - clipY1);
            maxScroll = Math.max(0, contentHeight - viewHeight);
        } else {
            Map<AbilityType, List<CharacterAbility>> abilitiesByCategory = new EnumMap<>(AbilityType.class);
            for (CharacterAbility a : abilities) {
                AbilityType type = a.getType();
                abilitiesByCategory.computeIfAbsent(type, k -> new ArrayList<>()).add(a);
            }

            List<AbilityType> sortedCategories = abilitiesByCategory.keySet().stream()
                    .sorted(Comparator.comparing(Enum::name))
                    .toList();

            int maxNameWidth = 0;
            for (AbilityType category : sortedCategories) {
                List<CharacterAbility> categoryAbilities = abilitiesByCategory.get(category);
                categoryAbilities.sort(Comparator.comparing(a -> getAbilityName(a).toLowerCase()));
                for (CharacterAbility a : categoryAbilities) {
                    String name = getAbilityName(a);
                    int nameWidth = Minecraft.getInstance().font.width("• " + name);
                    maxNameWidth = Math.max(maxNameWidth, nameWidth);
                }
            }

            int totalItems = abilities.size() + sortedCategories.size();
            int contentHeight = Math.max(16, totalItems * 14 + sortedCategories.size() * 2 + 6);
            int viewHeight = (clipY2 - clipY1);
            maxScroll = Math.max(0, contentHeight - viewHeight);
            scroll = clamp(scroll, 0, maxScroll);

            for (AbilityType category : sortedCategories) {
                List<CharacterAbility> categoryAbilities = abilitiesByCategory.get(category);
                categoryAbilities.sort(Comparator.comparing(a -> getAbilityName(a).toLowerCase()));

                String categoryName = Component.translatable("bellamod.ability.type." + category.name().toLowerCase())
                        .getString();
                g.drawString(Minecraft.getInstance().font, Component.literal("§l" + categoryName), x, innerY,
                        0xFFAAAAAA, false);
                innerY += 14;

                for (CharacterAbility ability : categoryAbilities) {
                    int starY = innerY - 2;
                    if (innerY + 14 >= clipY1 && starY + 12 < clipY2 && starY >= clipY1 - 12) {
                        AbilityStatus status = ability.getStatus();
                        String name = getAbilityName(ability);
                        int level = ability.getLevel();

                        int nameColor = 0xFFFFCC;
                        if (status == AbilityStatus.PENDING) {
                            nameColor = 0xFFFFFF55;
                        } else if (status == AbilityStatus.APPROVED) {
                            nameColor = 0xFF5555FF;
                        } else if (status == AbilityStatus.REJECTED) {
                            nameColor = 0xFFFF5555;
                        }

                        String bulletPoint = Component.translatable("bellamod.gui.bullet_point").getString();
                        g.drawString(Minecraft.getInstance().font, Component.literal(bulletPoint + name), x, innerY,
                                nameColor,
                                false);

                        int starX = x + maxNameWidth + 8;
                        int starsWidth = (StarRenderer.getStarHeight() + 2) * 5 - 2;
                        int compactTextColor = 0xFFFFCC;
                        int compactPadding = 4;
                        if (starX + starsWidth > buttonX - compactPadding) {
                            int starIconX = buttonX - compactPadding - (StarRenderer.getStarHeight() + 2);
                            int starIconY = innerY - 2;
                            StarRenderer.renderFilledStar(g, starIconX, starIconY);

                            String lvlText = "x" + level;
                            int lvlX = starIconX - 4 - Minecraft.getInstance().font.width(lvlText);
                            g.drawString(Minecraft.getInstance().font, Component.literal(lvlText), lvlX, innerY,
                                    compactTextColor, false);
                        } else {
                            renderLevelStars(g, starX, innerY, level);
                        }

                        boolean inView = innerY >= clipY1 && innerY + 14 <= clipY2;
                        if (inView) {
                            boolean hovered = mouseX >= x && mouseX < x + width - 60 && mouseY >= innerY
                                    && mouseY < innerY + 14;
                            if (hovered) {
                                List<Component> tooltip = buildAbilityTooltip(ability, level, status);
                                screen.queueTooltip(tooltip, mouseX, mouseY);
                            }
                        }

                        if (status == AbilityStatus.PENDING) {
                            int btnY = innerY;
                            int btnHeight = 14;
                            if (btnY + btnHeight >= clipY1 && btnY < clipY2) {
                                Button approveBtn = Button
                                        .builder(Component.translatable("bellamod.admin.stats.approve_button"),
                                                b -> approveAbility(ability.getId()))
                                        .bounds(buttonX, btnY, 18, btnHeight)
                                        .tooltip(Tooltip
                                                .create(Component.translatable("bellamod.admin.stats.approve_ability")))
                                        .build();
                                approveBtn.setFGColor(0xFF55FF55);
                                screen.addPublicWidget(approveBtn);
                                abilityButtons.add(new AbilityActionButton(approveBtn));

                                Button rejectBtn = Button
                                        .builder(Component.translatable("bellamod.admin.stats.reject_button"),
                                                b -> rejectAbility(ability.getId()))
                                        .bounds(buttonX + 20, btnY, 18, btnHeight)
                                        .tooltip(Tooltip
                                                .create(Component.translatable("bellamod.admin.stats.reject_ability")))
                                        .build();
                                rejectBtn.setFGColor(0xFFFF5555);
                                screen.addPublicWidget(rejectBtn);
                                abilityButtons.add(new AbilityActionButton(rejectBtn));
                            }
                        }

                        if (status == AbilityStatus.APPROVED) {
                            int btnY = innerY;
                            int btnHeight = 14;
                            if (btnY + btnHeight >= clipY1 && btnY < clipY2) {
                                Button levelUpBtn = Button
                                        .builder(Component.translatable("bellamod.admin.stats.level_up_button"),
                                                b -> levelUpAbility(ability.getId()))
                                        .bounds(buttonX, btnY, 18, btnHeight)
                                        .tooltip(Tooltip.create(Component.translatable("bellamod.admin.stats.level_up_ability")))
                                        .build();
                                levelUpBtn.setFGColor(0xFF55FF55);
                                AbilityTemplate levelTemplate = AbilityTemplateManager.getInstance()
                                        .get(ability.getTemplateId());
                                int maxLevel = levelTemplate != null ? levelTemplate.getMaxLevel() : 5;
                                levelUpBtn.active = ability.getLevel() < maxLevel;
                                screen.addPublicWidget(levelUpBtn);
                                abilityButtons.add(new AbilityActionButton(levelUpBtn));

                                Button levelDownBtn = Button
                                        .builder(Component.translatable("bellamod.admin.stats.level_down_button"),
                                                b -> levelDownAbility(ability.getId()))
                                        .bounds(buttonX + 20, btnY, 18, btnHeight)
                                        .tooltip(Tooltip.create(Component.translatable("bellamod.admin.stats.level_down_ability")))
                                        .build();
                                levelDownBtn.setFGColor(0xFFFFAA00);
                                screen.addPublicWidget(levelDownBtn);
                                abilityButtons.add(new AbilityActionButton(levelDownBtn));

                                Button removeBtn = Button
                                        .builder(Component.translatable("bellamod.admin.stats.remove_button"),
                                                b -> removeAbility(ability.getId()))
                                        .bounds(buttonX + 40, btnY, 18, btnHeight)
                                        .tooltip(Tooltip.create(Component.translatable("bellamod.admin.stats.remove_ability")))
                                        .build();
                                removeBtn.setFGColor(0xFFFF5555);
                                screen.addPublicWidget(removeBtn);
                                abilityButtons.add(new AbilityActionButton(removeBtn));
                            }
                        }
                    }
                    innerY += 14;
                }
                innerY += 2;
            }
        }

        g.disableScissor();

        renderScrollbar(g, clipX2 - 6, clipY1, clipY2, scroll, maxScroll);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int x1 = leftPos + 8;
        int y1 = topPos + 24 + 14 * 4 + 10 + 14;
        int x2 = leftPos + width - 8;
        int y2 = topPos + height - 10;

        if (mouseX >= x1 && mouseX < x2 && mouseY >= y1 && mouseY < y2) {
            scroll -= (int) (delta * 12);
            scroll = clamp(scroll, 0, maxScroll);
            return true;
        }
        return false;
    }

    private int renderStatLine(
            GuiGraphics g, int mouseX, int mouseY, int x, int y, String statKeyTranslation, int base, int total,
            List<AbilitySource> sources, RaceTemplate raceTemplate) {
        int delta = total - base;

        g.drawString(Minecraft.getInstance().font, Component.translatable(statKeyTranslation), x, y, 0xA0A0A0, false);

        String arrow = Component.translatable("bellamod.stat.value_arrow").getString();
        String deltaSign = delta >= 0 ? Component.translatable("bellamod.stat.delta_positive").getString() : "";
        String valueText = base + arrow + total + " (" + deltaSign + delta + ")";
        // Adjust value position to use more of the wider panel
        int valueX = x + 140;
        int valueW = 160;

        int color = delta > 0 ? 0xFF55FF55 : (delta < 0 ? 0xFFFF5555 : 0xFFFFFFFF);
        g.drawString(Minecraft.getInstance().font, Component.literal(valueText), valueX, y, color, false);

        // Show tooltip on hover if there are any modifiers or if we want to show base
        // stat info
        if (isHovered(mouseX, mouseY, valueX, y, valueW, 12)) {
            screen.queueTooltip(buildTooltip(statKeyTranslation, base, total, sources, raceTemplate), mouseX, mouseY);
        }

        return y + 18; // Increased spacing between stat lines
    }

    private boolean isHovered(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private List<Component> buildTooltip(String statTranslationKey, int base, int total, List<AbilitySource> sources,
            RaceTemplate raceTemplate) {
        List<Component> out = new ArrayList<>();

        out.add(Component.translatable(statTranslationKey));
        out.add(Component.literal(" "));
        out.add(Component.translatable("bellamod.stats.tooltip.calculation_breakdown")
                .withStyle(net.minecraft.ChatFormatting.GRAY));

        // Show base stat from race
        String bulletPoint = Component.translatable("bellamod.gui.bullet_point").getString();
        String baseText = Component.translatable("bellamod.stats.tooltip.base_from_race").getString();
        if (raceTemplate != null) {
            String raceName = TextSanitizer.stripLegacyFormatting(raceTemplate.getName());
            baseText += " (" + raceName + ")";
        }
        out.add(Component.literal("  " + bulletPoint + baseText + ": " + base));

        if (sources.isEmpty()) {
            out.add(Component.literal(" "));
            out.add(Component.translatable("bellamod.stats.tooltip.no_modifiers"));
            out.add(Component.literal(" "));
            out.add(Component
                    .literal("  " + Component.translatable("bellamod.stats.tooltip.total").getString() + ": " + total));
            return out;
        }

        Map<Group, List<AbilitySource>> grouped = new EnumMap<>(Group.class);
        for (Group g : Group.values())
            grouped.put(g, new ArrayList<>());
        for (AbilitySource s : sources)
            grouped.get(s.group).add(s);

        for (Group group : Group.values()) {
            List<AbilitySource> list = grouped.get(group);
            if (list.isEmpty())
                continue;

            out.add(Component.literal(" "));
            out.add(Component.translatable(group.translationKey));

            Map<String, Integer> aggregated = new HashMap<>();
            for (AbilitySource s : list) {
                aggregated.merge(s.name, s.value, Integer::sum);
            }

            aggregated.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                    .forEach(entry -> {
                        String sign = entry.getValue() >= 0
                                ? Component.translatable("bellamod.stat.delta_positive").getString()
                                : "";
                        out.add(Component
                                .literal("  " + bulletPoint + entry.getKey() + ": " + sign + entry.getValue()));
                    });
        }

        // Show total at the end
        out.add(Component.literal(" "));
        out.add(Component
                .literal("  " + Component.translatable("bellamod.stats.tooltip.total").getString() + ": " + total)
                .withStyle(net.minecraft.ChatFormatting.GOLD));

        return out;
    }

    private List<AbilitySource> buildSources(PlayerCharacterData data, StatKey stat, RaceTemplate raceTemplate) {
        List<AbilitySource> out = new ArrayList<>();

        // Add race base (shown as base, not as a modifier)
        // Race base is already included in the base value shown, so we don't add it
        // here

        // Add modifiers from race attributes
        if (raceTemplate != null) {
            // Positive attributes
            for (RaceAttribute attr : raceTemplate.getPositiveAttributes()) {
                int v = switch (stat) {
                    case STRENGTH -> attr.getStrengthBonus();
                    case AGILITY -> attr.getAgilityBonus();
                    case INTELLIGENCE -> attr.getIntelligenceBonus();
                };
                if (v != 0) {
                    String name = TextSanitizer.stripLegacyFormatting(attr.getName());
                    out.add(new AbilitySource(
                            Group.RACIAL, name + " (" + Component
                                    .translatable("bellamod.admin.race.create.positive_attributes").getString() + ")",
                            v));
                }
            }
            // Negative attributes
            for (RaceAttribute attr : raceTemplate.getNegativeAttributes()) {
                int v = switch (stat) {
                    case STRENGTH -> attr.getStrengthBonus();
                    case AGILITY -> attr.getAgilityBonus();
                    case INTELLIGENCE -> attr.getIntelligenceBonus();
                };
                if (v != 0) {
                    String name = TextSanitizer.stripLegacyFormatting(attr.getName());
                    out.add(new AbilitySource(
                            Group.RACIAL, name + " (" + Component
                                    .translatable("bellamod.admin.race.create.negative_attributes").getString() + ")",
                            v));
                }
            }
        }

        // Add modifiers from selected specialization
        if (raceTemplate != null && data.getRaceSpecialization() != null && !data.getRaceSpecialization().isEmpty()) {
            for (RaceSpecialization spec : raceTemplate.getSpecializations()) {
                if (spec.getId().equals(data.getRaceSpecialization())) {
                    int v = switch (stat) {
                        case STRENGTH -> spec.getStrengthBonus();
                        case AGILITY -> spec.getAgilityBonus();
                        case INTELLIGENCE -> spec.getIntelligenceBonus();
                    };
                    if (v != 0) {
                        String name = TextSanitizer.stripLegacyFormatting(spec.getName());
                        out.add(new AbilitySource(
                                Group.RACIAL, name + " (" + Component
                                        .translatable("bellamod.admin.race.create.specializations").getString() + ")",
                                v));
                    }
                    break;
                }
            }
        }

        // Add modifiers from abilities
        List<CharacterAbility> abilities = data.getAbilities();
        if (abilities != null) {
            for (CharacterAbility a : abilities) {
                if (a.getStatus() != AbilityStatus.APPROVED)
                    continue;

                int v = switch (stat) {
                    case STRENGTH -> a.getStrengthModifier();
                    case AGILITY -> a.getAgilityModifier();
                    case INTELLIGENCE -> a.getIntelligenceModifier();
                };

                if (v != 0)
                    out.add(new AbilitySource(detectGroup(a), getAbilityName(a), v));
            }
        }
        return out;
    }

    private Group detectGroup(CharacterAbility a) {
        String id = a.getTemplateId() != null ? a.getTemplateId().toLowerCase() : "";
        if (id.startsWith("offensive_") || id.startsWith("combat_"))
            return Group.OFFENSIVE;
        if (id.startsWith("defensive_"))
            return Group.DEFENSIVE;
        if (id.startsWith("craft_") || id.startsWith("rzemioslo_"))
            return Group.CRAFT;
        if (id.startsWith("science_") || id.startsWith("nauka_"))
            return Group.SCIENCE;
        if (id.startsWith("adaptation_") || id.startsWith("przystosowanie_"))
            return Group.ADAPTATION;
        if (id.startsWith("magic_") || id.startsWith("magia_"))
            return Group.MAGIC;
        if (id.startsWith("racial_") || id.startsWith("rasowe_"))
            return Group.RACIAL;
        return Group.OFFENSIVE;
    }

    private void renderScrollbar(GuiGraphics g, int x, int y1, int y2, int scroll, int maxScroll) {
        int h = y2 - y1;
        g.fill(x, y1, x + 2, y2, 0xFF2A2A2A);
        if (maxScroll <= 0)
            return;
        int thumbH = Math.max(12, (int) (h * (h / (double) (h + maxScroll))));
        int thumbY = y1 + (int) ((h - thumbH) * (scroll / (double) maxScroll));
        g.fill(x, thumbY, x + 2, thumbY + thumbH, 0xFFB0B0B0);
    }

    private List<Component> buildAbilityTooltip(CharacterAbility ability, int level, AbilityStatus status) {
        List<Component> tooltip = new ArrayList<>();

        String name = getAbilityName(ability);
        tooltip.add(Component.literal(name));

        String templateId = ability.getTemplateId();
        if (templateId != null && !templateId.isEmpty()) {
            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            AbilityTemplate template = manager.get(templateId);
            if (template != null && template.getDescription() != null && !template.getDescription().isEmpty()) {
                tooltip.add(Component.literal(" "));
                for (String line : template.getDescription().split("\n")) {
                    tooltip.add(Component.literal(TextSanitizer.colorizeLegacy(line)));
                }
            }
            if (template != null) {
                tooltip.addAll(net.wisienek.bellamod.client.gui.AbilityUiText.ruleLines(template));
            }
        }

        tooltip.add(Component.literal(" "));
        tooltip.add(Component.translatable("bellamod.ability.tooltip.level", level));

        int strMod = ability.getStrengthModifier();
        int agiMod = ability.getAgilityModifier();
        int intMod = ability.getIntelligenceModifier();

        if (strMod != 0 || agiMod != 0 || intMod != 0) {
            tooltip.add(Component.literal(" "));
            tooltip.add(Component.translatable("bellamod.ability.tooltip.modifiers"));
            String bulletPoint = Component.translatable("bellamod.gui.bullet_point").getString();
            if (strMod != 0) {
                String sign = strMod >= 0
                        ? Component.translatable("bellamod.stat.delta_positive").getString()
                        : "";
                tooltip.add(Component.literal(
                        "  " + bulletPoint + Component.translatable("bellamod.stat.strength").getString() + ": " + sign
                                + strMod));
            }
            if (agiMod != 0) {
                String sign = agiMod >= 0
                        ? Component.translatable("bellamod.stat.delta_positive").getString()
                        : "";
                tooltip.add(Component.literal(
                        "  " + bulletPoint + Component.translatable("bellamod.stat.agility").getString() + ": " + sign
                                + agiMod));
            }
            if (intMod != 0) {
                String sign = intMod >= 0
                        ? Component.translatable("bellamod.stat.delta_positive").getString()
                        : "";
                tooltip.add(Component.literal(
                        "  " + bulletPoint + Component.translatable("bellamod.stat.intelligence").getString() + ": "
                                + sign
                                + intMod));
            }
        }

        return tooltip;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static String getAbilityName(CharacterAbility a) {
        String customName = a.getCustomName();
        if (customName != null && !customName.isBlank()) {
            return TextSanitizer.colorizeLegacy(customName);
        }
        String templateId = a.getTemplateId();
        if (templateId != null && !templateId.isEmpty()) {
            AbilityTemplate template = AbilityTemplateManager.getInstance().get(templateId);
            if (template != null && template.getName() != null && !template.getName().isBlank()) {
                return TextSanitizer.colorizeLegacy(template.getName());
            }
            return templateId;
        }
        return Component.translatable("bellamod.ability.unknown").getString();
    }

    private static void renderLevelStars(GuiGraphics g, int x, int y, int level) {
        int starY = y - 2;
        for (int i = 1; i <= 5; i++) {
            int starX = x + (i - 1) * (StarRenderer.getStarHeight() + 2);
            if (i <= level) {
                StarRenderer.renderFilledStar(g, starX, starY);
            } else {
                StarRenderer.renderOutlinedStar(g, starX, starY);
            }
        }
    }

    private enum StatKey {
        STRENGTH, AGILITY, INTELLIGENCE
    }

    private enum Group {
        OFFENSIVE("bellamod.ability.type.offensive"),
        DEFENSIVE("bellamod.ability.type.defensive"),
        CRAFT("bellamod.ability.type.craft"),
        SCIENCE("bellamod.ability.type.science"),
        ADAPTATION("bellamod.ability.type.adaptation"),
        MAGIC("bellamod.ability.type.magic"),
        RACIAL("bellamod.ability.type.racial");

        final String translationKey;

        Group(String translationKey) {
            this.translationKey = translationKey;
        }
    }

    private record AbilitySource(Group group, String name, int value) {
    }

    private void approveAbility(UUID abilityId) {
        NetworkHandler.sendToServer(
                new AdminActionPacket(targetPlayerUUID, AdminActionPacket.ActionType.APPROVE_ABILITY, abilityId, 0));
    }

    private void rejectAbility(UUID abilityId) {
        NetworkHandler.sendToServer(
                new AdminActionPacket(targetPlayerUUID, AdminActionPacket.ActionType.REJECT_ABILITY, abilityId, 0));
    }

    private void removeAbility(UUID abilityId) {
        NetworkHandler.sendToServer(
                new AdminActionPacket(targetPlayerUUID, AdminActionPacket.ActionType.REMOVE_ABILITY, abilityId, 0));
    }

    private void levelUpAbility(UUID abilityId) {
        NetworkHandler.sendToServer(
                new AdminActionPacket(targetPlayerUUID, AdminActionPacket.ActionType.LEVEL_UP_ABILITY, abilityId, 0));
    }

    private void levelDownAbility(UUID abilityId) {
        NetworkHandler.sendToServer(
                new AdminActionPacket(targetPlayerUUID, AdminActionPacket.ActionType.LEVEL_DOWN_ABILITY, abilityId, 0));
    }

    private static class AbilityActionButton {
        final Button button;

        AbilityActionButton(Button button) {
            this.button = button;
        }
    }
}
