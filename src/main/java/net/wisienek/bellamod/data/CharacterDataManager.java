package net.wisienek.bellamod.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.wisienek.bellamod.BellaMod;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side manager for character data
 * Handles loading, saving, and accessing character data
 */
public class CharacterDataManager {

	private static final String DATA_FOLDER = "bellamod_characters";
	private static CharacterDataManager INSTANCE;

	private final Map<UUID, PlayerCharacterData> characterData = new HashMap<>();
	@SuppressWarnings("unused")
	private MinecraftServer server;
	private File dataFolder;

	private CharacterDataManager() {
	}

	public static CharacterDataManager getInstance() {
		if (INSTANCE == null) {
			INSTANCE = new CharacterDataManager();
		}
		return INSTANCE;
	}

	/**
	 * Initialize the manager with server instance
	 */
	public void initialize(MinecraftServer server) {
		this.server = server;
		this.dataFolder = new File(server.getWorldPath(LevelResource.ROOT).toFile(), DATA_FOLDER);

		if (!dataFolder.exists()) {
			dataFolder.mkdirs();
		}

		BellaMod.LOGGER.info("Character Data Manager initialized at: {}", dataFolder.getAbsolutePath());
	}

	/**
	 * Get character data for a player, creating new if doesn't exist
	 */
	public PlayerCharacterData getOrCreateData(UUID playerUUID) {
		if (!characterData.containsKey(playerUUID)) {
			PlayerCharacterData data = loadFromDisk(playerUUID);
			if (data == null) {
				data = new PlayerCharacterData(playerUUID);
				BellaMod.LOGGER.info("Created new character data for player: {}", playerUUID);
			} else {
				BellaMod.LOGGER.info("Loaded character data for player: {}", playerUUID);
			}
			characterData.put(playerUUID, data);
		}
		return characterData.get(playerUUID);
	}

	/**
	 * Get character data if it exists
	 */
	public PlayerCharacterData getData(UUID playerUUID) {
		return characterData.get(playerUUID);
	}

	/**
	 * Set character data (used for resetting)
	 */
	public void setData(UUID playerUUID, PlayerCharacterData data) {
		characterData.put(playerUUID, data);
	}

	/**
	 * Save character data to disk
	 */
	public void saveData(UUID playerUUID) {
		PlayerCharacterData data = characterData.get(playerUUID);
		if (data != null) {
			saveToDisk(data);
		}
	}

	/**
	 * Save all character data
	 */
	public void saveAll() {
		BellaMod.LOGGER.info("Saving all character data...");
		for (PlayerCharacterData data : characterData.values()) {
			saveToDisk(data);
		}
		BellaMod.LOGGER.info("Saved {} character profiles", characterData.size());
	}

	/**
	 * Save data to disk (JSON format)
	 */
	private void saveToDisk(PlayerCharacterData data) {
		try {
			File jsonFile = getPlayerJsonFile(data.getPlayerUUID());
			jsonFile.getParentFile().mkdirs();

			JsonObject json = data.serializeJSON();
			Gson gson = new GsonBuilder().setPrettyPrinting().create();
			String jsonString = gson.toJson(json);

			Files.writeString(jsonFile.toPath(), jsonString, StandardOpenOption.CREATE,
					StandardOpenOption.TRUNCATE_EXISTING);

			File oldDatFile = getPlayerDatFile(data.getPlayerUUID());
			if (oldDatFile.exists()) {
				try {
					oldDatFile.delete();
					BellaMod.LOGGER.info("Migrated character data from .dat to .json for {}", data.getPlayerUUID());
				} catch (Exception e) {
					BellaMod.LOGGER.warn("Could not delete old .dat file for {}", data.getPlayerUUID(), e);
				}
			}
		} catch (IOException e) {
			BellaMod.LOGGER.error("Failed to save character data for {}", data.getPlayerUUID(), e);
		}
	}

	/**
	 * Load data from disk (JSON format, with fallback to NBT for migration)
	 */
	private PlayerCharacterData loadFromDisk(UUID playerUUID) {
		File jsonFile = getPlayerJsonFile(playerUUID);
		if (jsonFile.exists()) {
			try {
				String jsonString = Files.readString(jsonFile.toPath());
				return PlayerCharacterData.fromJSONString(jsonString, playerUUID);
			} catch (IOException e) {
				BellaMod.LOGGER.error("Failed to load JSON character data for {}", playerUUID, e);
			}
		}

		File datFile = getPlayerDatFile(playerUUID);
		if (datFile.exists()) {
			try {
				CompoundTag tag = NbtIo.readCompressed(datFile);
				PlayerCharacterData data = new PlayerCharacterData(playerUUID);
				data.deserializeNBT(tag);

				saveToDisk(data);
				BellaMod.LOGGER.info("Migrated character data from .dat to .json for {}", playerUUID);

				return data;
			} catch (IOException e) {
				BellaMod.LOGGER.error("Failed to load NBT character data for {}", playerUUID, e);
			}
		}

		return null;
	}

	/**
	 * Get the JSON file for a player's data
	 */
	private File getPlayerJsonFile(UUID playerUUID) {
		return new File(dataFolder, playerUUID.toString() + ".json");
	}

	/**
	 * Get the old NBT file for a player's data (for migration)
	 */
	private File getPlayerDatFile(UUID playerUUID) {
		return new File(dataFolder, playerUUID.toString() + ".dat");
	}

	/**
	 * Remove character data from memory (doesn't delete from disk)
	 */
	public void unloadData(UUID playerUUID) {
		characterData.remove(playerUUID);
	}

	/**
	 * Get all loaded character data (admin use)
	 */
	public Map<UUID, PlayerCharacterData> getAllLoadedData() {
		return new HashMap<>(characterData);
	}

	/**
	 * Returns all UUIDs that have a character file on disk.
	 * Used to include offline players in admin sync packets.
	 */
	public List<UUID> listCharacterFileUUIDs() {
		if (dataFolder == null || !dataFolder.isDirectory())
			return List.of();
		File[] files = dataFolder.listFiles((dir, name) -> name.endsWith(".json") || name.endsWith(".dat"));
		if (files == null)
			return List.of();
		List<UUID> result = new java.util.ArrayList<>();
		for (File f : files) {
			String name = f.getName();
			String uuidStr = name.substring(0, name.lastIndexOf('.'));
			try {
				result.add(UUID.fromString(uuidStr));
			} catch (IllegalArgumentException ignored) {
			}
		}
		return result;
	}
}