package net.wisienek.bellamod.util;

import net.bella.bridge.BridgeRegistry;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.wisienek.bellamod.BellaMod;

/**
 * Permission handler. Priority: bridge plugin > LuckPerms > OP level.
 */
public class PermissionHandler {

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

    public static void initialize() {
        if (!ModList.get().isLoaded("luckperms")) {
            BellaMod.LOGGER.info("LuckPerms not present, will use bridge or OP permissions");
            return;
        }
        try {
            Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object api = providerClass.getMethod("get").invoke(null);
            luckPermsApi = (LuckPerms) api;
            luckPermsAvailable = true;
            BellaMod.LOGGER.info("LuckPerms loaded as permission fallback");
        } catch (Exception e) {
            BellaMod.LOGGER.warn("LuckPerms detected but failed to initialize", e);
        }
    }

    public static boolean isAdmin(ServerPlayer player) {
        return hasPermission(player, ADMIN_PERMISSION, 3);
    }

    public static boolean canViewOwnStats(ServerPlayer player) {
        return hasPermission(player, VIEW_OWN_STATS, 0) || isAdmin(player);
    }

    public static boolean canViewAllStats(ServerPlayer player) {
        return hasPermission(player, VIEW_ALL_STATS, 2) || isAdmin(player);
    }

    public static boolean canEditOwnProfile(ServerPlayer player) {
        return hasPermission(player, EDIT_OWN_PROFILE, 0) || isAdmin(player);
    }

    public static boolean canEditAllProfiles(ServerPlayer player) {
        return hasPermission(player, EDIT_ALL_PROFILES, 3) || isAdmin(player);
    }

    public static boolean canApproveAbilities(ServerPlayer player) {
        return hasPermission(player, APPROVE_ABILITIES, 2) || isAdmin(player);
    }

    public static boolean canManageTemplates(ServerPlayer player) {
        return hasPermission(player, MANAGE_TEMPLATES, 3) || isAdmin(player);
    }

    public static boolean canOpenAdminPanel(ServerPlayer player) {
        return hasPermission(player, OPEN_ADMIN_PANEL, 2) || canEditAllProfiles(player);
    }

    public static boolean canViewPlayerStats(ServerPlayer viewer, ServerPlayer target) {
        return viewer.getUUID().equals(target.getUUID()) ? canViewOwnStats(viewer) : canViewAllStats(viewer);
    }

    public static boolean canEditPlayerProfile(ServerPlayer editor, ServerPlayer target) {
        return editor.getUUID().equals(target.getUUID()) ? canEditOwnProfile(editor) : canEditAllProfiles(editor);
    }

    /**
     * @param opLevel OP level used as the final fallback (0 = everyone, 2 = op, 3 =
     *                admin op).
     *                Pass 0 when the fallback should allow all players.
     */
    private static boolean hasPermission(ServerPlayer player, String permission, int opLevel) {
        // 1. Bridge (plugin-side, highest fidelity)
        try {
            return BridgeRegistry.getPermissions().hasPermission(player.getUUID(), permission);
        } catch (IllegalStateException ignored) {
            // bridge not yet registered — fall through
        }

        // 2. LuckPerms (mod-side direct)
        if (luckPermsAvailable && luckPermsApi != null) {
            return hasPermissionViaLuckPerms(player, permission);
        }

        // 3. OP level fallback
        return opLevel == 0 || player.hasPermissions(opLevel);
    }

    private static boolean hasPermissionViaLuckPerms(ServerPlayer player, String permission) {
        try {
            User user = luckPermsApi.getUserManager().getUser(player.getUUID());
            if (user == null) {
                BellaMod.LOGGER.warn("LuckPerms: no user found for {}", player.getUUID());
                return player.hasPermissions(2);
            }
            QueryOptions opts = luckPermsApi.getContextManager()
                    .getQueryOptions(user)
                    .orElse(luckPermsApi.getContextManager().getStaticQueryOptions());
            return user.getCachedData().getPermissionData(opts).checkPermission(permission).asBoolean();
        } catch (Exception e) {
            BellaMod.LOGGER.error("LuckPerms permission check failed for {}: {}", permission, e.getMessage());
            return player.hasPermissions(2);
        }
    }

    public static boolean isLuckPermsAvailable() {
        return luckPermsAvailable;
    }

    public static boolean isBridgePermissionsAvailable() {
        try {
            BridgeRegistry.getPermissions();
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
