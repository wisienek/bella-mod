package net.wisienek.bellamod.testing.ui;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.screens.AbilitySelectionScreen;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import net.wisienek.bellamod.data.PlayerCharacterData;

public final class ExistingCharacterScenario implements UiScenario {

	private enum Step {
		NEED_CHARACTER,
		OPEN_PANEL,
		OPEN_EDIT,
		SAVE_PROFILE,
		WAIT_PROFILE,
		REOPEN,
		OPEN_STATS,
		OPEN_SELECTION,
		CHECK_SELECTION,
		OPEN_INVENTORY,
		CHECK_INVENTORY,
		OPEN_CURIOS,
		CHECK_CURIOS,
		DONE
	}

	private Step step = Step.NEED_CHARACTER;

	@Override
	public String id() {
		return "existing-character";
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
					test.fail("existing character scenario needs a created character");
					step = Step.DONE;
					return true;
				}
				test.mc().setScreen(new TabbedCharacterScreen(InventoryTopTab.PROFILE));
				next(test);
			}
			case OPEN_PANEL -> {
				if (!test.waitScreen(TabbedCharacterScreen.class, "existing character panel opens")) {
					return false;
				}
				test.check(!(test.mc().screen instanceof CharacterCreatorScreen),
						"existing character does not open creator");
				test.check(test.clickIcon(), "open profile edit");
				next(test);
			}
			case OPEN_EDIT -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.hasEditBox(), "profile edit shows fields");
				test.setFirstEdit(UiTest.PROFILE_NAME);
				test.check(test.clickRightIcon(), "save profile edit");
				next(test);
			}
			case SAVE_PROFILE -> {
				PlayerCharacterData data = ClientCharacterDataCache.getData();
				if (!test.waitFor(data != null && UiTest.PROFILE_NAME.equals(data.getName()), "profile edit syncs")) {
					return false;
				}
				test.mc().setScreen(new TabbedCharacterScreen(InventoryTopTab.PROFILE));
				next(test);
			}
			case WAIT_PROFILE -> {
				if (!test.waitScreen(TabbedCharacterScreen.class, "character panel reopens for stats")) {
					return false;
				}
				test.check(test.clickStatsTab(), "open stats tab");
				next(test);
			}
			case REOPEN -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickRightIcon(), "open player ability selection from stats");
				next(test);
			}
			case OPEN_STATS -> {
				if (!test.waitScreen(AbilitySelectionScreen.class, "player ability selection opens from character panel")) {
					return false;
				}
				test.check(test.hasEditBox(), "player ability selection has a filter");
				next(test);
			}
			case OPEN_SELECTION -> next(test);
			case CHECK_SELECTION -> {
				test.mc().setScreen(new TabbedCharacterScreen(InventoryTopTab.PROFILE));
				next(test);
			}
			case OPEN_INVENTORY -> {
				if (!test.waitScreen(TabbedCharacterScreen.class, "character panel reopens for inventory")) {
					return false;
				}
				test.check(test.clickTopTab(0), "open inventory tab");
				next(test);
			}
			case CHECK_INVENTORY -> {
				if (!test.waitFor(test.mc().screen instanceof InventoryScreen
						|| test.mc().screen instanceof CreativeModeInventoryScreen,
						"inventory tab opens the inventory screen")) {
					return false;
				}
				test.mc().setScreen(new TabbedCharacterScreen(InventoryTopTab.PROFILE));
				next(test);
			}
			case OPEN_CURIOS -> {
				if (!test.waitScreen(TabbedCharacterScreen.class, "character panel reopens for curios")) {
					return false;
				}
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.character.subtab.curios")), "open user curios");
				next(test);
			}
			case CHECK_CURIOS -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.mc().screen instanceof TabbedCharacterScreen, "user curios stays on the character panel");
				test.check(test.hasButton(UiTest.tr("bellamod.character.subtab.curios")), "user curios subtab is open");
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
