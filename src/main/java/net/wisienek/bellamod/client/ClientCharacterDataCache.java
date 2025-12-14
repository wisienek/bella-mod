package net.wisienek.bellamod.client;

import net.minecraft.nbt.CompoundTag;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.UUID;

import javax.annotation.Nonnull;

public class ClientCharacterDataCache {

	private static PlayerCharacterData data;

	public static boolean hasData() {
		return data != null;
	}

	public static PlayerCharacterData getData() {
		return data;
	}

	public static void setData(@Nonnull CompoundTag tag) {
		UUID uuid = tag.contains("PlayerUUID") ? tag.getUUID("PlayerUUID") : new UUID(0L, 0L);
		PlayerCharacterData d = new PlayerCharacterData(uuid);
		d.deserializeNBT(tag);
		data = d;
	}

	public static void clear() {
		data = null;
	}
}
