package net.wisienek.bellamod.client;

import net.minecraft.nbt.CompoundTag;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.UUID;

public class ClientCharacterDataCache {
	private static PlayerCharacterData data;

	public static void set (PlayerCharacterData newData) {
		data = newData;
	}

	public static PlayerCharacterData get () {
		return data;
	}

	public static boolean hasData () {
		return data != null;
	}

	public static void clear () {
		data = null;
	}
}