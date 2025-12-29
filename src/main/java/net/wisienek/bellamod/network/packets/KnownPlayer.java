package net.wisienek.bellamod.network.packets;

import java.util.Objects;
import java.util.UUID;

public class KnownPlayer {
    private final UUID uuid;
    private final String name;
    private final boolean online;

    public KnownPlayer(UUID uuid, String name, boolean online) {
        this.uuid = uuid;
        this.name = name;
        this.online = online;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public boolean online() {
        return online;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        KnownPlayer that = (KnownPlayer) o;
        return online == that.online && Objects.equals(uuid, that.uuid) && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uuid, name, online);
    }

    @Override
    public String toString() {
        return "KnownPlayer{" +
                "uuid=" + uuid +
                ", name='" + name + '\'' +
                ", online=" + online +
                '}';
    }
}
