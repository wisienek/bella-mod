package net.wisienek.bellamod.testing;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.wisienek.bellamod.data.AbilityAccess;
import net.wisienek.bellamod.data.AbilityAccessRules;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityType;
import net.wisienek.bellamod.network.packets.BatchApplyAbilityPacket;
import net.wisienek.bellamod.network.packets.CreateCustomAbilityPacket;
import net.wisienek.bellamod.network.packets.UpdateCustomAbilityPacket;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AbilityPanelChecks {

	private static final Pattern LANG_KEY = Pattern.compile("\"([^\"]+)\"\\s*:");
	private static final String[] REQUIRED_KEYS = {
			"bellamod.admin.base_panel.list_abilities",
			"bellamod.admin.base_panel.create_ability",
			"bellamod.admin.base_panel.show_players",
			"bellamod.admin.base_panel.pending_abilities",
			"bellamod.admin.ability.create_custom.access",
			"bellamod.admin.ability.create_custom.creation_max_level",
			"bellamod.admin.ability.create_custom.auto_approve_up_to",
			"bellamod.admin.ability.create_custom.auto_approve_locked",
			"bellamod.admin.ability.create_custom.list_empty",
			"bellamod.admin.ability.create_custom.list_none",
			"bellamod.admin.ability.create_custom.list_whitelist",
			"bellamod.admin.ability.create_custom.list_blacklist",
			"bellamod.admin.ability.create_custom.error.list_required",
			"bellamod.admin.ability.create_custom.whitelist_mode.locked",
			"bellamod.ability.access.open",
			"bellamod.ability.access.mode.request",
			"bellamod.ability.access.whitelist",
			"bellamod.ability.access.blacklist",
			"bellamod.ability.access.hidden",
			"bellamod.ability.access.request",
			"bellamod.ability.rules.access",
			"bellamod.ability.rules.max_level",
			"bellamod.ability.rules.creation_max",
			"bellamod.ability.rules.creation_unavailable",
			"bellamod.ability.rules.auto_up_to",
			"bellamod.ability.rules.whitelist_count",
			"bellamod.ability.rules.blacklist_count",
			"bellamod.character.creation.points_unit"
	};

	private AbilityPanelChecks() {
	}

	public static void main(String[] args) throws Exception {
		AbilityAccessRules.main(args);
		checkAccessParsing();
		checkTemplateRules();
		checkPlayerAndAdminLists();
		checkPacketRoundTrip();
		checkBatchDecodeCap();
		checkLangKeys();
		System.out.println("AbilityPanelChecks ok");
	}

	private static void checkAccessParsing() {
		check(AbilityAccess.fromJson(null) == AbilityAccess.OPEN, "missing access defaults to open");
		check(AbilityAccess.fromJson("na_prosbe") == AbilityAccess.REQUEST, "polish request alias");
		check(AbilityAccess.fromJson("biala_lista") == AbilityAccess.WHITELIST, "polish whitelist alias");
		check(AbilityAccess.fromJson("czarna_lista") == AbilityAccess.BLACKLIST, "polish blacklist alias");
		check(AbilityAccess.fromJson("ukryta") == AbilityAccess.HIDDEN, "polish hidden alias");
		check("whitelist".equals(AbilityAccess.WHITELIST.toJson()), "whitelist json name");
	}

	private static void checkTemplateRules() {
		UUID listed = UUID.randomUUID();
		UUID other = UUID.randomUUID();

		AbilityTemplate open = template("open", AbilityAccess.OPEN);
		check(open.isWhitelisted(other), "open empty list allows everyone");
		check(!open.needsApproval(3), "open level 3 is auto");
		check(open.needsApproval(4), "open level 4 needs gm");
		check(open.isAvailableAtCreation(), "open default is available at creation");

		AbilityTemplate oldWhitelist = template("old-whitelist", AbilityAccess.OPEN);
		oldWhitelist.addToWhitelist(listed);
		check(oldWhitelist.isWhitelisted(listed), "old whitelist allows listed player");
		check(!oldWhitelist.isWhitelisted(other), "old whitelist blocks others");
		check(oldWhitelist.alwaysRequiresApproval(), "old non-empty whitelist always needs gm");

		AbilityTemplate request = template("request", AbilityAccess.REQUEST);
		check(request.isWhitelisted(other), "request stays visible");
		check(request.needsApproval(1), "request always needs gm");
		check(request.effectiveAutoApproveUpTo() == 0, "request locks auto approve");

		AbilityTemplate whitelist = template("whitelist", AbilityAccess.WHITELIST);
		check(!whitelist.isWhitelisted(other), "empty access whitelist allows nobody");
		whitelist.addToWhitelist(listed);
		check(whitelist.isWhitelisted(listed), "access whitelist allows listed player");
		check(!whitelist.isWhitelisted(other), "access whitelist blocks others");
		check(whitelist.needsApproval(1), "access whitelist always needs gm");

		AbilityTemplate blacklist = template("blacklist", AbilityAccess.BLACKLIST);
		blacklist.setWhitelistMode(false);
		blacklist.addToWhitelist(listed);
		check(!blacklist.isWhitelisted(listed), "blacklist hides listed player");
		check(blacklist.isWhitelisted(other), "blacklist allows others");
		check(!blacklist.needsApproval(2), "blacklist keeps auto levels");

		AbilityTemplate hidden = template("hidden", AbilityAccess.HIDDEN);
		check(!hidden.isVisibleToPlayers(), "hidden is not visible");
		check(!hidden.isWhitelisted(listed), "hidden is blocked even if listed");
		check(!hidden.isAvailableAtCreation(), "hidden is unavailable at creation");

		AbilityTemplate creationOff = template("creation-off", AbilityAccess.OPEN);
		creationOff.setCreationMaxLevel(0);
		check(creationOff.isVisibleToPlayers(), "creation max 0 stays visible later");
		check(!creationOff.isAvailableAtCreation(), "creation max 0 hides at creation");
	}

	private static void checkPlayerAndAdminLists() {
		UUID listed = UUID.randomUUID();
		UUID other = UUID.randomUUID();

		AbilityTemplate open = template("open", AbilityAccess.OPEN);
		AbilityTemplate hidden = template("hidden", AbilityAccess.HIDDEN);
		AbilityTemplate whitelist = template("whitelist", AbilityAccess.WHITELIST);
		whitelist.addToWhitelist(listed);
		AbilityTemplate blacklist = template("blacklist", AbilityAccess.BLACKLIST);
		blacklist.setWhitelistMode(false);
		blacklist.addToWhitelist(listed);
		AbilityTemplate creationOff = template("creation-off", AbilityAccess.OPEN);
		creationOff.setCreationMaxLevel(0);

		List<AbilityTemplate> all = List.of(open, hidden, whitelist, blacklist, creationOff);
		check(all.size() == 5, "admin list keeps every ability");
		check(playerIds(all, listed).equals(Set.of("open", "whitelist", "creation-off")),
				"listed player sees open, whitelist and creation-off");
		check(playerIds(all, other).equals(Set.of("open", "blacklist", "creation-off")),
				"other player sees open, blacklist and creation-off");
		check(playerIds(all, other).stream().noneMatch("hidden"::equals), "player list drops hidden");
		check(all.stream().filter(t -> t.isWhitelisted(other) && t.isAvailableAtCreation())
				.map(AbilityTemplate::getId).collect(java.util.stream.Collectors.toSet())
				.equals(Set.of("open", "blacklist")),
				"creation list drops creation max 0");
	}

	private static Set<String> playerIds(List<AbilityTemplate> templates, UUID playerId) {
		Set<String> ids = new LinkedHashSet<>();
		templates.stream()
				.filter(AbilityTemplate::isVisibleToPlayers)
				.filter(template -> template.isWhitelisted(playerId))
				.map(AbilityTemplate::getId)
				.sorted()
				.forEach(ids::add);
		return ids;
	}

	private static void checkPacketRoundTrip() {
		UUID target = UUID.randomUUID();
		UUID listed = UUID.randomUUID();
		CreateCustomAbilityPacket create = new CreateCustomAbilityPacket(target, "test-whitelist", "Test Whitelist",
				"", AbilityType.OFFENSIVE, 0, 0, 0, 1, 1, 5, 0, List.of(listed.toString()), true, 0, 3, "whitelist");
		FriendlyByteBuf createBuf = new FriendlyByteBuf(Unpooled.buffer());
		CreateCustomAbilityPacket.encode(create, createBuf);
		CreateCustomAbilityPacket createDecoded = CreateCustomAbilityPacket.decode(createBuf);
		FriendlyByteBuf createAgain = new FriendlyByteBuf(Unpooled.buffer());
		CreateCustomAbilityPacket.encode(createDecoded, createAgain);
		check(sameBytes(createBuf, createAgain), "create packet keeps access fields");

		UpdateCustomAbilityPacket update = new UpdateCustomAbilityPacket("test-hidden", "Test Hidden", "",
				AbilityType.MAGIC, 0, 0, 0, 1, 1, 4, 0, List.of(), true, 2, 1, "hidden");
		FriendlyByteBuf updateBuf = new FriendlyByteBuf(Unpooled.buffer());
		UpdateCustomAbilityPacket.encode(update, updateBuf);
		UpdateCustomAbilityPacket updateDecoded = UpdateCustomAbilityPacket.decode(updateBuf);
		FriendlyByteBuf updateAgain = new FriendlyByteBuf(Unpooled.buffer());
		UpdateCustomAbilityPacket.encode(updateDecoded, updateAgain);
		check(sameBytes(updateBuf, updateAgain), "update packet keeps access fields");
	}

	private static void checkBatchDecodeCap() {
		FriendlyByteBuf huge = new FriendlyByteBuf(Unpooled.buffer());
		huge.writeInt(Integer.MAX_VALUE);
		BatchApplyAbilityPacket decoded = BatchApplyAbilityPacket.decode(huge);
		FriendlyByteBuf encoded = new FriendlyByteBuf(Unpooled.buffer());
		BatchApplyAbilityPacket.encode(decoded, encoded);
		check(encoded.readInt() == 0, "batch apply decode rejects oversized entry counts");

		FriendlyByteBuf negative = new FriendlyByteBuf(Unpooled.buffer());
		negative.writeInt(-3);
		BatchApplyAbilityPacket negativeDecoded = BatchApplyAbilityPacket.decode(negative);
		FriendlyByteBuf negativeEncoded = new FriendlyByteBuf(Unpooled.buffer());
		BatchApplyAbilityPacket.encode(negativeDecoded, negativeEncoded);
		check(negativeEncoded.readInt() == 0, "batch apply decode rejects negative entry counts");
	}

	private static void checkLangKeys() throws Exception {
		Set<String> english = langKeys(Path.of("src/main/resources/assets/bellamod/lang/en_us.json"));
		Set<String> polish = langKeys(Path.of("src/main/resources/assets/bellamod/lang/pl_pl.json"));
		check(english.equals(polish), "english and polish lang keys match");
		for (String key : REQUIRED_KEYS) {
			check(english.contains(key), "missing lang key " + key);
		}
	}

	private static AbilityTemplate template(String id, AbilityAccess access) {
		AbilityTemplate template = new AbilityTemplate();
		template.setId(id);
		template.setName(id);
		template.setAccess(access);
		return template;
	}

	private static Set<String> langKeys(Path path) throws Exception {
		String text = Files.readString(path, StandardCharsets.UTF_8);
		Set<String> keys = new LinkedHashSet<>();
		Matcher matcher = LANG_KEY.matcher(text);
		while (matcher.find()) {
			keys.add(matcher.group(1));
		}
		return keys;
	}

	private static boolean sameBytes(FriendlyByteBuf first, FriendlyByteBuf second) {
		first.readerIndex(0);
		second.readerIndex(0);
		if (first.readableBytes() != second.readableBytes()) {
			return false;
		}
		byte[] a = new byte[first.readableBytes()];
		byte[] b = new byte[second.readableBytes()];
		first.readBytes(a);
		second.readBytes(b);
		return java.util.Arrays.equals(a, b);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
