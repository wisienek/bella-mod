package net.wisienek.bellamod.testing.ui;

import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.screens.AbilitySelectionScreen;
import net.wisienek.bellamod.client.gui.screens.AdminAbilitySelectionScreen;
import net.wisienek.bellamod.client.gui.screens.AdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.client.gui.screens.PendingAbilitiesScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.data.AbilityAccess;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.util.TextSanitizer;

import java.util.List;
import java.util.UUID;

public final class UserAbilityScenario implements UiScenario {

	private enum Step {
		NEED_CHARACTER,
		OPEN_STATS,
		OPEN_SELECTION,
		FILTER_OPEN,
		STAGE,
		CONFIRM,
		WAIT_APPLIED,
		RESTORE_BEFORE_REQUEST,
		WAIT_RESTORED,
		CLEAR_REQUEST,
		WAIT_REQUEST_CLEAR,
		REOPEN_FOR_REQUEST,
		OPEN_REQUEST_SELECTION,
		CLICK_REQUEST,
		WAIT_PENDING,
		OPEN_PENDING,
		WAIT_APPROVED,
		RESTORE_BEFORE_GRANT,
		WAIT_GRANT_RESTORE,
		OPEN_GRANT,
		FILTER_GRANT,
		GRANT,
		WAIT_GRANT,
		OPEN_ADMIN_STATS,
		WAIT_ADMIN_STATS,
		REMOVE,
		WAIT_REMOVE,
		DONE
	}

	private Step step = Step.NEED_CHARACTER;
	private String openAbilityId;
	private String openAbilityName;

	@Override
	public String id() {
		return "user-ability";
	}

	@Override
	public List<String> dependsOn() {
		return List.of("admin-ability");
	}

	@Override
	public String stepName() {
		return step.name();
	}

	@Override
	public boolean tick(UiTest test) {
		switch (step) {
			case NEED_CHARACTER -> {
				if (CharacterCreatorScreen.shouldShowCreator()) {
					test.fail("user ability scenario needs a created character");
					step = Step.DONE;
					return true;
				}
				next(test);
			}
			case OPEN_STATS -> {
				test.mc().setScreen(new TabbedCharacterScreen(InventoryTopTab.STATS));
				next(test);
			}
			case OPEN_SELECTION -> {
				if (!test.waitScreen(TabbedCharacterScreen.class, "character panel opens for ability apply")) {
					return false;
				}
				test.check(test.clickRightIcon(), "open player ability selection");
				next(test);
			}
			case FILTER_OPEN -> {
				if (!test.waitScreen(AbilitySelectionScreen.class, "player ability selection opens")) {
					return false;
				}
				test.check(test.hasEditBox(), "player ability selection has a filter");
				pickOpenAbility(test);
				if (openAbilityName == null) {
					test.fail("no open ability available to apply");
					step = Step.RESTORE_BEFORE_REQUEST;
					test.nextStep();
					return false;
				}
				test.setFilter(openAbilityName);
				next(test);
			}
			case STAGE -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click("+"), "stage open ability");
				next(test);
			}
			case CONFIRM -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.ability.selection.confirm_button")), "confirm open ability");
				next(test);
			}
			case WAIT_APPLIED -> {
				if (!test.waitFor(test.hasAbility(openAbilityId, AbilityStatus.APPROVED), "open ability is applied")) {
					return false;
				}
				next(test);
			}
			case RESTORE_BEFORE_REQUEST -> {
				restoreIfOriginal(test);
				next(test);
			}
			case WAIT_RESTORED -> {
				if (!waitOriginalRestore(test, "character restored before request flow")) {
					return false;
				}
				next(test);
			}
			case CLEAR_REQUEST -> {
				test.clearTemplateAbility("test-request");
				next(test);
			}
			case WAIT_REQUEST_CLEAR -> {
				if (!test.waitFor(!test.hasAbility("test-request", AbilityStatus.PENDING)
						&& !test.hasAbility("test-request", AbilityStatus.APPROVED)
						&& !test.hasAbility("test-request", AbilityStatus.REJECTED),
						"request test ability is clear before request")) {
					return false;
				}
				next(test);
			}
			case REOPEN_FOR_REQUEST -> {
				test.mc().setScreen(new TabbedCharacterScreen(InventoryTopTab.STATS));
				next(test);
			}
			case OPEN_REQUEST_SELECTION -> {
				if (!test.waitScreen(TabbedCharacterScreen.class, "character panel reopens for request")) {
					return false;
				}
				if (test.stepTicks() < 2) {
					return false;
				}
				test.clickRightIcon();
				next(test);
			}
			case CLICK_REQUEST -> {
				if (!test.waitScreen(AbilitySelectionScreen.class, "ability selection reopens for request")) {
					return false;
				}
				AbilityTemplate request = AbilityTemplateManager.getInstance().get("test-request");
				if (request == null) {
					test.fail("request test ability missing");
					step = Step.RESTORE_BEFORE_GRANT;
					test.nextStep();
					return false;
				}
				test.setFilter(TextSanitizer.stripLegacyFormatting(request.getName()));
				test.clickFirstRow(400, 280, 50);
				next(test);
			}
			case WAIT_PENDING -> {
				if (!test.waitFor(test.hasAbility("test-request", AbilityStatus.PENDING),
						"request ability becomes pending")) {
					return false;
				}
				test.mc().setScreen(new PendingAbilitiesScreen(null));
				next(test);
			}
			case OPEN_PENDING -> {
				if (!test.waitScreen(PendingAbilitiesScreen.class, "pending abilities opens")) {
					return false;
				}
				if (test.stepTicks() < 15) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.admin.stats.approve_button")), "approve pending ability");
				next(test);
			}
			case WAIT_APPROVED -> {
				if (!test.waitFor(test.hasAbility("test-request", AbilityStatus.APPROVED),
						"approved request is on the character")) {
					return false;
				}
				next(test);
			}
			case RESTORE_BEFORE_GRANT -> {
				restoreIfOriginal(test);
				next(test);
			}
			case WAIT_GRANT_RESTORE -> {
				if (!waitOriginalRestore(test, "character restored before admin grant")) {
					return false;
				}
				test.mc().setScreen(new AdminAbilitySelectionScreen(null, test.mc().player.getUUID()));
				next(test);
			}
			case OPEN_GRANT -> {
				if (!test.waitScreen(AdminAbilitySelectionScreen.class, "admin grant screen opens")) {
					return false;
				}
				AbilityTemplate hidden = AbilityTemplateManager.getInstance().get("test-hidden");
				String filter = hidden != null ? TextSanitizer.stripLegacyFormatting(hidden.getName()) : "Test Hidden";
				test.setFilter(filter);
				next(test);
			}
			case FILTER_GRANT -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.admin.ability.add_free_button")),
						"admin grants ability for free");
				next(test);
			}
			case GRANT -> {
				if (!test.waitFor(test.hasAbility("test-hidden", AbilityStatus.APPROVED),
						"admin grant lands on the character")) {
					return false;
				}
				test.mc().setScreen(new AdminPanelScreen(test.mc().player.getUUID(),
						test.mc().player.getName().getString()));
				next(test);
			}
			case WAIT_GRANT -> {
				if (!test.waitScreen(AdminPanelScreen.class, "admin player panel opens")) {
					return false;
				}
				test.clickStatsTab();
				next(test);
			}
			case OPEN_ADMIN_STATS -> {
				if (test.stepTicks() < 8) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.admin.stats.remove_button")), "admin removes an ability");
				next(test);
			}
			case WAIT_ADMIN_STATS -> {
				if (test.stepTicks() < 10) {
					return false;
				}
				next(test);
			}
			case REMOVE -> {
				restoreIfOriginal(test);
				next(test);
			}
			case WAIT_REMOVE -> {
				if (!waitOriginalRestore(test, "character restored after admin remove")) {
					return false;
				}
				step = Step.DONE;
				return true;
			}
			case DONE -> {
				return true;
			}
		}
		return step == Step.DONE;
	}

	private static void restoreIfOriginal(UiTest test) {
		if (test.originalHadCharacter()) {
			test.restoreCharacter();
		}
	}

	private static boolean waitOriginalRestore(UiTest test, String message) {
		if (!test.originalHadCharacter()) {
			return true;
		}
		return test.waitFor(test.serverDone() && test.characterRestored(), message);
	}

	private void pickOpenAbility(UiTest test) {
		PlayerCharacterData data = ClientCharacterDataCache.getData();
		UUID playerId = test.mc().player.getUUID();
		for (AbilityTemplate template : AbilityTemplateManager.getInstance().getAllForPlayer(playerId)) {
			if (template.getAccess() != AbilityAccess.OPEN || template.alwaysRequiresApproval()) {
				continue;
			}
			int points = data == null ? 0 : data.getAvailableSkillPoints();
			if (template.effectiveAutoApproveUpTo() < 1 || template.calculateCost(1) > points) {
				continue;
			}
			if (data != null && data.getAbilities().stream().anyMatch(a -> template.getId().equals(a.getTemplateId()))) {
				continue;
			}
			openAbilityId = template.getId();
			openAbilityName = TextSanitizer.stripLegacyFormatting(template.getName());
			return;
		}
	}

	private void next(UiTest test) {
		step = Step.values()[step.ordinal() + 1];
		test.nextStep();
	}
}
