package space.nows.tube.server.connection;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.EventDispatcher;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPacketEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.client.common.ClientKeepAlivePacket;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

@EnvTest
class PacketRateLimiterTest {

    @Test
    void allowsUpToTheLimitWithinOneSecond() {
        AtomicLong clock = new AtomicLong();
        PacketRateLimiter limiter = new PacketRateLimiter(3, clock::get);
        UUID player = UUID.randomUUID();

        assertTrue(limiter.allow(player));
        assertTrue(limiter.allow(player));
        assertTrue(limiter.allow(player));
        assertFalse(limiter.allow(player));
    }

    @Test
    void startsANewWindowAfterOneSecond() {
        AtomicLong clock = new AtomicLong();
        PacketRateLimiter limiter = new PacketRateLimiter(1, clock::get);
        UUID player = UUID.randomUUID();

        assertTrue(limiter.allow(player));
        assertFalse(limiter.allow(player));
        clock.addAndGet(1_000_000_000L);
        assertTrue(limiter.allow(player));
    }

    @Test
    void doesNotAllowABurstAtTheSlidingWindowBoundary() {
        AtomicLong clock = new AtomicLong();
        PacketRateLimiter limiter = new PacketRateLimiter(2, clock::get);
        UUID player = UUID.randomUUID();

        assertTrue(limiter.allow(player));
        clock.set(900_000_000L);
        assertTrue(limiter.allow(player));
        clock.set(1_000_000_000L);
        assertTrue(limiter.allow(player));
        assertFalse(limiter.allow(player));
    }

    @Test
    void ignoresPacketsQueuedAfterDisconnect(Env env) {
        PacketRateLimiter limiter = new PacketRateLimiter(1, () -> 0);
        limiter.install(MinecraftServer.getGlobalEventHandler());
        Instance instance = env.createFlatInstance();
        Player player = env.createPlayer(instance, new Pos(0, 40, 0));
        UUID uuid = player.getUuid();
        ClientKeepAlivePacket packet = new ClientKeepAlivePacket(1);

        EventDispatcher.call(new PlayerPacketEvent(player, packet));
        EventDispatcher.call(new PlayerDisconnectEvent(player));
        player.getPlayerConnection().disconnect();
        EventDispatcher.call(new PlayerPacketEvent(player, packet));

        assertTrue(limiter.allow(uuid));
    }

    @Test
    void countsEachPlayerSeparately() {
        PacketRateLimiter limiter = new PacketRateLimiter(1, () -> 0);

        assertTrue(limiter.allow(UUID.randomUUID()));
        assertTrue(limiter.allow(UUID.randomUUID()));
    }
}
