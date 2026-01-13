package net.wisienek.bellamod.network.packets;

import java.util.UUID;

public record KnownPlayer(UUID uuid, String name, boolean online) {
}
