package net.wisienek.bellamod.testing.ui;

import net.minecraft.client.gui.components.CycleButton;
import net.wisienek.bellamod.client.gui.screens.AdminAbilityListScreen;
import net.wisienek.bellamod.client.gui.screens.BaseAdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.CustomAbilityCreationScreen;
import net.wisienek.bellamod.client.gui.screens.WhitelistSelectionScreen;
import net.wisienek.bellamod.data.AbilityAccess;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;

import java.util.List;
import java.util.UUID;

public final class AbilityWhitelistScenario implements UiScenario {

	private enum Step {
		OPEN_ADMIN,
		OPEN_LIST,
		FILTER,
		CLICK_EDIT,
		SET_WHITELIST,
		OPEN_PICKER,
		WAIT_PLAYERS,
		SELECT_PLAYER,
		SAVE_PICKER,
		SAVE_ABILITY,
		WAIT_SAVED,
		DONE
	}

	private Step step = Step.OPEN_ADMIN;

	@Override
	public String id() {
		return "ability-whitelist";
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
			case OPEN_ADMIN -> {
				test.command("adminpanel");
				next(test);
			}
			case OPEN_LIST -> {
				if (!test.waitScreen(BaseAdminPanelScreen.class, "admin panel opens for whitelist edit")) {
					return false;
				}
				test.click(UiTest.tr("bellamod.admin.base_panel.list_abilities"));
				next(test);
			}
			case FILTER -> {
				if (!test.waitScreen(AdminAbilityListScreen.class, "ability list opens for whitelist edit")) {
					return false;
				}
				test.setFilter(UiTest.ABILITY_EDITED);
				next(test);
			}
			case CLICK_EDIT -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.gui.edit")), "edit ability for whitelist");
				next(test);
			}
			case SET_WHITELIST -> {
				if (!test.waitScreen(CustomAbilityCreationScreen.class, "ability edit opens for whitelist")) {
					return false;
				}
				if (!cycleAccessToWhitelist(test)) {
					test.fail("could not set ability access to whitelist");
				}
				next(test);
			}
			case OPEN_PICKER -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.hasCycle(UiTest.tr("bellamod.ability.access.whitelist")),
						"ability access is whitelist before picker");
				test.check(test.clickTopIcon(), "open whitelist picker");
				next(test);
			}
			case WAIT_PLAYERS -> {
				if (!test.waitScreen(WhitelistSelectionScreen.class, "whitelist picker opens")) {
					return false;
				}
				if (!test.waitFor(test.knownPlayersReady(), "known players load for whitelist")) {
					return false;
				}
				test.setFilter(test.mc().player.getName().getString());
				next(test);
			}
			case SELECT_PLAYER -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.clickWhitelistAvailable();
				next(test);
			}
			case SAVE_PICKER -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickRightIcon(), "save whitelist picker");
				next(test);
			}
			case SAVE_ABILITY -> {
				if (!test.waitScreen(CustomAbilityCreationScreen.class, "ability form returns after whitelist")) {
					return false;
				}
				test.check(test.clickRightIcon(), "save ability with whitelist");
				next(test);
			}
			case WAIT_SAVED -> {
				AbilityTemplate template = AbilityTemplateManager.getInstance().get(UiTest.ABILITY_ID);
				UUID playerId = test.mc().player.getUUID();
				if (!test.waitFor(template != null && template.getAccess() == AbilityAccess.WHITELIST
						&& template.getWhitelist().contains(playerId),
						"whitelist ability saves the selected player")) {
					return false;
				}
				next(test);
			}
			case DONE -> {
				return true;
			}
		}
		return step == Step.DONE;
	}

	private static boolean cycleAccessToWhitelist(UiTest test) {
		String whitelist = UiTest.tr("bellamod.ability.access.whitelist");
		for (int i = 0; i < AbilityAccess.values().length; i++) {
			if (test.hasCycle(whitelist)) {
				return true;
			}
			CycleButton<?> access = currentAccess(test);
			if (access == null) {
				return false;
			}
			access.onPress();
		}
		return test.hasCycle(whitelist);
	}

	private static CycleButton<?> currentAccess(UiTest test) {
		for (AbilityAccess access : AbilityAccess.values()) {
			String label = access == AbilityAccess.REQUEST
					? UiTest.tr("bellamod.ability.access.mode.request")
					: UiTest.tr("bellamod.ability.access." + access.toJson());
			CycleButton<?> cycle = test.findCycle(label);
			if (cycle != null) {
				return cycle;
			}
		}
		return null;
	}

	private void next(UiTest test) {
		step = Step.values()[step.ordinal() + 1];
		test.nextStep();
	}
}
