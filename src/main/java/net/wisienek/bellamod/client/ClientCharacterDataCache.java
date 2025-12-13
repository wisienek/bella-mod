package net.wisienek.bellamod.client;

import net.minecraft.nbt.CompoundTag;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.UUID;

/**
 * Client-side cache for character data
 * Stores the current player's character data received from server
 */
public class ClientCharacterDataCache {

	private static PlayerCharacterData characterData = null;

	/**
	 * Get the cached character data
	 *
	 * @return The cached data, or null if not loaded
	 */
	public static PlayerCharacterData getCharacterData () {
		return characterData;
	}

	/**
	 * Set the character data directly
	 *
	 * @param data The character data to cache
	 */
	public static void setCharacterData (PlayerCharacterData data) {
		characterData = data;
	}

	/**
	 * Set character data from NBT (used by network packets)
	 *
	 * @param nbt The NBT data to deserialize
	 */
	public static void setData (CompoundTag nbt) {
		if ( nbt != null ) {
			UUID playerUUID = nbt.getUUID("PlayerUUID");
			characterData = new PlayerCharacterData(playerUUID);
			characterData.deserializeNBT(nbt);
		}
		else {
			characterData = null;
		}
	}

	/**
	 * Clear the cached data
	 */
	public static void clear () {
		characterData = null;
	}

	/**
	 * Check if data is cached
	 *
	 * @return true if data exists, false otherwise
	 */
	public static boolean hasData () {
		return characterData != null;
	}
}