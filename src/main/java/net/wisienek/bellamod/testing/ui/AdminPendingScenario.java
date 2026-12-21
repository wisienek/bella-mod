package net.wisienek.bellamod.testing.ui;

import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.screens.AbilitySelectionScreen;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.client.gui.screens.PendingAbilitiesScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.util.TextSanitizer;

public final class AdminPendingScenario implements UiScenario {

	private enum Step {
		NEED_CHARACTER,
		CLEAR_REQUEST,
		WAIT_CLEARED,
		OPEN_STATS,
		OPEN_SELECTION,
		CLICK_REQUEST,
		WAIT_PENDING,
		OPEN_PENDING,
		REJECT,
		WAIT_REJECTED,
		RESTORE,
		WAIT_RESTORED,
		DONE
	}

	private Step step = Step.NEED_CHARACTER;

	@Override
	public String id() {
		return "admin-pending";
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
					test.fail("pending reject scenario needs a created character");
					step = Step.DONE;
					return true;
				}
				next(test);
			}
			case CLEAR_REQUEST -> {
				test.clearTemplateAbility("test-request");
				next(test);
			}
			case WAIT_CLEARED -> {
				if (!test.waitFor(!test.hasAbility("test-request", AbilityStatus.PENDING)
						&& !test.hasAbility("test-request", AbilityStatus.APPROVED)
						&& !test.hasAbility("test-request", AbilityStatus.REJECTED),
						"request test ability is clear before reject")) {
					return false;
				}
				test.mc().setScreen(new TabbedCharacterScreen(InventoryTopTab.STATS));
				next(test);
			}
			case OPEN_STATS -> {
				if (!test.waitScreen(TabbedCharacterScreen.class, "character panel opens for reject request")) {
					return false;
				}
				test.clickRightIcon();
				next(test);
			}
			case OPEN_SELECTION -> {
				if (!test.waitScreen(AbilitySelectionScreen.class, "ability selection opens for reject request")) {
					return false;
				}
				AbilityTemplate request = AbilityTemplateManager.getInstance().get("test-request");
				if (request == null) {
					test.fail("request test ability missing");
					step = Step.RESTORE;
					test.nextStep();
					return false;
				}
				test.setFilter(TextSanitizer.stripLegacyFormatting(request.getName()));
				next(test);
			}
			case CLICK_REQUEST -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.clickFirstRow(400, 280, 50);
				next(test);
			}
			case WAIT_PENDING -> {
				if (!test.waitFor(test.hasAbility("test-request", AbilityStatus.PENDING),
						"request ability becomes pending for reject")) {
					return false;
				}
				test.mc().setScreen(new PendingAbilitiesScreen(null));
				next(test);
			}
			case OPEN_PENDING -> {
				if (!test.waitScreen(PendingAbilitiesScreen.class, "pending abilities opens for reject")) {
					return false;
				}
				if (test.stepTicks() < 15) {
					return false;
				}
				next(test);
			}
			case REJECT -> {
				if (!test.waitFor(test.hasButton(UiTest.tr("bellamod.admin.stats.reject_button")),
						"pending list shows a reject button")) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.admin.stats.reject_button")), "reject pending ability");
				next(test);
			}
			case WAIT_REJECTED -> {
				if (!test.waitFor(test.hasAbility("test-request", AbilityStatus.REJECTED),
						"rejected request stays off the approved list")) {
					return false;
				}
				test.check(!test.hasAbility("test-request", AbilityStatus.PENDING),
						"rejected request is no longer pending");
				next(test);
			}
			case RESTORE -> {
				if (test.originalHadCharacter()) {
					test.restoreCharacter();
				}
				next(test);
			}
			case WAIT_RESTORED -> {
				if (test.originalHadCharacter()
						&& !test.waitFor(test.serverDone() && test.characterRestored(),
								"character restored after pending reject")) {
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

	private void next(UiTest test) {
		step = Step.values()[step.ordinal() + 1];
		test.nextStep();
	}
}
