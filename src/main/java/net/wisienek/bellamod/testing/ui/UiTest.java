package net.wisienek.bellamod.testing.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.ClientKnownPlayersCache;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTabButton;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.data.AbilityStatus;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.CharacterAbility;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.SyncAbilityTemplatesPacket;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;
import net.wisienek.bellamod.network.packets.SyncRaceTemplatesPacket;
import net.wisienek.bellamod.util.AbilityTemplateFileManager;
import net.wisienek.bellamod.util.RaceTemplateFileManager;
import net.wisienek.bellamod.util.TextSanitizer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class UiTest {

	public static final String ABILITY_NAME = "Probe Flow Ability";
	public static final String ABILITY_EDITED = "Probe Flow Ability Edited";
	public static final String ABILITY_ID = "probe-flow-ability";
	public static final String IMPORT_ID = "probe-import";
	public static final String RACE_NAME = "Probe Flow Race";
	public static final String RACE_EDITED = "Probe Flow Race Edited";
	public static final String RACE_ID = "probe-flow-race";
	public static final String SPEC_ID = "probe-spec";
	public static final String ATTR_ID = "probe-attr";
	public static final String ATTR_NAME = "Probe Attr";
	public static final String ATTR_EDITED = "Probe Attr Edited";
	public static final String PROFILE_NAME = "ProbeName";
	public static final String ADMIN_PROFILE_NAME = "ProbeAdmin";
	public static final String LEVEL_ABILITY = "test-hidden";

	private final Minecraft mc;
	private final List<String> lines = new ArrayList<>();
	private int failed;
	private int stepTicks;
	private boolean waitLogged;
	private boolean finished;

	private volatile String characterBackup;
	private volatile boolean backupReady;
	private volatile boolean serverDone;
	private boolean hadCharacter;
	private boolean originalHadCharacter;

	public UiTest(Minecraft mc) {
		this.mc = mc;
	}

	public Minecraft mc() {
		return mc;
	}

	public int stepTicks() {
		return stepTicks;
	}

	public void bumpStep() {
		stepTicks++;
	}

	public void nextStep() {
		stepTicks = 0;
		waitLogged = false;
	}

	public boolean hadCharacter() {
		return hadCharacter;
	}

	public boolean originalHadCharacter() {
		return originalHadCharacter;
	}

	public void rememberCharacterState() {
		hadCharacter = !CharacterCreatorScreen.shouldShowCreator();
		originalHadCharacter = hadCharacter;
	}

	public void markHadCharacter() {
		hadCharacter = true;
	}

	public boolean backupReady() {
		return backupReady;
	}

	public boolean serverDone() {
		return serverDone;
	}

	public void backupCharacter() {
		onServer(server -> {
			PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(mc.player.getUUID());
			characterBackup = PlayerCharacterData.toJSONString(data);
			backupReady = true;
		});
	}

	public void restoreCharacter() {
		serverDone = false;
		onServer(server -> {
			if (characterBackup == null || mc.player == null) {
				serverDone = true;
				return;
			}
			UUID id = mc.player.getUUID();
			PlayerCharacterData data = PlayerCharacterData.fromJSONString(characterBackup, id);
			CharacterDataManager.getInstance().setData(id, data);
			CharacterDataManager.getInstance().saveData(id);
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null) {
				NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
			}
			serverDone = true;
		});
	}

	public boolean characterRestored() {
		if (!originalHadCharacter) {
			return CharacterCreatorScreen.shouldShowCreator() || characterBackup == null;
		}
		PlayerCharacterData data = ClientCharacterDataCache.getData();
		if (data == null || characterBackup == null) {
			return false;
		}
		PlayerCharacterData backup = PlayerCharacterData.fromJSONString(characterBackup, data.getPlayerUUID());
		return backup.getName().equals(data.getName()) && backup.getRaceId().equals(data.getRaceId())
				&& backup.getAbilities().size() == data.getAbilities().size();
	}

	public void cleanupArtifacts() {
		try {
			Files.deleteIfExists(importPath());
			Files.deleteIfExists(Path.of("data", "bellamod", "ability_templates", ABILITY_ID + ".json"));
			Files.deleteIfExists(Path.of("data", "bellamod", "race_templates", RACE_ID + ".json"));
		} catch (Exception ignored) {
		}
		onServer(server -> {
			AbilityTemplateManager abilities = AbilityTemplateManager.getInstance();
			abilities.remove(ABILITY_ID);
			abilities.remove(IMPORT_ID);
			RaceTemplateManager races = RaceTemplateManager.getInstance();
			for (RaceTemplate race : List.copyOf(races.getAll())) {
				String name = TextSanitizer.stripLegacyFormatting(race.getName());
				if (RACE_NAME.equals(name) || RACE_EDITED.equals(name) || race.getId().startsWith(RACE_ID)) {
					races.remove(race.getId());
					try {
						Files.deleteIfExists(RaceTemplateFileManager.getServerRacesDir(server)
								.resolve(race.getId() + ".json"));
					} catch (Exception ignored) {
					}
				}
			}
			try {
				Files.deleteIfExists(AbilityTemplateFileManager.getServerAbilitiesDir(server)
						.resolve(ABILITY_ID + ".json"));
				Files.deleteIfExists(AbilityTemplateFileManager.getServerAbilitiesDir(server)
						.resolve(IMPORT_ID + ".json"));
			} catch (Exception ignored) {
			}
			NetworkHandler.broadcastToAll(server,
					new SyncAbilityTemplatesPacket(new ArrayList<>(abilities.getAll())));
			NetworkHandler.broadcastToAll(server, new SyncRaceTemplatesPacket(new ArrayList<>(races.getAll())));
		});
	}

	public void writeImportFile() {
		try {
			Files.createDirectories(importPath().getParent());
			Files.writeString(importPath(), """
					{
					  "id": "probe-import",
					  "name": "Probe Import",
					  "description": "",
					  "type": "adaptation",
					  "modifiers": { "strength_per_level": 0, "agility_per_level": 0, "intelligence_per_level": 0 },
					  "cost": { "base": 1, "per_level": 1 }
					}
					""", StandardCharsets.UTF_8);
		} catch (Exception e) {
			fail("could not write import file: " + e.getMessage());
		}
	}

	public Path importPath() {
		return Path.of("data", "bellamod", "ability_templates", IMPORT_ID + ".json");
	}

	public void command(String command) {
		if (mc.player != null) {
			mc.player.connection.sendCommand(command);
		}
	}

	public void onServer(Consumer<MinecraftServer> action) {
		MinecraftServer server = mc.getSingleplayerServer();
		if (server == null) {
			fail("no integrated server");
			return;
		}
		server.execute(() -> action.accept(server));
	}

	public boolean waitFor(boolean condition, String message) {
		if (condition) {
			if (!waitLogged) {
				check(true, message);
				waitLogged = true;
			}
			return true;
		}
		if (stepTicks > 200) {
			fail(message);
			String screen = mc.screen == null ? "none" : mc.screen.getClass().getSimpleName();
			System.out.println("[bellamod-ui-test] TIMEOUT " + message + " ticks=" + stepTicks + " screen=" + screen);
			return true;
		}
		return false;
	}

	public boolean waitScreen(Class<?> type, String message) {
		return waitFor(type.isInstance(mc.screen), message);
	}

	public void finish() {
		if (finished) {
			return;
		}
		finished = true;
		lines.add(failed == 0 ? "UiPanelProbe ok" : "UiPanelProbe failed: " + failed);
		try {
			Files.write(Path.of("ui-panel-test.txt"), lines, StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.out.println("[bellamod-ui-test] could not write report: " + e.getMessage());
		}
		for (String line : lines) {
			System.out.println("[bellamod-ui-test] " + line);
		}
		mc.setScreen(null);
	}

	public boolean finished() {
		return finished;
	}

	public boolean click(String label) {
		return clickButton(label, false);
	}

	public boolean clickTopButton(String label) {
		return clickButton(label, true);
	}

	public boolean clickBottomButton(String label) {
		Button pick = null;
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof Button button && label.equals(button.getMessage().getString())) {
				if (pick == null || button.getY() >= pick.getY()) {
					pick = button;
				}
			}
		}
		if (pick == null) {
			return false;
		}
		pick.onPress();
		return true;
	}

	private boolean clickButton(String label, boolean topmost) {
		Button pick = null;
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof Button button && label.equals(button.getMessage().getString())) {
				if (!topmost) {
					button.onPress();
					return true;
				}
				if (pick == null || button.getY() < pick.getY()) {
					pick = button;
				}
			}
		}
		if (pick == null) {
			return false;
		}
		pick.onPress();
		return true;
	}

	public boolean clickTopIcon() {
		IconButton pick = null;
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof IconButton icon && (pick == null || icon.getY() < pick.getY())) {
				pick = icon;
			}
		}
		return pressIcon(pick);
	}

	public boolean clickRightIcon() {
		IconButton pick = null;
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof IconButton icon && (pick == null || icon.getX() >= pick.getX())) {
				pick = icon;
			}
		}
		return pressIcon(pick);
	}

	public boolean clickIcon() {
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof IconButton icon) {
				return pressIcon(icon);
			}
		}
		return false;
	}

	public boolean clickWideIcon() {
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof IconButton icon && icon.getWidth() >= 180) {
				return pressIcon(icon);
			}
		}
		return false;
	}

	public boolean clickIconWidth(int width, boolean rightmost) {
		IconButton pick = null;
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof IconButton icon && icon.getWidth() == width) {
				if (!rightmost) {
					return pressIcon(icon);
				}
				if (pick == null || icon.getX() >= pick.getX()) {
					pick = icon;
				}
			}
		}
		return pressIcon(pick);
	}

	public boolean clickTopTab(int index) {
		List<InventoryTopTabButton> tabs = new ArrayList<>();
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof InventoryTopTabButton tab) {
				tabs.add(tab);
			}
		}
		tabs.sort((a, b) -> Integer.compare(a.getX(), b.getX()));
		if (index < 0 || index >= tabs.size()) {
			return false;
		}
		InventoryTopTabButton pick = tabs.get(index);
		pick.setFocused(true);
		return pick.mouseClicked(pick.getX() + 2, pick.getY() + 2, 0);
	}

	public boolean clickStatsTab() {
		InventoryTopTabButton pick = null;
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof InventoryTopTabButton tab && (pick == null || tab.getX() >= pick.getX())) {
				pick = tab;
			}
		}
		if (pick == null) {
			return false;
		}
		pick.setFocused(true);
		return pick.mouseClicked(pick.getX() + 2, pick.getY() + 2, 0);
	}

	public void setFilter(String value) {
		EditBox box = firstEdit();
		if (box != null) {
			box.setValue(value);
		}
	}

	public void setEdit(String label, String value) {
		Screen screen = mc.screen;
		if (screen == null) {
			return;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof EditBox box && label.equals(box.getMessage().getString())) {
				box.setValue(value);
				return;
			}
		}
	}

	public void setFirstEdit(String value) {
		EditBox box = firstEdit();
		if (box != null) {
			box.setValue(value);
		}
	}

	public EditBox firstEdit() {
		Screen screen = mc.screen;
		if (screen == null) {
			return null;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof EditBox box) {
				return box;
			}
		}
		return null;
	}

	public boolean hasButton(String label) {
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof Button button && label.equals(button.getMessage().getString())) {
				return true;
			}
		}
		return false;
	}

	public boolean hasEditBox() {
		return firstEdit() != null;
	}

	public boolean hasEditValue(String value) {
		Screen screen = mc.screen;
		if (screen == null) {
			return false;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof EditBox box && value.equals(box.getValue())) {
				return true;
			}
		}
		return false;
	}

	public boolean hasCycle(String label) {
		return findCycle(label) != null;
	}

	public CycleButton<?> findCycle(String label) {
		Screen screen = mc.screen;
		if (screen == null) {
			return null;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof CycleButton<?> cycle && label.equals(cycle.getMessage().getString())) {
				return cycle;
			}
			if (child instanceof AbstractWidget widget && label.equals(widget.getMessage().getString())
					&& widget instanceof CycleButton<?> cycle) {
				return cycle;
			}
		}
		return null;
	}

	public CycleButton<?> firstCycle() {
		Screen screen = mc.screen;
		if (screen == null) {
			return null;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof CycleButton<?> cycle) {
				return cycle;
			}
		}
		return null;
	}

	public int skillPoints() {
		PlayerCharacterData data = ClientCharacterDataCache.getData();
		return data == null ? -1 : data.getAvailableSkillPoints();
	}

	public int abilityLevel(String templateId) {
		PlayerCharacterData data = ClientCharacterDataCache.getData();
		if (data == null || templateId == null) {
			return 0;
		}
		for (CharacterAbility ability : data.getAbilities()) {
			if (templateId.equals(ability.getTemplateId()) && ability.getStatus() == AbilityStatus.APPROVED) {
				return ability.getLevel();
			}
		}
		return 0;
	}

	public boolean knownPlayersReady() {
		return !ClientKnownPlayersCache.isEmpty();
	}

	public void clearTemplateAbility(String templateId) {
		onServer(server -> {
			if (mc.player == null) {
				return;
			}
			UUID id = mc.player.getUUID();
			PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(id);
			for (CharacterAbility ability : data.getAbilities()) {
				if (templateId.equals(ability.getTemplateId())) {
					data.removeAbility(ability.getId());
				}
			}
			data.clearApplicationCooldown(templateId);
			CharacterDataManager.getInstance().saveData(id);
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null) {
				NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
			}
		});
	}

	public void keepOnlyAbility(String templateId) {
		onServer(server -> {
			if (mc.player == null) {
				return;
			}
			UUID id = mc.player.getUUID();
			PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(id);
			for (CharacterAbility ability : List.copyOf(data.getAbilities())) {
				data.removeAbility(ability.getId());
			}
			AbilityTemplate template = AbilityTemplateManager.getInstance().get(templateId);
			CharacterAbility ability = template != null ? template.createAbility(1) : new CharacterAbility();
			if (template == null) {
				ability.setTemplateId(templateId);
				ability.setLevel(1);
			}
			ability.setStatus(AbilityStatus.APPROVED);
			data.addAbility(ability);
			data.recalculateStats();
			CharacterDataManager.getInstance().saveData(id);
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null) {
				NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
			}
		});
	}

	public boolean hasAbility(String templateId, AbilityStatus status) {
		PlayerCharacterData data = ClientCharacterDataCache.getData();
		if (data == null || templateId == null) {
			return false;
		}
		for (CharacterAbility ability : data.getAbilities()) {
			if (templateId.equals(ability.getTemplateId()) && ability.getStatus() == status) {
				return true;
			}
		}
		return false;
	}

	public void clickFirstRow(int popupW, int popupH, int listTop) {
		Screen screen = mc.screen;
		if (screen == null) {
			return;
		}
		int left = (screen.width - popupW) / 2;
		int top = (screen.height - popupH) / 2;
		screen.mouseClicked(left + 30, top + listTop + 4, 0);
	}

	public void clickWhitelistAvailable() {
		Screen screen = mc.screen;
		if (screen == null) {
			return;
		}
		int panelWidth = Math.min(360, Math.max(200, screen.width - 8));
		int panelHeight = Math.min(260, Math.max(160, screen.height - 8));
		int left = Math.max(4, (screen.width - panelWidth) / 2);
		int top = Math.max(4, (screen.height - panelHeight) / 2);
		int listTop = top + 28 + 18 + 10 + 8;
		screen.mouseClicked(left + 30, listTop + 4, 0);
	}

	public static String tr(String key) {
		return Component.translatable(key).getString();
	}

	public static int parseInt(String value, int fallback) {
		try {
			return Integer.parseInt(value);
		} catch (Exception e) {
			return fallback;
		}
	}

	public void check(boolean condition, String message) {
		lines.add((condition ? "PASS " : "FAIL ") + message);
		if (!condition) {
			failed++;
		}
	}

	public void fail(String message) {
		check(false, message);
	}

	public void note(String message) {
		lines.add(message);
	}

	private static boolean pressIcon(IconButton icon) {
		if (icon == null) {
			return false;
		}
		icon.setFocused(true);
		return icon.mouseClicked(icon.getX() + 2, icon.getY() + 2, 0);
	}
}
