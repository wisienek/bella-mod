package net.wisienek.bellamod.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.wisienek.bellamod.BellaMod;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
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

	private CharacterDataManager () { }

	public static CharacterDataManager getInstance () {
		if ( INSTANCE == null ) {
			INSTANCE = new CharacterDataManager();
		}
		return INSTANCE;
	}

	/**
	 * Initialize the manager with server instance
	 */
	public void initialize (MinecraftServer server) {
		this.server = server;
		this.dataFolder = new File(server.getWorldPath(LevelResource.ROOT).toFile(), DATA_FOLDER);

		if ( !dataFolder.exists() ) {
			dataFolder.mkdirs();
		}

		BellaMod.LOGGER.info("Character Data Manager initialized at: {}", dataFolder.getAbsolutePath());
	}

	/**
	 * Get character data for a player, creating new if doesn't exist
	 */
	public PlayerCharacterData getOrCreateData (UUID playerUUID) {
		if ( !characterData.containsKey(playerUUID) ) {
			PlayerCharacterData data = loadFromDisk(playerUUID);
			if ( data == null ) {
				data = new PlayerCharacterData(playerUUID);
				BellaMod.LOGGER.info("Created new character data for player: {}", playerUUID);
			}
			else {
				BellaMod.LOGGER.info("Loaded character data for player: {}", playerUUID);
			}
			characterData.put(playerUUID, data);
		}
		return characterData.get(playerUUID);
	}

	/**
	 * Get character data if it exists
	 */
	public PlayerCharacterData getData (UUID playerUUID) {
		return characterData.get(playerUUID);
	}

	/**
	 * Save character data to disk
	 */
	public void saveData (UUID playerUUID) {
		PlayerCharacterData data = characterData.get(playerUUID);
		if ( data != null ) {
			saveToDisk(data);
		}
	}

	/**
	 * Save all character data
	 */
	public void saveAll () {
		BellaMod.LOGGER.info("Saving all character data...");
		for ( PlayerCharacterData data : characterData.values() ) {
			saveToDisk(data);
		}
		BellaMod.LOGGER.info("Saved {} character profiles", characterData.size());
	}

	/**
	 * Save data to disk
	 */
	private void saveToDisk (PlayerCharacterData data) {
		try {
			File file = getPlayerFile(data.getPlayerUUID());
			CompoundTag tag = data.serializeNBT();
			NbtIo.writeCompressed(tag, file);
		} catch ( IOException e ) {
			BellaMod.LOGGER.error("Failed to save character data for {}", data.getPlayerUUID(), e);
		}
	}

	/**
	 * Load data from disk
	 */
	private PlayerCharacterData loadFromDisk (UUID playerUUID) {
		try {
			File file = getPlayerFile(playerUUID);
			if ( !file.exists() ) {
				return null;
			}

			CompoundTag tag = NbtIo.readCompressed(file);
			PlayerCharacterData data = new PlayerCharacterData(playerUUID);
			data.deserializeNBT(tag);
			return data;

		} catch ( IOException e ) {
			BellaMod.LOGGER.error("Failed to load character data for {}", playerUUID, e);
			return null;
		}
	}

	/**
	 * Get the file for a player's data
	 */
	private File getPlayerFile (UUID playerUUID) {
		return new File(dataFolder, playerUUID.toString() + ".dat");
	}

	/**
	 * Remove character data from memory (doesn't delete from disk)
	 */
	public void unloadData (UUID playerUUID) {
		characterData.remove(playerUUID);
	}

	/**
	 * Get all loaded character data (admin use)
	 */
	public Map<UUID, PlayerCharacterData> getAllLoadedData () {
		return new HashMap<>(characterData);
	}
}