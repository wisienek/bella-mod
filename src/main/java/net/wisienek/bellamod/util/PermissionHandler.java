package net.wisienek.bellamod.util;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.wisienek.bellamod.BellaMod;

/**
 * Permission handler with LuckPerms integration
 * Falls back to OP level if LuckPerms is not available
 */
public class PermissionHandler {

	// Permission nodes
	public static final String ADMIN_PERMISSION = "bellamod.admin";
	public static final String VIEW_OWN_STATS = "bellamod.stats.own";
	public static final String VIEW_ALL_STATS = "bellamod.stats.all";
	public static final String EDIT_OWN_PROFILE = "bellamod.edit.own";
	public static final String EDIT_ALL_PROFILES = "bellamod.edit.all";
	public static final String APPROVE_ABILITIES = "bellamod.abilities.approve";
	public static final String MANAGE_TEMPLATES = "bellamod.templates.manage";
	public static final String OPEN_ADMIN_PANEL = "bellamod.admin.panel";

	private static boolean luckPermsAvailable = false;
	private static LuckPerms luckPermsApi = null;

	/**
	 * Initialize and check for LuckPerms
	 */
	public static void initialize() {
		if (!ModList.get().isLoaded("luckperms")) {
			BellaMod.LOGGER.info("LuckPerms not present, using OP permissions");
			return;
		}

		try {
			Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
			Object api = providerClass.getMethod("get").invoke(null);
			luckPermsApi = (LuckPerms) api;
			luckPermsAvailable = true;

			BellaMod.LOGGER.info("LuckPerms detected and loaded");
		} catch (Exception e) {
			BellaMod.LOGGER.warn("LuckPerms detected but failed to initialize", e);
			luckPermsAvailable = false;
		}
	}

	/**
	 * Check if player has admin permission
	 */
	public static boolean isAdmin(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, ADMIN_PERMISSION);
		}
		return player.hasPermissions(3); // OP level 3+
	}

	/**
	 * Check if player can view their own stats
	 */
	public static boolean canViewOwnStats(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, VIEW_OWN_STATS) || isAdmin(player);
		}
		return true; // Everyone can view their own stats
	}

	/**
	 * Check if player can view all stats (admin feature)
	 */
	public static boolean canViewAllStats(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, VIEW_ALL_STATS) || isAdmin(player);
		}
		return player.hasPermissions(2);
	}

	/**
	 * Check if player can edit their own profile
	 */
	public static boolean canEditOwnProfile(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, EDIT_OWN_PROFILE) || isAdmin(player);
		}
		return true; // Everyone can edit their own
	}

	/**
	 * Check if player can edit all profiles
	 */
	public static boolean canEditAllProfiles(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, EDIT_ALL_PROFILES) || isAdmin(player);
		}
		return player.hasPermissions(3);
	}

	/**
	 * Check if player can approve/reject abilities
	 */
	public static boolean canApproveAbilities(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, APPROVE_ABILITIES) || isAdmin(player);
		}
		return player.hasPermissions(2);
	}

	/**
	 * Check if player can manage ability templates
	 */
	public static boolean canManageTemplates(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, MANAGE_TEMPLATES) || isAdmin(player);
		}
		return player.hasPermissions(3);
	}

	/**
	 * Check if player can open admin panel
	 */
	public static boolean canOpenAdminPanel(ServerPlayer player) {
		if (luckPermsAvailable) {
			return hasPermission(player, OPEN_ADMIN_PANEL) || canEditAllProfiles(player);
		}
		return player.hasPermissions(2);
	}

	/**
	 * Generic permission check using LuckPerms API
	 */
	private static boolean hasPermission(ServerPlayer player, String permission) {
		if (!luckPermsAvailable || luckPermsApi == null) {
			return false;
		}

		try {
			User user = luckPermsApi.getUserManager().getUser(player.getUUID());
			if (user == null) {
				BellaMod.LOGGER.warn("Could not find LuckPerms user for UUID: {}", player.getUUID());
				return player.hasPermissions(2); // Fallback to OP
			}

			QueryOptions queryOptions = luckPermsApi.getContextManager()
					.getQueryOptions(user)
					.orElse(luckPermsApi.getContextManager().getStaticQueryOptions());

			return user.getCachedData().getPermissionData(queryOptions).checkPermission(permission).asBoolean();

		} catch (Exception e) {
			BellaMod.LOGGER.error("Error checking permission {} for player {}", permission,
					player.getName().getString(), e);
			return player.hasPermissions(2); // Fallback to OP on error
		}
	}

	/**
	 * Check if player can view another player's stats
	 */
	public static boolean canViewPlayerStats(ServerPlayer viewer, ServerPlayer target) {
		if (viewer.getUUID().equals(target.getUUID())) {
			return canViewOwnStats(viewer);
		}

		return canViewAllStats(viewer);
	}

	/**
	 * Check if player can edit another player's profile
	 */
	public static boolean canEditPlayerProfile(ServerPlayer editor, ServerPlayer target) {
		// Can always edit own profile
		if (editor.getUUID().equals(target.getUUID())) {
			return canEditOwnProfile(editor);
		}

		// Otherwise need admin permission
		return canEditAllProfiles(editor);
	}

	/**
	 * Get LuckPerms API instance (for advanced usage)
	 */
	public static LuckPerms getLuckPermsApi() {
		return luckPermsApi;
	}

	/**
	 * Check if LuckPerms is available
	 */
	public static boolean isLuckPermsAvailable() {
		return luckPermsAvailable;
	}
}