package net.wisienek.bellamod.testing.ui;

import net.wisienek.bellamod.client.gui.screens.AdminRaceListScreen;
import net.wisienek.bellamod.client.gui.screens.AttributeEditScreen;
import net.wisienek.bellamod.client.gui.screens.BaseAdminPanelScreen;
import net.wisienek.bellamod.client.gui.screens.RaceCreationScreen;
import net.wisienek.bellamod.client.gui.screens.SpecializationEditScreen;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.util.TextSanitizer;

public final class RaceScenario implements UiScenario {

	private enum Step {
		OPEN_ADMIN,
		CHECK_MENU,
		CREATE_FORM,
		NEXT_PAGE,
		ADD_SPEC,
		OPEN_SPEC,
		EDIT_SPEC,
		SAVE_RACE,
		WAIT_CREATED,
		OPEN_LIST_MENU,
		CLICK_EDIT,
		OPEN_LIST,
		EDIT_FORM,
		WAIT_EDITED,
		REOPEN_EDIT,
		NEXT_FOR_DELETE,
		DELETE_SPEC,
		WAIT_SPEC_GONE,
		REOPEN_FOR_ATTR,
		NEXT_ATTR_SPEC,
		NEXT_ATTR_PAGE,
		ADD_ATTR,
		OPEN_ATTR,
		SAVE_ATTR,
		OPEN_ATTR_EDIT,
		EDIT_ATTR,
		SAVE_ATTR_EDIT,
		SAVE_RACE_ATTR,
		WAIT_ATTR_SAVED,
		REOPEN_ATTR_DELETE,
		NEXT_DELETE_SPEC,
		NEXT_DELETE_ATTR,
		DELETE_ATTR,
		SAVE_RACE_NO_ATTR,
		WAIT_ATTR_GONE,
		DONE
	}

	private Step step = Step.OPEN_ADMIN;
	private String createdRaceId = UiTest.RACE_ID;

	@Override
	public String id() {
		return "race";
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
				if (!test.waitScreen(BaseAdminPanelScreen.class, "admin panel reopens for races")) {
					return false;
				}
				test.check(test.hasButton(UiTest.tr("bellamod.admin.base_panel.list_races")),
						"admin panel has List Races");
				test.check(test.hasButton(UiTest.tr("bellamod.admin.base_panel.create_race")),
						"admin panel has Create Race");
				test.check(test.hasButton(UiTest.tr("bellamod.admin.base_panel.server_config")),
						"admin panel has Server Config");
				test.click(UiTest.tr("bellamod.admin.base_panel.create_race"));
				next(test);
			}
			case CREATE_FORM -> {
				if (!test.waitScreen(RaceCreationScreen.class, "create race form opens")) {
					return false;
				}
				test.setEdit(UiTest.tr("bellamod.admin.race.create.name"), UiTest.RACE_NAME);
				test.check(test.click("->"), "race form next page");
				next(test);
			}
			case NEXT_PAGE -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickWideIcon(), "add race specialization");
				next(test);
			}
			case ADD_SPEC -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickIconWidth(25, false), "open specialization editor");
				next(test);
			}
			case OPEN_SPEC -> {
				if (!test.waitScreen(SpecializationEditScreen.class, "specialization editor opens")) {
					return false;
				}
				test.setEdit(UiTest.tr("bellamod.admin.race.create.specialization.id"), UiTest.SPEC_ID);
				test.setEdit(UiTest.tr("bellamod.admin.race.create.specialization.name"), "Probe Spec");
				test.check(test.clickRightIcon(), "save specialization");
				next(test);
			}
			case EDIT_SPEC -> {
				if (!test.waitScreen(RaceCreationScreen.class, "race form returns after specialization")) {
					return false;
				}
				test.check(test.clickRightIcon(), "create race save click");
				next(test);
			}
			case SAVE_RACE -> {
				RaceTemplate race = findRaceByName(UiTest.RACE_NAME);
				if (!test.waitFor(race != null, "created race appears")) {
					return false;
				}
				createdRaceId = race.getId();
				test.check(race.getSpecializations().stream().anyMatch(s -> UiTest.SPEC_ID.equals(s.getId())),
						"created race keeps the specialization");
				test.command("adminpanel");
				next(test);
			}
			case WAIT_CREATED -> {
				if (!test.waitScreen(BaseAdminPanelScreen.class, "admin panel reopens for race edit")) {
					return false;
				}
				test.click(UiTest.tr("bellamod.admin.base_panel.list_races"));
				next(test);
			}
			case OPEN_LIST_MENU -> {
				if (!test.waitScreen(AdminRaceListScreen.class, "admin race list opens")) {
					return false;
				}
				test.check(!test.hasButton(UiTest.tr("bellamod.gui.delete")), "race list has no delete button");
				test.setFilter(UiTest.RACE_NAME);
				next(test);
			}
			case CLICK_EDIT -> {
				if (!test.waitScreen(AdminRaceListScreen.class, "admin race list stays open for edit")) {
					return false;
				}
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.gui.edit")), "edit created race");
				next(test);
			}
			case OPEN_LIST -> {
				if (!test.waitScreen(RaceCreationScreen.class, "edit race form opens")) {
					return false;
				}
				test.setEdit(UiTest.tr("bellamod.admin.race.create.name"), UiTest.RACE_EDITED);
				test.check(test.clickRightIcon(), "save edited race");
				next(test);
			}
			case EDIT_FORM -> {
				RaceTemplate race = RaceTemplateManager.getInstance().get(createdRaceId);
				if (!test.waitFor(race != null
						&& UiTest.RACE_EDITED.equals(TextSanitizer.stripLegacyFormatting(race.getName())),
						"edited race name syncs")) {
					return false;
				}
				test.mc().setScreen(new RaceCreationScreen(null, race));
				next(test);
			}
			case WAIT_EDITED -> {
				if (!test.waitScreen(RaceCreationScreen.class, "race edit reopens for specialization delete")) {
					return false;
				}
				test.check(test.click("->"), "race edit next page");
				next(test);
			}
			case REOPEN_EDIT -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickIconWidth(25, true), "delete race specialization");
				test.check(test.clickRightIcon(), "save race after specialization delete");
				next(test);
			}
			case NEXT_FOR_DELETE -> {
				RaceTemplate race = RaceTemplateManager.getInstance().get(createdRaceId);
				if (!test.waitFor(race != null && race.getSpecializations().isEmpty(),
						"deleted specialization stays gone")) {
					return false;
				}
				next(test);
			}
			case DELETE_SPEC -> next(test);
			case WAIT_SPEC_GONE -> {
				RaceTemplate race = RaceTemplateManager.getInstance().get(createdRaceId);
				if (race == null) {
					test.fail("edited race missing before attribute edit");
					step = Step.DONE;
					return true;
				}
				test.mc().setScreen(new RaceCreationScreen(null, race));
				next(test);
			}
			case REOPEN_FOR_ATTR -> {
				if (!test.waitScreen(RaceCreationScreen.class, "race form reopens for attributes")) {
					return false;
				}
				test.check(test.click("->"), "race form next to specializations for attributes");
				next(test);
			}
			case NEXT_ATTR_SPEC -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click("->"), "race form next to attributes");
				next(test);
			}
			case NEXT_ATTR_PAGE -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickWideIcon(), "add race attribute");
				next(test);
			}
			case ADD_ATTR -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickIconWidth(25, false), "open attribute editor");
				next(test);
			}
			case OPEN_ATTR -> {
				if (!test.waitScreen(AttributeEditScreen.class, "attribute editor opens")) {
					return false;
				}
				test.setEdit(UiTest.tr("bellamod.admin.race.create.attribute.id"), UiTest.ATTR_ID);
				test.setEdit(UiTest.tr("bellamod.admin.race.create.attribute.name"), UiTest.ATTR_NAME);
				test.check(test.clickRightIcon(), "save race attribute");
				next(test);
			}
			case SAVE_ATTR -> {
				if (!test.waitScreen(RaceCreationScreen.class, "race form returns after attribute")) {
					return false;
				}
				test.check(test.clickIconWidth(25, false), "reopen attribute editor");
				next(test);
			}
			case OPEN_ATTR_EDIT -> {
				if (!test.waitScreen(AttributeEditScreen.class, "attribute editor reopens")) {
					return false;
				}
				test.setEdit(UiTest.tr("bellamod.admin.race.create.attribute.name"), UiTest.ATTR_EDITED);
				test.check(test.clickRightIcon(), "save edited race attribute");
				next(test);
			}
			case EDIT_ATTR -> {
				if (!test.waitScreen(RaceCreationScreen.class, "race form returns after attribute edit")) {
					return false;
				}
				test.check(test.clickRightIcon(), "save race with attribute");
				next(test);
			}
			case SAVE_ATTR_EDIT -> {
				RaceTemplate race = RaceTemplateManager.getInstance().get(createdRaceId);
				if (!test.waitFor(hasAttribute(race, UiTest.ATTR_ID, UiTest.ATTR_EDITED),
						"edited race attribute syncs")) {
					return false;
				}
				race = RaceTemplateManager.getInstance().get(createdRaceId);
				test.mc().setScreen(new RaceCreationScreen(null, race));
				next(test);
			}
			case SAVE_RACE_ATTR -> {
				if (!test.waitScreen(RaceCreationScreen.class, "race form reopens for attribute delete")) {
					return false;
				}
				test.check(test.click("->"), "race delete next to specializations");
				next(test);
			}
			case WAIT_ATTR_SAVED -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click("->"), "race delete next to attributes");
				next(test);
			}
			case REOPEN_ATTR_DELETE -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickIconWidth(25, true), "delete race attribute");
				next(test);
			}
			case NEXT_DELETE_SPEC -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.clickRightIcon(), "save race after attribute delete");
				next(test);
			}
			case NEXT_DELETE_ATTR -> {
				RaceTemplate race = RaceTemplateManager.getInstance().get(createdRaceId);
				if (!test.waitFor(race != null && !hasAttribute(race, UiTest.ATTR_ID, null),
						"deleted race attribute stays gone")) {
					return false;
				}
				next(test);
			}
			case DELETE_ATTR -> next(test);
			case SAVE_RACE_NO_ATTR -> next(test);
			case WAIT_ATTR_GONE -> next(test);
			case DONE -> {
				return true;
			}
		}
		return step == Step.DONE;
	}

	private static boolean hasAttribute(RaceTemplate race, String id, String name) {
		if (race == null) {
			return false;
		}
		for (RaceAttribute attr : race.getPositiveAttributes()) {
			if (!id.equals(attr.getId())) {
				continue;
			}
			return name == null || name.equals(TextSanitizer.stripLegacyFormatting(attr.getName()));
		}
		return false;
	}

	private static RaceTemplate findRaceByName(String name) {
		for (RaceTemplate race : RaceTemplateManager.getInstance().getAll()) {
			if (name.equals(TextSanitizer.stripLegacyFormatting(race.getName()))) {
				return race;
			}
		}
		return null;
	}

	private void next(UiTest test) {
		step = Step.values()[step.ordinal() + 1];
		test.nextStep();
	}
}
