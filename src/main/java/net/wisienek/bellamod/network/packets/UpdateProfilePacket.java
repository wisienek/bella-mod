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
	private final String characterLastname;
	private final int age;
	private final int looksAge;
	private final String dateOfBirth;
	private final String race;
	private final String raceId;
	private final String description;
	private final String forumCharacterSheetUrl;
	private final String adminPanelUrl;
	private final String personality;
	private final String appearance;
	private final String oocNotes;
	private final int monthlyZlotnik;
	private final int monthlySrebrnik;
	private final int monthlyMiedziak;

	public UpdateProfilePacket(
			String characterName, String characterLastname, int age, int looksAge, String dateOfBirth,
			String race, String raceId, String description, String forumCharacterSheetUrl, String adminPanelUrl,
			String personality, String appearance, String oocNotes,
			int monthlyZlotnik, int monthlySrebrnik, int monthlyMiedziak) {
		this.characterName = characterName;
		this.characterLastname = characterLastname;
		this.age = age;
		this.looksAge = looksAge;
		this.dateOfBirth = dateOfBirth;
		this.race = race;
		this.raceId = raceId;
		this.description = description;
		this.forumCharacterSheetUrl = forumCharacterSheetUrl;
		this.adminPanelUrl = adminPanelUrl;
		this.personality = personality;
		this.appearance = appearance;
		this.oocNotes = oocNotes;
		this.monthlyZlotnik = monthlyZlotnik;
		this.monthlySrebrnik = monthlySrebrnik;
		this.monthlyMiedziak = monthlyMiedziak;
	}

	public static void encode(UpdateProfilePacket packet, FriendlyByteBuf buf) {
		buf.writeUtf(packet.characterName);
		buf.writeUtf(packet.characterLastname);
		buf.writeInt(packet.age);
		buf.writeInt(packet.looksAge);
		buf.writeUtf(packet.dateOfBirth);
		buf.writeUtf(packet.race);
		buf.writeUtf(packet.raceId != null ? packet.raceId : "");
		buf.writeUtf(packet.description);
		buf.writeUtf(packet.forumCharacterSheetUrl);
		buf.writeUtf(packet.adminPanelUrl);
		buf.writeUtf(packet.personality);
		buf.writeUtf(packet.appearance);
		buf.writeUtf(packet.oocNotes);
		buf.writeInt(packet.monthlyZlotnik);
		buf.writeInt(packet.monthlySrebrnik);
		buf.writeInt(packet.monthlyMiedziak);
	}

	public static UpdateProfilePacket decode(FriendlyByteBuf buf) {
		return new UpdateProfilePacket(
				buf.readUtf(), buf.readUtf(), buf.readInt(), buf.readInt(), buf.readUtf(),
				buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
				buf.readUtf(), buf.readUtf(), buf.readUtf(),
				buf.readInt(), buf.readInt(), buf.readInt());
	}

	public static void handle(UpdateProfilePacket packet, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			ServerPlayer player = ctx.get().getSender();
			if (player == null)
				return;
			if (!PermissionHandler.canEditOwnProfile(player))
				return;

			PlayerCharacterData data = CharacterDataManager.getInstance().getOrCreateData(player.getUUID());
			data.setName(packet.characterName);
			data.setLastname(packet.characterLastname);
			data.setAge(packet.age);
			data.setLooksAge(packet.looksAge);
			data.setDateOfBirth(packet.dateOfBirth);
			data.setRace(packet.race);
			data.setRaceId(packet.raceId != null ? packet.raceId : "");
			data.setDescription(packet.description);
			data.setForumCharacterSheetUrl(packet.forumCharacterSheetUrl);
			data.setAdminPanelUrl(packet.adminPanelUrl);
			data.setPersonality(packet.personality);
			data.setAppearance(packet.appearance);
			data.setOocNotes(packet.oocNotes);
			data.setMonthlyZlotnik(packet.monthlyZlotnik);
			data.setMonthlySrebrnik(packet.monthlySrebrnik);
			data.setMonthlyMiedziak(packet.monthlyMiedziak);

			CharacterDataManager.getInstance().saveData(player.getUUID());
			NetworkHandler.sendToClient(player, new SyncCharacterDataPacket(data));
		});
		ctx.get().setPacketHandled(true);
	}
}
