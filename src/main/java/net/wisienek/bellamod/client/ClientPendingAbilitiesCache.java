package net.wisienek.bellamod.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Client-side cache for pending abilities list.
 */
public class ClientPendingAbilitiesCache {
    public record PendingAbility(UUID playerUUID, String playerName, UUID abilityId, String templateId, int level) {
    }

    private static List<PendingAbility> pendingAbilities = new ArrayList<>();

    public static void set(List<PendingAbility> list) {
        pendingAbilities = new ArrayList<>(list);
    }

    public static List<PendingAbility> get() {
        return Collections.unmodifiableList(pendingAbilities);
    }

    public static boolean isEmpty() {
        return pendingAbilities == null || pendingAbilities.isEmpty();
    }
}
