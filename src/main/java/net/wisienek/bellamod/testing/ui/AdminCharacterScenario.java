package net.wisienek.bellamod.testing.ui;

import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.screens.AdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.data.PlayerCharacterData;

public final class AdminCharacterScenario implements UiScenario {

	private enum Step {
		NEED_CHARACTER,
		OPEN_PANEL,
		OPEN_PROFILE,
		OPEN_EDIT,
		SAVE_PROFILE,
		WAIT_PROFILE,
		OPEN_STATS,
		ADD_PU,
		WAIT_PU_ADDED,
		REMOVE_PU,
		WAIT_PU_REMOVED,
		PREPARE_ABILITY,
		WAIT_ABILITY,
		REOPEN_STATS,
		LEVEL_UP,
		WAIT_LEVEL_UP,
		LEVEL_DOWN,
		WAIT_LEVEL_DOWN,
		OPEN_CURIOS,
		CHECK_CURIOS,
		RESTORE,
		WAIT_RESTORED,
		DONE
	}

	private Step step = Step.NEED_CHARACTER;
	private int pointsBefore = -1;
	private int levelBefore;

	@Override
	public String id() {
		return "admin-character";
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
					test.fail("admin character scenario needs a created character");
					step = Step.DONE;
					return true;
				}
				test.mc().setScreen(new AdminPanelScreen(test.mc().player.getUUID(),
						test.mc().player.getName().getString()));
				next(test);
			}
			case OPEN_PANEL -> {
				if (!test.waitScreen(AdminPanelScreen.class, "admin player panel opens for character edits")) {
					return false;
				}
				if (test.stepTicks() < 8) {
					return false;
				}
				test.check(test.clickTopTab(1), "open admin profile tab");
				next(test);
			}
			case OPEN_PROFILE -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickIcon(), "open admin profile edit");
				next(test);
			}
			case OPEN_EDIT -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.hasEditBox(), "admin profile edit shows fields");
				test.setEdit(UiTest.tr("bellamod.character.profile.label.name"), UiTest.ADMIN_PROFILE_NAME);
				test.check(test.clickRightIcon(), "save admin profile edit");
				next(test);
			}
			case SAVE_PROFILE -> {
				PlayerCharacterData data = ClientCharacterDataCache.getData();
				if (!test.waitFor(data != null && UiTest.ADMIN_PROFILE_NAME.equals(data.getName()),
						"admin profile edit syncs")) {
					return false;
				}
				test.mc().setScreen(new AdminPanelScreen(test.mc().player.getUUID(),
						test.mc().player.getName().getString()));
				next(test);
			}
			case WAIT_PROFILE -> {
				if (!test.waitScreen(AdminPanelScreen.class, "admin player panel reopens for stats")) {
					return false;
				}
				if (test.stepTicks() < 8) {
					return false;
				}
				next(test);
			}
			case OPEN_STATS -> {
				pointsBefore = test.skillPoints();
				test.check(pointsBefore >= 0, "admin stats show skill points");
				test.check(test.clickTopButton(UiTest.tr("bellamod.admin.stats.add_pu_button")), "admin adds PU");
				next(test);
			}
			case ADD_PU -> {
				if (!test.waitFor(test.skillPoints() == pointsBefore + 1, "admin PU add syncs")) {
					return false;
				}
				next(test);
			}
			case WAIT_PU_ADDED -> {
				test.check(test.clickTopButton(UiTest.tr("bellamod.admin.stats.remove_pu_button")), "admin removes PU");
				next(test);
			}
			case REMOVE_PU -> {
				if (!test.waitFor(test.skillPoints() == pointsBefore, "admin PU remove syncs")) {
					return false;
				}
				next(test);
			}
			case WAIT_PU_REMOVED -> {
				test.keepOnlyAbility(UiTest.LEVEL_ABILITY);
				next(test);
			}
			case PREPARE_ABILITY -> {
				if (!test.waitFor(test.abilityLevel(UiTest.LEVEL_ABILITY) == 1,
						"level test ability is on the character")) {
					return false;
				}
				test.mc().setScreen(new AdminPanelScreen(test.mc().player.getUUID(),
						test.mc().player.getName().getString()));
				next(test);
			}
			case WAIT_ABILITY -> {
				if (!test.waitScreen(AdminPanelScreen.class, "admin stats reopen for ability levels")) {
					return false;
				}
				if (test.stepTicks() < 10) {
					return false;
				}
				levelBefore = test.abilityLevel(UiTest.LEVEL_ABILITY);
				test.check(test.clickBottomButton(UiTest.tr("bellamod.admin.stats.level_up_button")),
						"admin levels ability up");
				next(test);
			}
			case REOPEN_STATS -> next(test);
			case LEVEL_UP -> {
				if (!test.waitFor(test.abilityLevel(UiTest.LEVEL_ABILITY) == levelBefore + 1,
						"ability level up syncs")) {
					return false;
				}
				next(test);
			}
			case WAIT_LEVEL_UP -> {
				if (test.stepTicks() < 10) {
					return false;
				}
				test.check(test.clickBottomButton(UiTest.tr("bellamod.admin.stats.level_down_button")),
						"admin levels ability down");
				next(test);
			}
			case LEVEL_DOWN -> {
				if (!test.waitFor(test.abilityLevel(UiTest.LEVEL_ABILITY) == levelBefore,
						"ability level down syncs")) {
					return false;
				}
				next(test);
			}
			case WAIT_LEVEL_DOWN -> {
				test.mc().setScreen(new AdminPanelScreen(test.mc().player.getUUID(),
						test.mc().player.getName().getString()));
				next(test);
			}
			case OPEN_CURIOS -> {
				if (!test.waitScreen(AdminPanelScreen.class, "admin player panel reopens for curios")) {
					return false;
				}
				if (test.stepTicks() < 4) {
					return false;
				}
				test.check(test.clickTopTab(1), "open admin profile tab for curios");
				next(test);
			}
			case CHECK_CURIOS -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.character.subtab.curios")), "open admin curios");
				next(test);
			}
			case RESTORE -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.mc().screen instanceof AdminPanelScreen, "admin curios stays on the player panel");
				test.check(test.hasButton(UiTest.tr("bellamod.character.subtab.curios")),
						"admin curios subtab is open");
				if (test.originalHadCharacter()) {
					test.restoreCharacter();
				}
				next(test);
			}
			case WAIT_RESTORED -> {
				if (test.originalHadCharacter()
						&& !test.waitFor(test.serverDone() && test.characterRestored(),
								"character restored after admin character edits")) {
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
