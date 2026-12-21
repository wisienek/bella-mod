package net.wisienek.bellamod.data;

public final class AbilityAccessRules {

	private AbilityAccessRules() {
	}

	public static int clampLevel(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	public static boolean alwaysRequiresApproval(AbilityAccess access, boolean whitelistNonEmpty, boolean whitelistMode) {
		if (access == AbilityAccess.REQUEST || access == AbilityAccess.WHITELIST || access == AbilityAccess.HIDDEN) {
			return true;
		}
		return access == AbilityAccess.OPEN && whitelistNonEmpty && whitelistMode;
	}

	public static boolean needsApproval(AbilityAccess access, boolean whitelistNonEmpty, boolean whitelistMode,
			int autoApproveUpTo, int level) {
		if (alwaysRequiresApproval(access, whitelistNonEmpty, whitelistMode)) {
			return true;
		}
		return level > autoApproveUpTo;
	}

	public static boolean isVisibleToPlayers(AbilityAccess access) {
		return access != AbilityAccess.HIDDEN;
	}

	public static boolean isAllowed(AbilityAccess access, boolean whitelistEmpty, boolean whitelistMode,
			boolean contains, boolean uuidPresent) {
		if (!isVisibleToPlayers(access)) {
			return false;
		}
		if (access == AbilityAccess.WHITELIST) {
			return uuidPresent && !whitelistEmpty && contains;
		}
		if (whitelistEmpty) {
			return true;
		}
		if (!uuidPresent) {
			return !whitelistMode;
		}
		return whitelistMode ? contains : !contains;
	}

	public static void main(String[] args) {
		assert !needsApproval(AbilityAccess.OPEN, false, true, 3, 3);
		assert needsApproval(AbilityAccess.OPEN, false, true, 3, 4);
		assert needsApproval(AbilityAccess.REQUEST, false, true, 5, 1);
		assert needsApproval(AbilityAccess.OPEN, true, true, 3, 1);
		assert !needsApproval(AbilityAccess.BLACKLIST, true, false, 3, 2);
		assert needsApproval(AbilityAccess.OPEN, false, true, 1, 2);
		assert !needsApproval(AbilityAccess.OPEN, false, true, 5, 5);
		assert !isVisibleToPlayers(AbilityAccess.HIDDEN);
		assert clampLevel(9, 1, 5) == 5;
		assert isAllowed(AbilityAccess.OPEN, true, true, false, true);
		assert !isAllowed(AbilityAccess.HIDDEN, true, true, false, true);
		assert !isAllowed(AbilityAccess.WHITELIST, true, true, false, true);
		assert isAllowed(AbilityAccess.WHITELIST, false, true, true, true);
		assert !isAllowed(AbilityAccess.WHITELIST, false, true, false, true);
		assert isAllowed(AbilityAccess.BLACKLIST, false, false, false, true);
		assert !isAllowed(AbilityAccess.BLACKLIST, false, false, true, true);
		assert isAllowed(AbilityAccess.OPEN, false, true, true, true);
		assert !isAllowed(AbilityAccess.OPEN, false, true, false, true);
		System.out.println("AbilityAccessRules ok");
	}
}
