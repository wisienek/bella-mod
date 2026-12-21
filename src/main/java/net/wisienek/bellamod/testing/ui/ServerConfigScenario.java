package net.wisienek.bellamod.testing.ui;

import net.minecraft.client.gui.components.EditBox;
import net.wisienek.bellamod.client.ClientServerConfigCache;
import net.wisienek.bellamod.client.gui.screens.BaseAdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.ServerConfigScreen;

public final class ServerConfigScenario implements UiScenario {

	private enum Step {
		OPEN_ADMIN,
		OPEN_CONFIG,
		SAVE_CHANGE,
		WAIT_CHANGE,
		REOPEN,
		RESTORE,
		WAIT_RESTORED,
		DONE
	}

	private Step step = Step.OPEN_ADMIN;
	private int configPoints = -1;

	@Override
	public String id() {
		return "server-config";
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
			case OPEN_CONFIG -> {
				if (!test.waitScreen(BaseAdminPanelScreen.class, "admin panel reopens for config")) {
					return false;
				}
				test.click(UiTest.tr("bellamod.admin.base_panel.server_config"));
				next(test);
			}
			case SAVE_CHANGE -> {
				if (!test.waitScreen(ServerConfigScreen.class, "server config opens")) {
					return false;
				}
				if (test.stepTicks() < 10) {
					return false;
				}
				EditBox points = test.firstEdit();
				if (points == null) {
					test.fail("server config points field missing");
					next(test);
					return false;
				}
				configPoints = UiTest.parseInt(points.getValue(), ClientServerConfigCache.getInitialSkillPoints());
				points.setValue(String.valueOf(configPoints + 1));
				test.check(test.click(UiTest.tr("bellamod.gui.save")), "save server config");
				next(test);
			}
			case WAIT_CHANGE -> {
				if (!test.waitFor(ClientServerConfigCache.getInitialSkillPoints() == configPoints + 1,
						"server config change syncs")) {
					return false;
				}
				test.mc().setScreen(new ServerConfigScreen(null));
				next(test);
			}
			case REOPEN -> {
				if (!test.waitScreen(ServerConfigScreen.class, "server config reopens to restore")) {
					return false;
				}
				if (test.stepTicks() < 8) {
					return false;
				}
				EditBox points = test.firstEdit();
				if (points != null) {
					points.setValue(String.valueOf(configPoints));
				}
				test.click(UiTest.tr("bellamod.gui.save"));
				next(test);
			}
			case RESTORE -> {
				if (!test.waitFor(ClientServerConfigCache.getInitialSkillPoints() == configPoints,
						"server config restored")) {
					return false;
				}
				next(test);
			}
			case WAIT_RESTORED -> next(test);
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
