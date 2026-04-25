package net.wisienek.bellamod.util;

import net.bella.bridge.BridgeRegistry;
import net.minecraft.server.level.ServerPlayer;

/**
 * Permission handler. Priority: bridge plugin > OP level.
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
        } catch (Throwable ignored) {
            // bridge not yet registered — fall through
        }

        // 2. OP level fallback
        return opLevel == 0 || player.hasPermissions(opLevel);
    }

    public static boolean isBridgePermissionsAvailable() {
        try {
            BridgeRegistry.getPermissions();
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
