package net.wisienek.bellamod.testing.ui;

import net.minecraft.client.gui.components.CycleButton;
import net.wisienek.bellamod.client.gui.screens.AdminAbilityListScreen;
import net.wisienek.bellamod.client.gui.screens.AdminAbilitySelectionScreen;
import net.wisienek.bellamod.client.gui.screens.BaseAdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.CustomAbilityCreationScreen;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.util.TextSanitizer;

import java.nio.file.Files;
import java.util.UUID;

public final class AdminAbilityScenario implements UiScenario {

	private enum Step {
		OPEN_ADMIN,
		CHECK_MENU,
		CREATE_FORM,
		WAIT_CREATED,
		OPEN_LIST_MENU,
		OPEN_LIST,
		CLICK_EDIT,
		EDIT_FORM,
		WAIT_EDITED,
		OPEN_IMPORT,
		WAIT_IMPORTED,
		REOPEN_IMPORT,
		WAIT_DELETED,
		CHECK_LISTS,
		DONE
	}

	private Step step = Step.OPEN_ADMIN;

	@Override
	public String id() {
		return "admin-ability";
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
			case CHECK_MENU -> {
				if (!test.waitScreen(BaseAdminPanelScreen.class, "admin panel opens")) {
					return false;
				}
				test.check(test.hasButton(UiTest.tr("bellamod.admin.base_panel.list_abilities")),
						"admin panel has List Abilities");
				test.check(test.hasButton(UiTest.tr("bellamod.admin.base_panel.create_ability")),
						"admin panel has Create Ability");
				test.check(test.hasButton(UiTest.tr("bellamod.admin.base_panel.show_players")),
						"admin panel has Show Players");
				test.check(test.hasButton(UiTest.tr("bellamod.admin.base_panel.pending_abilities")),
						"admin panel has Pending Abilities");
				test.click(UiTest.tr("bellamod.admin.base_panel.create_ability"));
				next(test);
			}
			case CREATE_FORM -> {
				if (!test.waitScreen(CustomAbilityCreationScreen.class, "create ability form opens")) {
					return false;
				}
				test.check(test.hasEditValue("5"), "create form default max level is 5");
				test.check(test.hasEditValue("3"), "create form default creation and auto values are 3");
				String open = UiTest.tr("bellamod.ability.access.open");
				test.check(test.hasCycle(open), "create form access starts Open");
				CycleButton<?> access = test.findCycle(open);
				if (access != null) {
					access.onPress();
					test.check(test.hasCycle(UiTest.tr("bellamod.ability.access.mode.request")),
							"access cycles to On request");
					access.onPress();
					test.check(test.hasCycle(UiTest.tr("bellamod.ability.access.whitelist")),
							"access cycles to Whitelist");
					access.onPress();
					access.onPress();
					access.onPress();
				}
				test.setEdit(UiTest.tr("bellamod.admin.ability.create_custom.name"), UiTest.ABILITY_NAME);
				test.check(test.clickRightIcon(), "create ability save click");
				next(test);
			}
			case WAIT_CREATED -> {
				if (!test.waitFor(AbilityTemplateManager.getInstance().get(UiTest.ABILITY_ID) != null,
						"created ability appears")) {
					return false;
				}
				AbilityTemplate created = AbilityTemplateManager.getInstance().get(UiTest.ABILITY_ID);
				test.check(created != null
						&& UiTest.ABILITY_NAME.equals(TextSanitizer.stripLegacyFormatting(created.getName())),
						"created ability keeps its name");
				test.command("adminpanel");
				next(test);
			}
			case OPEN_LIST_MENU -> {
				if (!test.waitScreen(BaseAdminPanelScreen.class, "admin panel reopens for ability list")) {
					return false;
				}
				test.click(UiTest.tr("bellamod.admin.base_panel.list_abilities"));
				next(test);
			}
			case OPEN_LIST -> {
				if (!test.waitScreen(AdminAbilityListScreen.class, "admin ability list opens")) {
					return false;
				}
				test.check(test.hasEditBox(), "admin ability list has a filter");
				test.check(!test.hasButton(UiTest.tr("bellamod.gui.delete")),
						"ability template list has no delete button");
				test.setFilter(UiTest.ABILITY_NAME);
				next(test);
			}
			case CLICK_EDIT -> {
				if (!test.waitScreen(AdminAbilityListScreen.class, "admin ability list stays open for edit")) {
					return false;
				}
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.gui.edit")), "edit created ability");
				next(test);
			}
			case EDIT_FORM -> {
				if (!test.waitScreen(CustomAbilityCreationScreen.class, "edit ability form opens")) {
					return false;
				}
				test.setEdit(UiTest.tr("bellamod.admin.ability.create_custom.name"), UiTest.ABILITY_EDITED);
				test.check(test.clickRightIcon(), "save edited ability");
				next(test);
			}
			case WAIT_EDITED -> {
				AbilityTemplate edited = AbilityTemplateManager.getInstance().get(UiTest.ABILITY_ID);
				if (!test.waitFor(edited != null
						&& UiTest.ABILITY_EDITED.equals(TextSanitizer.stripLegacyFormatting(edited.getName())),
						"edited ability name syncs")) {
					return false;
				}
				test.writeImportFile();
				test.mc().setScreen(new AdminAbilitySelectionScreen(null, test.mc().player.getUUID()));
				next(test);
			}
			case OPEN_IMPORT -> {
				if (!test.waitScreen(AdminAbilitySelectionScreen.class, "admin ability assign screen opens")) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.admin.ability.import")), "import abilities click");
				next(test);
			}
			case WAIT_IMPORTED -> {
				if (!test.waitFor(AbilityTemplateManager.getInstance().get(UiTest.IMPORT_ID) != null,
						"imported ability appears")) {
					return false;
				}
				try {
					Files.deleteIfExists(test.importPath());
				} catch (Exception e) {
					test.fail("could not delete import file: " + e.getMessage());
				}
				test.mc().setScreen(new AdminAbilitySelectionScreen(null, test.mc().player.getUUID()));
				next(test);
			}
			case REOPEN_IMPORT -> {
				if (!test.waitScreen(AdminAbilitySelectionScreen.class, "import screen reopens for delete")) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.admin.ability.import")), "import after file delete");
				next(test);
			}
			case WAIT_DELETED -> {
				if (!test.waitFor(AbilityTemplateManager.getInstance().get(UiTest.IMPORT_ID) == null,
						"deleted import file removes the ability")) {
					return false;
				}
				next(test);
			}
			case CHECK_LISTS -> {
				UUID playerId = test.mc().player.getUUID();
				AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
				boolean playerSeesHidden = manager.getAllForPlayer(playerId).stream()
						.anyMatch(t -> !t.isVisibleToPlayers());
				test.check(!playerSeesHidden, "player ability list hides hidden abilities");
				AbilityTemplate hidden = manager.get("test-hidden");
				test.check(hidden != null && !hidden.isVisibleToPlayers(), "hidden test ability survived restart");
				test.check(manager.getAllForPlayer(playerId).stream().noneMatch(t -> "test-hidden".equals(t.getId())),
						"player list excludes hidden test ability");
				AbilityTemplate creationOff = manager.get("test-creation");
				test.check(creationOff != null && !creationOff.isAvailableAtCreation(),
						"creation max 0 stays off the creation list");
				AbilityTemplate whitelist = manager.get("test-whitelist");
				test.check(whitelist != null && whitelist.isWhitelisted(playerId),
						"listed player can see whitelist test ability");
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
