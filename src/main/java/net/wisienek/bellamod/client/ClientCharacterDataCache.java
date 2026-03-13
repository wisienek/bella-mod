package net.wisienek.bellamod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.util.CuriosSnapshotUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nonnull;

public class ClientCharacterDataCache {

	private static PlayerCharacterData data;
	private static CompoundTag curiosData = new CompoundTag();
	private static boolean isLoading = false;
	private static final List<Runnable> pendingCallbacks = new ArrayList<>();

	public static boolean hasData() {
		return data != null;
	}

	public static void refreshCuriosFromLocalPlayer() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			setCuriosData(CuriosSnapshotUtil.createSnapshot(mc.player));
		}
	}

	public static boolean isLoading() {
		return isLoading;
	}

	public static PlayerCharacterData getData() {
		return data;
	}

	public static CompoundTag getCuriosData() {
		return curiosData.copy();
	}

	public static void setCuriosData(CompoundTag tag) {
		curiosData = tag == null ? new CompoundTag() : tag.copy();
	}

	/**
	 * Request data to be loaded. If data is already available, callback is executed
	 * immediately.
	 * If data is loading, callback is queued. If no request is in progress, starts
	 * loading.
	 * 
	 * @param onDataLoaded Callback to execute when data is loaded
	 * @param requestData  Function to call to request data from server
	 */
	public static void ensureDataLoaded(@Nonnull Runnable onDataLoaded, @Nonnull Runnable requestData) {
		if (hasData()) {
			onDataLoaded.run();
			return;
		}

		synchronized (pendingCallbacks) {
			pendingCallbacks.add(onDataLoaded);
		}

		if (!isLoading) {
			isLoading = true;
			requestData.run();
		}
	}

	public static void setData(@Nonnull CompoundTag tag) {
		UUID uuid = tag.contains("PlayerUUID") ? tag.getUUID("PlayerUUID") : new UUID(0L, 0L);
		PlayerCharacterData d = new PlayerCharacterData(uuid);
		d.deserializeNBT(tag);
		data = d;
		isLoading = false;

		synchronized (pendingCallbacks) {
			for (Runnable callback : pendingCallbacks) {
				callback.run();
			}
			pendingCallbacks.clear();
		}
	}

	public static void clear() {
		data = null;
		curiosData = new CompoundTag();
		isLoading = false;
		synchronized (pendingCallbacks) {
			pendingCallbacks.clear();
		}
	}

	public static void clearDataIfNot(UUID expectedPlayerUUID) {
		if (expectedPlayerUUID != null && data != null && !expectedPlayerUUID.equals(data.getPlayerUUID())) {
			data = null;
		}
	}
}
