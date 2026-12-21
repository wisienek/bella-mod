package net.wisienek.bellamod.testing.ui;

import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.data.AbilityAccess;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.util.TextSanitizer;

public final class CreateCharacterScenario implements UiScenario {

	private enum Step {
		RESET,
		WAIT_RESET,
		OPEN_CREATOR,
		FILL_INFO,
		PICK_RACE,
		ABILITIES,
		CONFIRM,
		WAIT_SAVED,
		DONE
	}

	private Step step = Step.RESET;
	private final ExistingCharacterScenario existingChecks = new ExistingCharacterScenario();

	@Override
	public String id() {
		return "create-character";
	}

	@Override
	public String stepName() {
		return step.name();
	}

	@Override
	public boolean tick(UiTest test) {
		switch (step) {
			case RESET -> {
				test.command("resetcharacter");
				next(test);
			}
			case WAIT_RESET -> {
				if (!test.waitFor(CharacterCreatorScreen.shouldShowCreator(), "reset opens character creation")) {
					return false;
				}
				test.mc().setScreen(new CharacterCreatorScreen());
				next(test);
			}
			case OPEN_CREATOR -> {
				if (!test.waitScreen(CharacterCreatorScreen.class, "character creator opens from scratch")) {
					return false;
				}
				test.setEdit(UiTest.tr("bellamod.character.creation.name"), "Probe");
				test.setEdit(UiTest.tr("bellamod.character.creation.age"), "20");
				test.check(test.click(UiTest.tr("bellamod.character.creation.next")), "creator next from info");
				next(test);
			}
			case FILL_INFO -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				CycleButton<?> race = test.firstCycle();
				test.check(race != null, "creator race picker is present");
				if (race != null) {
					race.onPress();
				}
				test.check(test.click(UiTest.tr("bellamod.character.creation.next")), "creator next from race");
				next(test);
			}
			case PICK_RACE -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.hasEditBox(), "creator ability step has a filter");
				AbilityTemplate blocked = AbilityTemplateManager.getInstance().get("test-creation");
				if (blocked != null) {
					test.setFilter(TextSanitizer.stripLegacyFormatting(blocked.getName()));
					clickCreatorAbility(test);
				}
				AbilityTemplate open = firstCreationAbility(test);
				if (open != null) {
					test.setFilter(TextSanitizer.stripLegacyFormatting(open.getName()));
					clickCreatorAbility(test);
				}
				test.check(test.click(UiTest.tr("bellamod.character.creation.next")), "creator next from abilities");
				next(test);
			}
			case ABILITIES -> {
				if (test.stepTicks() < 2) {
					return false;
				}
				test.check(test.click(UiTest.tr("bellamod.character.creation.confirm")), "confirm new character");
				next(test);
			}
			case CONFIRM -> {
				if (!test.waitFor(!CharacterCreatorScreen.shouldShowCreator(), "new character is saved")) {
					return false;
				}
				PlayerCharacterData data = ClientCharacterDataCache.getData();
				test.check(data != null && "Probe".equals(data.getName()), "created character keeps the name");
				test.check(data == null
						|| data.getAbilities().stream().noneMatch(a -> "test-creation".equals(a.getTemplateId())),
						"created character does not get a creation-blocked ability");
				test.markHadCharacter();
				next(test);
			}
			case WAIT_SAVED -> {
				if (!existingChecks.tick(test)) {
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

	private static AbilityTemplate firstCreationAbility(UiTest test) {
		for (AbilityTemplate template : AbilityTemplateManager.getInstance()
				.getAllForPlayer(test.mc().player.getUUID())) {
			if (template.isAvailableAtCreation() && template.getAccess() == AbilityAccess.OPEN
					&& !template.needsApproval(1)) {
				return template;
			}
		}
		return null;
	}

	private static void clickCreatorAbility(UiTest test) {
		var screen = test.mc().screen;
		if (screen == null) {
			return;
		}
		int left = (screen.width - 400) / 2;
		int top = (screen.height - 380) / 2;
		int infoY = top + 35;
		String desc = UiTest.tr("bellamod.character.creation.abilities.description");
		infoY += test.mc().font.split(Component.literal(desc), 360).size() * (test.mc().font.lineHeight + 2);
		infoY += test.mc().font.lineHeight + 2;
		infoY += 20;
		int listStartY = infoY + 29;
		screen.mouseClicked(left + 40, listStartY + 4, 0);
	}

	private void next(UiTest test) {
		step = Step.values()[step.ordinal() + 1];
		test.nextStep();
	}
}
