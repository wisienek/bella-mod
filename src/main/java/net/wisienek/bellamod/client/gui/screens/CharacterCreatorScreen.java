package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.gui.extensions.AbilitiesStepContent;
import net.wisienek.bellamod.client.gui.extensions.ConfirmationStepContent;
import net.wisienek.bellamod.client.gui.extensions.GenericInfoStepContent;
import net.wisienek.bellamod.client.gui.extensions.RaceSelectionStepContent;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.ClientServerConfigCache;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestInitialSkillPointsPacket;
import net.wisienek.bellamod.network.packets.SubmitCharacterCreationPacket;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CharacterCreatorScreen extends Screen {

    private static final int BASE_PANEL_WIDTH = 400;
    private static final int BASE_PANEL_HEIGHT = 380;
    private int leftPos;
    private int topPos;
    private int panelWidth;
    private int panelHeight;

    private int currentStep = 0;
    private static final int STEP_GENERIC_INFO = 0;
    private static final int STEP_RACE_SELECTION = 1;
    private static final int STEP_ABILITIES = 2;
    private static final int STEP_CONFIRMATION = 3;

    private GenericInfoStepContent genericInfoStep;
    private RaceSelectionStepContent raceSelectionStep;
    private AbilitiesStepContent abilitiesStep;
    private ConfirmationStepContent confirmationStep;

    private String cachedName = "";
    private String cachedLastname = "";
    private String cachedAge = "";
    private String cachedLooksAge = "";
    private String cachedDateOfBirth = "";
    private String cachedForumUrl = "";
    private String cachedDescription = "";
    private String cachedPersonality = "";
    private String cachedAppearance = "";
    private String cachedOocNotes = "";

    private RaceTemplate selectedRace;
    private String selectedRaceId;
    private String selectedSpecializationId;
    private final Set<String> selectedAttributeIds = new HashSet<>();
    private int availablePoints = 35;
    private boolean configRequested = false;

    private final Map<String, Integer> selectedAbilities = new HashMap<>();

    private String errorMessage = null;
    private int errorMessageTimer = 0;

    public CharacterCreatorScreen() {
        super(Component.translatable("bellamod.character.creation.title"));
    }

    public <T extends AbstractWidget> T addPublicWidget(T widget) {
        return addRenderableWidget(widget);
    }

    public void removePublicWidget(AbstractWidget widget) {
        removeWidget(widget);
    }

    @Override
    protected void init() {
        super.init();
        panelWidth = GuiScaleHelper.scaledWidth(BASE_PANEL_WIDTH);
        panelHeight = GuiScaleHelper.scaledHeight(BASE_PANEL_HEIGHT);
        leftPos = GuiScaleHelper.centerX(panelWidth);
        topPos = GuiScaleHelper.centerY(panelHeight);

        if (!configRequested) {
            configRequested = true;
            availablePoints = ClientServerConfigCache.getInitialSkillPoints();
            NetworkHandler.sendToServer(new RequestInitialSkillPointsPacket());
        } else {
            availablePoints = ClientServerConfigCache.getInitialSkillPoints();
        }

        clearWidgets();
        initCurrentStep();
    }

    private void initCurrentStep() {
        switch (currentStep) {
            case STEP_GENERIC_INFO:
                genericInfoStep = new GenericInfoStepContent(this, leftPos, topPos, panelWidth, panelHeight,
                        v -> cachedName = v, v -> cachedLastname = v, v -> cachedAge = v, v -> cachedLooksAge = v,
                        v -> cachedDateOfBirth = v, v -> cachedForumUrl = v, v -> cachedDescription = v,
                        v -> cachedPersonality = v, v -> cachedAppearance = v, v -> cachedOocNotes = v,
                        () -> cachedName, () -> cachedLastname, () -> cachedAge, () -> cachedLooksAge,
                        () -> cachedDateOfBirth, () -> cachedForumUrl, () -> cachedDescription,
                        () -> cachedPersonality, () -> cachedAppearance, () -> cachedOocNotes,
                        this::nextStep);
                genericInfoStep.init();
                break;
            case STEP_RACE_SELECTION:
                raceSelectionStep = new RaceSelectionStepContent(this, leftPos, topPos, panelWidth, panelHeight,
                        () -> selectedRace, r -> selectedRace = r,
                        () -> selectedRaceId, id -> selectedRaceId = id,
                        () -> selectedSpecializationId, id -> selectedSpecializationId = id,
                        () -> selectedAttributeIds,
                        () -> availablePoints,
                        unused -> calculateTotalCost(),
                        this::showErrorMessage,
                        this::previousStep, this::nextStep);
                raceSelectionStep.init();
                break;
            case STEP_ABILITIES:
                abilitiesStep = new AbilitiesStepContent(this, leftPos, topPos, panelWidth, panelHeight,
                        () -> selectedAbilities,
                        () -> availablePoints,
                        unused -> calculateTotalCost(),
                        this::calculateCumulativeAbilityCost,
                        this::showErrorMessage,
                        this::previousStep, this::nextStep);
                abilitiesStep.init();
                break;
            case STEP_CONFIRMATION:
                confirmationStep = new ConfirmationStepContent(this, leftPos, topPos, panelWidth, panelHeight,
                        () -> cachedName, () -> cachedLastname, () -> cachedAge, () -> cachedLooksAge,
                        () -> cachedDateOfBirth, () -> cachedForumUrl,
                        () -> cachedDescription.isEmpty()
                                ? (genericInfoStep != null ? genericInfoStep.getDescription() : "")
                                : cachedDescription,
                        () -> cachedPersonality,
                        () -> cachedAppearance.isEmpty()
                                ? (genericInfoStep != null ? genericInfoStep.getAppearance() : "")
                                : cachedAppearance,
                        () -> cachedOocNotes.isEmpty() ? (genericInfoStep != null ? genericInfoStep.getOocNotes() : "")
                                : cachedOocNotes,
                        () -> selectedRace, () -> selectedSpecializationId, () -> selectedAttributeIds,
                        () -> selectedAbilities,
                        unused -> calculateTotalCost(),
                        this::calculateCumulativeAbilityCost,
                        (spec, unused) -> raceSelectionStep != null ? raceSelectionStep.buildSpecializationTooltip(spec)
                                : new ArrayList<>(),
                        (attr, unused) -> raceSelectionStep != null ? raceSelectionStep.buildAttributeTooltip(attr)
                                : new ArrayList<>(),
                        this::previousStep, this::submitCharacter);
                confirmationStep.init();
                break;
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + panelWidth, topPos + panelHeight, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + panelWidth - 1, topPos + panelHeight - 1, bgColor);

        String title = getStepTitle();
        g.drawString(font, title, leftPos + 20, topPos + 10, 0xFFFFFF, false);

        String stepText = Component.translatable("bellamod.character.creation.step", currentStep + 1, 4).getString();
        int stepTextWidth = font.width(stepText);
        g.drawString(font, stepText, leftPos + panelWidth - stepTextWidth - 20, topPos + 10, 0xAAAAAA, false);

        switch (currentStep) {
            case STEP_GENERIC_INFO:
                if (genericInfoStep != null) {
                    genericInfoStep.render(g, mouseX, mouseY);
                }
                break;
            case STEP_RACE_SELECTION:
                if (raceSelectionStep != null) {
                    raceSelectionStep.render(g, mouseX, mouseY);
                }
                break;
            case STEP_ABILITIES:
                if (abilitiesStep != null) {
                    abilitiesStep.render(g, mouseX, mouseY);
                }
                break;
            case STEP_CONFIRMATION:
                if (confirmationStep != null) {
                    confirmationStep.render(g, mouseX, mouseY);
                }
                break;
        }

        if (errorMessage != null && errorMessageTimer > 0) {
            int errorY = topPos + panelHeight - 50;
            int errorWidth = font.width(errorMessage);
            int errorX = leftPos + (panelWidth - errorWidth) / 2;
            g.fill(errorX - 2, errorY - 1, errorX + errorWidth + 2, errorY + 9, 0xCC000000);
            g.drawString(font, errorMessage, errorX, errorY, 0xFFFF5555, false);
            errorMessageTimer--;
            if (errorMessageTimer <= 0) {
                errorMessage = null;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private String getStepTitle() {
        switch (currentStep) {
            case STEP_GENERIC_INFO:
                return Component.translatable("bellamod.character.creation.step.generic_info").getString();
            case STEP_RACE_SELECTION:
                return Component.translatable("bellamod.character.creation.step.race_selection").getString();
            case STEP_ABILITIES:
                return Component.translatable("bellamod.character.creation.step.abilities").getString();
            case STEP_CONFIRMATION:
                return Component.translatable("bellamod.character.creation.step.confirmation").getString();
            default:
                return "";
        }
    }

    private int calculateTotalCost() {
        int cost = 0;
        if (selectedRace != null) {
            if (selectedSpecializationId != null) {
                for (RaceSpecialization spec : selectedRace.getSpecializations()) {
                    if (spec.getId().equals(selectedSpecializationId)) {
                        cost += spec.getPuCost();
                        break;
                    }
                }
            }
            for (RaceAttribute attr : selectedRace.getPositiveAttributes()) {
                if (selectedAttributeIds.contains(attr.getId())) {
                    cost += attr.getPuCost();
                }
            }
        }
        for (Map.Entry<String, Integer> entry : selectedAbilities.entrySet()) {
            AbilityTemplate ability = AbilityTemplateManager.getInstance().get(entry.getKey());
            if (ability != null) {
                cost += calculateCumulativeAbilityCost(ability, entry.getValue());
            }
        }
        return cost;
    }

    private int calculateCumulativeAbilityCost(AbilityTemplate ability, int level) {
        int totalCost = 0;
        for (int i = 1; i <= level; i++) {
            totalCost += ability.calculateCost(i);
        }
        return totalCost;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        switch (currentStep) {
            case STEP_GENERIC_INFO:
                if (genericInfoStep != null && genericInfoStep.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
                break;
            case STEP_RACE_SELECTION:
                if (raceSelectionStep != null && raceSelectionStep.handleButtonClick(mouseX, mouseY, button)) {
                    return true;
                }
                break;
            case STEP_ABILITIES:
                if (abilitiesStep != null && abilitiesStep.handleButtonClick(mouseX, mouseY, button)) {
                    return true;
                }
                break;
            case STEP_CONFIRMATION:
                if (confirmationStep != null && confirmationStep.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
                break;
        }

        if (super.mouseClicked(mouseX, mouseY, button))
            return true;

        switch (currentStep) {
            case STEP_RACE_SELECTION:
                if (raceSelectionStep != null) {
                    return raceSelectionStep.mouseClicked(mouseX, mouseY, button);
                }
                break;
            case STEP_ABILITIES:
                if (abilitiesStep != null) {
                    return abilitiesStep.mouseClicked(mouseX, mouseY, button);
                }
                break;
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        switch (currentStep) {
            case STEP_GENERIC_INFO:
                if (genericInfoStep != null) {
                    return genericInfoStep.mouseScrolled(mouseX, mouseY, delta);
                }
                break;
            case STEP_RACE_SELECTION:
                if (raceSelectionStep != null) {
                    return raceSelectionStep.mouseScrolled(mouseX, mouseY, delta);
                }
                break;
            case STEP_ABILITIES:
                if (abilitiesStep != null) {
                    return abilitiesStep.mouseScrolled(mouseX, mouseY, delta);
                }
                break;
            case STEP_CONFIRMATION:
                if (confirmationStep != null) {
                    return confirmationStep.mouseScrolled(mouseX, mouseY, delta);
                }
                break;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void nextStep() {
        if (validateCurrentStep()) {
            if (currentStep < STEP_CONFIRMATION) {
                currentStep++;
                init();
            }
        }
    }

    private void previousStep() {
        if (currentStep > 0) {
            currentStep--;
            init();
        }
    }

    private boolean validateCurrentStep() {
        switch (currentStep) {
            case STEP_GENERIC_INFO:
                if (genericInfoStep != null && !genericInfoStep.validate()) {
                    if (cachedName.trim().isEmpty()) {
                        showErrorMessage(
                                Component.translatable("bellamod.character.creation.error.name_required").getString());
                    } else if (cachedAge.trim().isEmpty()) {
                        showErrorMessage(
                                Component.translatable("bellamod.character.creation.error.age_required").getString());
                    }
                    return false;
                }
                return true;
            case STEP_RACE_SELECTION:
                if (raceSelectionStep != null && !raceSelectionStep.validate()) {
                    showErrorMessage(
                            Component.translatable("bellamod.character.creation.error.race_required").getString());
                    return false;
                }
                return true;
            case STEP_ABILITIES:
                return true;
            default:
                return true;
        }
    }

    private void submitCharacter() {
        if (!validateCurrentStep()) {
            return;
        }

        String name = cachedName.trim();
        String lastname = cachedLastname.trim();
        String ageStr = cachedAge;
        String looksAgeStr = cachedLooksAge;
        int age = parseInt(ageStr, 0);
        int looksAge = parseInt(looksAgeStr, age);
        String dateOfBirth = cachedDateOfBirth.trim();
        String forumUrl = cachedForumUrl.trim();
        String description = cachedDescription.isEmpty() && genericInfoStep != null
                ? genericInfoStep.getDescription()
                : cachedDescription;
        String personality = cachedPersonality.trim();
        String appearance = cachedAppearance.isEmpty() && genericInfoStep != null
                ? genericInfoStep.getAppearance()
                : cachedAppearance;
        String oocNotes = cachedOocNotes.isEmpty() && genericInfoStep != null
                ? genericInfoStep.getOocNotes()
                : cachedOocNotes;

        if (selectedRace == null) {
            showErrorMessage(Component.translatable("bellamod.character.creation.error.race_required").getString());
            return;
        }

        List<String> attributeIds = new ArrayList<>(selectedAttributeIds);
        // Convert Map<String, Integer> to List<String> for packet (format:
        // "abilityId:level")
        List<String> abilityIds = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : selectedAbilities.entrySet()) {
            abilityIds.add(entry.getKey() + ":" + entry.getValue());
        }

        NetworkHandler.sendToServer(new SubmitCharacterCreationPacket(
                name, lastname, age, looksAge, dateOfBirth, forumUrl, description, personality, appearance, oocNotes,
                selectedRace.getId(), selectedSpecializationId, attributeIds, abilityIds));

        onClose();
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private void showErrorMessage(String message) {
        this.errorMessage = message;
        this.errorMessageTimer = 100;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static boolean shouldShowCreator() {
        PlayerCharacterData data = ClientCharacterDataCache.getData();
        if (data == null) {
            return true;
        }
        return data.getRaceId() == null || data.getRaceId().isEmpty();
    }

    public void updateInitialSkillPoints(int points) {
        this.availablePoints = points;
    }
}
