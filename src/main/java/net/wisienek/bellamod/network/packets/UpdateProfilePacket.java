package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class UpdateProfilePacket {

	private final String characterName;
	private final String characterLastname;
	private final int age;
	private final int looksAge;
	private final String dateOfBirth;
	private final String race;
	private final String raceId;
	private final String raceSpecialization;
	private final List<String> selectedAttributeIds;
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
			String race, String raceId, String raceSpecialization, List<String> selectedAttributeIds,
			String description, String forumCharacterSheetUrl, String adminPanelUrl,
			String personality, String appearance, String oocNotes,
			int monthlyZlotnik, int monthlySrebrnik, int monthlyMiedziak) {
		this.characterName = characterName;
		this.characterLastname = characterLastname;
		this.age = age;
		this.looksAge = looksAge;
		this.dateOfBirth = dateOfBirth;
		this.race = race;
		this.raceId = raceId;
		this.raceSpecialization = raceSpecialization != null ? raceSpecialization : "";
		this.selectedAttributeIds = selectedAttributeIds != null ? new ArrayList<>(selectedAttributeIds)
				: new ArrayList<>();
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
		buf.writeUtf(packet.raceSpecialization != null ? packet.raceSpecialization : "");
		buf.writeInt(packet.selectedAttributeIds.size());
		for (String attrId : packet.selectedAttributeIds) {
			buf.writeUtf(attrId);
		}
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
		String characterName = buf.readUtf();
		String characterLastname = buf.readUtf();
		int age = buf.readInt();
		int looksAge = buf.readInt();
		String dateOfBirth = buf.readUtf();
		String race = buf.readUtf();
		String raceId = buf.readUtf();
		String raceSpecialization = buf.readUtf();
		int attributeCount = buf.readInt();
		List<String> selectedAttributeIds = new ArrayList<>();
		for (int i = 0; i < attributeCount; i++) {
			selectedAttributeIds.add(buf.readUtf());
		}
		String description = buf.readUtf();
		String forumCharacterSheetUrl = buf.readUtf();
		String adminPanelUrl = buf.readUtf();
		String personality = buf.readUtf();
		String appearance = buf.readUtf();
		String oocNotes = buf.readUtf();
		int monthlyZlotnik = buf.readInt();
		int monthlySrebrnik = buf.readInt();
		int monthlyMiedziak = buf.readInt();
		return new UpdateProfilePacket(
				characterName, characterLastname, age, looksAge, dateOfBirth,
				race, raceId, raceSpecialization, selectedAttributeIds,
				description, forumCharacterSheetUrl, adminPanelUrl,
				personality, appearance, oocNotes,
				monthlyZlotnik, monthlySrebrnik, monthlyMiedziak);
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
			data.setRaceSpecialization(packet.raceSpecialization != null ? packet.raceSpecialization : "");
			data.setSelectedAttributeIds(packet.selectedAttributeIds);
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
