package net.wisienek.bellamod.testing.ui;

import net.wisienek.bellamod.client.gui.screens.AdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.AdminPlayerListScreen;
import net.wisienek.bellamod.client.gui.screens.BaseAdminPanelScreen;

public final class AdminPlayersScenario implements UiScenario {

	private enum Step {
		OPEN_ADMIN,
		OPEN_LIST,
		WAIT_PLAYERS,
		CLICK_PLAYER,
		WAIT_PANEL,
		DONE
	}

	private Step step = Step.OPEN_ADMIN;

	@Override
	public String id() {
		return "admin-players";
	}

	@Override
	public String stepName() {
		return step.name();
	}

	@Override
	public boolean tick(UiTest test) {
		switch (step) {
			case OPEN_ADMIN -> {
				test.command("adminpanel");
				next(test);
			}
			case OPEN_LIST -> {
				if (!test.waitScreen(BaseAdminPanelScreen.class, "admin panel opens for player list")) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.admin.base_panel.show_players")), "open show players");
				next(test);
			}
			case WAIT_PLAYERS -> {
				if (!test.waitScreen(AdminPlayerListScreen.class, "admin player list opens")) {
					return false;
				}
				if (!test.waitFor(test.knownPlayersReady(), "known players load for the player list")) {
					return false;
				}
				test.check(test.hasEditBox(), "admin player list has a filter");
				String name = test.mc().player.getName().getString();
				test.setFilter(name);
				next(test);
			}
			case CLICK_PLAYER -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.clickFirstRow(360, 260, 56);
				next(test);
			}
			case WAIT_PANEL -> {
				if (!test.waitScreen(AdminPanelScreen.class, "player row opens the admin player panel")) {
					return false;
				}
				test.check(test.hasButton(UiTest.tr("bellamod.admin.stats.add_pu_button")),
						"admin player panel shows stats actions");
				next(test);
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
