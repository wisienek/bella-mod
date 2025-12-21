package net.wisienek.bellamod.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Simple client-side cache for known players list (used in custom ability
 * picker).
 */
public class ClientKnownPlayersCache {
    public record KnownPlayer(UUID uuid, String name, boolean online) {
    }

    private static List<KnownPlayer> players = new ArrayList<>();

    public static void set(List<KnownPlayer> list) {
        players = new ArrayList<>(list);
    }

    public static List<KnownPlayer> get() {
        return Collections.unmodifiableList(players);
    }

    public static boolean isEmpty() {
        return players == null || players.isEmpty();
    }
}
