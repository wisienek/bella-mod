package net.wisienek.bellamod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;
import net.wisienek.bellamod.testing.ui.AbilityWhitelistScenario;
import net.wisienek.bellamod.testing.ui.AdminAbilityScenario;
import net.wisienek.bellamod.testing.ui.AdminCharacterScenario;
import net.wisienek.bellamod.testing.ui.AdminPendingScenario;
import net.wisienek.bellamod.testing.ui.AdminPlayersScenario;
import net.wisienek.bellamod.testing.ui.CreateCharacterScenario;
import net.wisienek.bellamod.testing.ui.ExistingCharacterScenario;
import net.wisienek.bellamod.testing.ui.RaceScenario;
import net.wisienek.bellamod.testing.ui.ServerConfigScenario;
import net.wisienek.bellamod.testing.ui.UiScenario;
import net.wisienek.bellamod.testing.ui.UiTest;
import net.wisienek.bellamod.testing.ui.UserAbilityScenario;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class UiPanelProbe {

	private enum Phase {
		BACKUP,
		WAIT_BACKUP,
		CLEANUP,
		WAIT_CLEANUP,
		RUN,
		RESTORE,
		WAIT_RESTORE,
		FINISH
	}

	private static boolean worldLoadStarted;
	private static boolean dataRequested;
	private static int waitTicks;
	private static int dataWaitTicks;
	private static UiTest test;
	private static Phase phase = Phase.BACKUP;
	private static List<UiScenario> queue = List.of();
	private static int queueIndex;
	private static final Set<String> completed = new LinkedHashSet<>();

	private UiPanelProbe() {
	}

	public static void tick() {
		if (test != null && test.finished()) {
			return;
		}
		if (!"true".equals(System.getProperty("bellamod.uiTest"))) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		mc.options.pauseOnLostFocus = false;
		if (mc.isPaused()) {
			mc.pauseGame(false);
		}
		if (mc.player == null || mc.level == null) {
			if (!worldLoadStarted && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
				worldLoadStarted = true;
				String world = System.getProperty("bellamod.uiTestWorld", "New World");
				mc.createWorldOpenFlows().loadLevel(mc.screen, world);
			}
			return;
		}
		if (test == null && AbilityTemplateManager.getInstance().getAll().isEmpty()) {
			return;
		}
		waitTicks++;
		if (waitTicks < 40) {
			return;
		}
		if (!ClientCharacterDataCache.hasData()) {
			if (!dataRequested) {
				dataRequested = true;
				NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
			}
			dataWaitTicks++;
			if (dataWaitTicks < 60) {
				return;
			}
		}
		if (test == null) {
			test = new UiTest(mc);
			test.rememberCharacterState();
			queue = buildQueue(test);
		}
		test.bumpStep();
		try {
			advance();
		} catch (Exception e) {
			test.fail("probe crashed: " + e.getMessage());
			phase = Phase.RESTORE;
			test.nextStep();
		}
	}

	private static void advance() {
		switch (phase) {
			case BACKUP -> {
				test.backupCharacter();
				next(Phase.WAIT_BACKUP);
			}
			case WAIT_BACKUP -> {
				if (!test.waitFor(test.backupReady(), "character backup")) {
					return;
				}
				next(Phase.CLEANUP);
			}
			case CLEANUP -> {
				test.cleanupArtifacts();
				next(Phase.WAIT_CLEANUP);
			}
			case WAIT_CLEANUP -> {
				if (test.stepTicks() < 5) {
					return;
				}
				next(Phase.RUN);
			}
			case RUN -> {
				if (queueIndex >= queue.size()) {
					next(Phase.RESTORE);
					return;
				}
				UiScenario scenario = queue.get(queueIndex);
				if (test.stepTicks() == 1) {
					System.out.println("[bellamod-ui-test] RUN " + scenario.id() + " " + scenario.stepName());
				}
				if (test.stepTicks() > 400) {
					test.fail(scenario.id() + " stuck at " + scenario.stepName());
					completed.add(scenario.id());
					queueIndex++;
					test.nextStep();
					return;
				}
				if (scenario.tick(test)) {
					completed.add(scenario.id());
					queueIndex++;
					test.nextStep();
				}
			}
			case RESTORE -> {
				test.restoreCharacter();
				test.cleanupArtifacts();
				next(Phase.WAIT_RESTORE);
			}
			case WAIT_RESTORE -> {
				if (!test.waitFor(test.serverDone(), "character restored")) {
					return;
				}
				next(Phase.FINISH);
			}
			case FINISH -> {
				if (test.stepTicks() < 10) {
					return;
				}
				test.finish();
			}
		}
	}

	private static List<UiScenario> buildQueue(UiTest test) {
		Map<String, UiScenario> scenarios = new LinkedHashMap<>();
		scenarios.put("admin-ability", new AdminAbilityScenario());
		scenarios.put("ability-whitelist", new AbilityWhitelistScenario());
		scenarios.put("user-ability", new UserAbilityScenario());
		scenarios.put("race", new RaceScenario());
		scenarios.put("server-config", new ServerConfigScenario());
		scenarios.put("existing-character", new ExistingCharacterScenario());
		scenarios.put("admin-players", new AdminPlayersScenario());
		scenarios.put("admin-pending", new AdminPendingScenario());
		scenarios.put("admin-character", new AdminCharacterScenario());
		scenarios.put("create-character", new CreateCharacterScenario());

		String requested = System.getProperty("bellamod.uiTestScenario", "all");
		if (requested == null || requested.isBlank()) {
			requested = "all";
		}
		List<UiScenario> built = new ArrayList<>();
		Set<String> seen = new LinkedHashSet<>();
		if ("all".equals(requested)) {
			addScenario("admin-ability", scenarios, seen, built);
			addScenario("ability-whitelist", scenarios, seen, built);
			addScenario("admin-players", scenarios, seen, built);
			if (test.hadCharacter()) {
				addScenario("user-ability", scenarios, seen, built);
			}
			addScenario("race", scenarios, seen, built);
			addScenario("server-config", scenarios, seen, built);
			if (test.hadCharacter()) {
				addScenario("existing-character", scenarios, seen, built);
				addScenario("admin-pending", scenarios, seen, built);
				addScenario("admin-character", scenarios, seen, built);
			} else {
				test.note("SKIP existing character, user ability, pending reject, and admin character until a character exists");
			}
			addScenario("create-character", scenarios, seen, built);
			if (!test.hadCharacter()) {
				addScenario("user-ability", scenarios, seen, built);
				addScenario("admin-pending", scenarios, seen, built);
				addScenario("admin-character", scenarios, seen, built);
			}
			return built;
		}
		if (!scenarios.containsKey(requested)) {
			test.fail("unknown ui test scenario: " + requested);
			return List.of();
		}
		addScenario(requested, scenarios, seen, built);
		return built;
	}

	private static void addScenario(String id, Map<String, UiScenario> scenarios, Set<String> seen,
			List<UiScenario> built) {
		if (!seen.add(id)) {
			return;
		}
		UiScenario scenario = scenarios.get(id);
		for (String dependency : scenario.dependsOn()) {
			addScenario(dependency, scenarios, seen, built);
		}
		built.add(scenario);
	}

	private static void next(Phase next) {
		phase = next;
		test.nextStep();
	}
}
