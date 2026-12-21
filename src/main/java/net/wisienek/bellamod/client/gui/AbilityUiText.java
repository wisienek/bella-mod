package net.wisienek.bellamod.client.gui;

import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.data.AbilityAccess;
import net.wisienek.bellamod.data.AbilityTemplate;

import java.util.ArrayList;
import java.util.List;

public final class AbilityUiText {

	private AbilityUiText() {
	}

	public static Component accessLabel(AbilityAccess access) {
		AbilityAccess value = access != null ? access : AbilityAccess.OPEN;
		if (value == AbilityAccess.REQUEST) {
			return Component.translatable("bellamod.ability.access.mode.request");
		}
		return Component.translatable("bellamod.ability.access." + value.toJson());
	}

	public static List<Component> ruleLines(AbilityTemplate template) {
		List<Component> lines = new ArrayList<>();
		if (template == null) {
			return lines;
		}
		lines.add(Component.translatable("bellamod.ability.rules.access", accessLabel(template.getAccess())));
		lines.add(Component.translatable("bellamod.ability.rules.max_level", template.getMaxLevel()));
		if (template.getCreationMaxLevel() <= 0) {
			lines.add(Component.translatable("bellamod.ability.rules.creation_unavailable"));
		} else {
			lines.add(Component.translatable("bellamod.ability.rules.creation_max", template.getCreationMaxLevel()));
		}
		if (template.alwaysRequiresApproval()) {
			lines.add(Component.translatable("bellamod.ability.access.request"));
		} else {
			lines.add(Component.translatable("bellamod.ability.rules.auto_up_to", template.getAutoApproveUpTo()));
		}
		int listed = template.getWhitelist().size();
		if (listed > 0) {
			String key = template.isWhitelistMode()
					? "bellamod.ability.rules.whitelist_count"
					: "bellamod.ability.rules.blacklist_count";
			lines.add(Component.translatable(key, listed));
		}
		return lines;
	}
}
