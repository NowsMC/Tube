package space.nows.tube.server.connection;

import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPacketEvent;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class PacketRateLimiter {

    private static final long WINDOW_NANOS = 1_000_000_000L;

    private final int packetsPerSecond;
    private final LongSupplier clock;
    private final Map<UUID, Window> windows = new ConcurrentHashMap<>();

    public PacketRateLimiter(int packetsPerSecond, LongSupplier clock) {
        this.packetsPerSecond = packetsPerSecond;
        this.clock = clock;
    }

    public void install(GlobalEventHandler handler) {
        if (packetsPerSecond <= 0) {
            return;
        }
        handler.addListener(PlayerPacketEvent.class, event -> {
            Player player = event.getPlayer();
            synchronized (player) {
                if (!player.isOnline()) {
                    return;
                }
                if (!allow(player.getUuid())) {
                    event.setCancelled(true);
                    player.kick(Component.text("Kicked for exceeding packet rate limit"));
                }
            }
        });
        handler.addListener(PlayerDisconnectEvent.class, event -> {
            synchronized (event.getPlayer()) {
                windows.remove(event.getPlayer().getUuid());
            }
        });
    }

    public boolean allow(UUID player) {
        long now = clock.getAsLong();
        Window window = windows.computeIfAbsent(player, ignored -> new Window());
        synchronized (window) {
            while (!window.timestamps.isEmpty() && now - window.timestamps.peekFirst() >= WINDOW_NANOS) {
                window.timestamps.removeFirst();
            }
            if (window.timestamps.size() >= packetsPerSecond) {
                return false;
            }
            window.timestamps.addLast(now);
            return true;
        }
    }

    private static final class Window {

        private final ArrayDeque<Long> timestamps = new ArrayDeque<>();
    }
}
