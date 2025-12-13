package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.function.Supplier;

public class UpdateProfilePacket {

	private final String characterName;
	private final int age;
	private final String dateOfBirth;
	private final String personality;
	private final String appearance;
	private final String oocNotes;

	public UpdateProfilePacket (
			String characterName, int age, String dateOfBirth, String personality, String appearance, String oocNotes
	) {
		this.characterName = characterName;
		this.age = age;
		this.dateOfBirth = dateOfBirth;
		this.personality = personality;
		this.appearance = appearance;
		this.oocNotes = oocNotes;
	}

	public static void encode (UpdateProfilePacket packet, FriendlyByteBuf buf) {
		buf.writeUtf(packet.characterName);
		buf.writeInt(packet.age);
		buf.writeUtf(packet.dateOfBirth);
		buf.writeUtf(packet.personality);
		buf.writeUtf(packet.appearance);
		buf.writeUtf(packet.oocNotes);
	}

	public static UpdateProfilePacket decode (FriendlyByteBuf buf) {
		return new UpdateProfilePacket(buf.readUtf(), buf.readInt(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
		                               buf.readUtf());
	}

	public static void handle (UpdateProfilePacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if ( player != null && PermissionHandler.canEditOwnProfile(player) ) {
				PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());

				data.setCharacterName(packet.characterName);
				data.setAge(packet.age);
				data.setDateOfBirth(packet.dateOfBirth);
				data.setPersonality(packet.personality);
				data.setAppearance(packet.appearance);
				data.setOocNotes(packet.oocNotes);

				CharacterDataManager.getInstance().saveData(player.getUUID());

				NetworkHandler.INSTANCE.sendTo(new SyncCharacterDataPacket(data), player.connection.connection,
				                               net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT);
			}
		});
		ctx.get().setPacketHandled(true);
	}
}