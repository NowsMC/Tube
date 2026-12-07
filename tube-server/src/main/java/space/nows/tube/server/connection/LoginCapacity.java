package space.nows.tube.server.connection;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class LoginCapacity<T> {

    private final int maximum;
    private final Map<T, UUID> reservations = new IdentityHashMap<>();

    LoginCapacity(int maximum) {
        this.maximum = maximum;
    }

    synchronized boolean tryReserve(T connection, UUID playerId, Set<UUID> onlinePlayerIds) {
        if (reservations.containsKey(connection)) {
            return true;
        }
        Set<UUID> pending = new HashSet<>();
        reservations.values().stream()
                .filter(id -> !onlinePlayerIds.contains(id))
                .forEach(pending::add);
        if (onlinePlayerIds.size() + pending.size() >= maximum) {
            return false;
        }
        reservations.put(connection, playerId);
        return true;
    }

    synchronized void release(T connection) {
        reservations.remove(connection);
    }
}
