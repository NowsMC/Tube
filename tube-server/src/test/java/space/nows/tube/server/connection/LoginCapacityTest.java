package space.nows.tube.server.connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class LoginCapacityTest {

    @Test
    void concurrentLoginsCannotClaimTheSameLastSlot() throws Exception {
        var capacity = new LoginCapacity<Object>(1);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> reserveWhenReleased(capacity, ready, start, new Object(), firstId));
            Future<Boolean> second = executor.submit(() -> reserveWhenReleased(capacity, ready, start, new Object(), secondId));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            assertEquals(1, (first.get(5, TimeUnit.SECONDS) ? 1 : 0) + (second.get(5, TimeUnit.SECONDS) ? 1 : 0));
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void onlinePlayersAreNotCountedAgainAsPendingReservations() {
        var capacity = new LoginCapacity<Object>(2);
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();

        assertTrue(capacity.tryReserve(new Object(), firstId, Set.of()));
        assertTrue(capacity.tryReserve(new Object(), secondId, Set.of(firstId)));
        assertFalse(capacity.tryReserve(new Object(), UUID.randomUUID(), Set.of(firstId)));
    }

    @Test
    void disconnectReleasesTheReservedSlot() {
        var capacity = new LoginCapacity<Object>(1);
        var first = new Object();

        assertTrue(capacity.tryReserve(first, UUID.randomUUID(), Set.of()));
        capacity.release(first);

        assertTrue(capacity.tryReserve(new Object(), UUID.randomUUID(), Set.of()));
    }

    private static boolean reserveWhenReleased(LoginCapacity<Object> capacity, CountDownLatch ready, CountDownLatch start, Object connection, UUID playerId) throws InterruptedException {
        ready.countDown();
        return start.await(5, TimeUnit.SECONDS) && capacity.tryReserve(connection, playerId, Set.of());
    }
}
