package space.nows.tube.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

class LoginGuardTest {

    private static final InetAddress ADDRESS = InetAddress.getLoopbackAddress();

    @Test
    void anAddressIsLockedAfterThreeFailuresForOneMinute() {
        AtomicLong now = new AtomicLong();
        LoginGuard guard = new LoginGuard(now::get);

        assertEquals(LoginGuard.LoginResult.FAILURE, guard.login(ADDRESS, false));
        assertEquals(LoginGuard.LoginResult.FAILURE, guard.login(ADDRESS, false));
        assertFalse(guard.locked(ADDRESS));
        assertEquals(LoginGuard.LoginResult.FAILURE, guard.login(ADDRESS, false));
        assertTrue(guard.locked(ADDRESS));

        now.set(59_999);
        assertTrue(guard.locked(ADDRESS));
        now.set(60_000);
        assertFalse(guard.locked(ADDRESS));
    }

    @Test
    void aSuccessfulLoginClearsEarlierFailures() {
        LoginGuard guard = new LoginGuard(() -> 0);

        guard.login(ADDRESS, false);
        guard.login(ADDRESS, false);
        assertEquals(LoginGuard.LoginResult.SUCCESS, guard.login(ADDRESS, true));
        guard.login(ADDRESS, false);

        assertFalse(guard.locked(ADDRESS));
    }

    @Test
    void failuresOlderThanAMinuteAreForgotten() throws Exception {
        AtomicLong now = new AtomicLong();
        LoginGuard guard = new LoginGuard(now::get);

        guard.login(ADDRESS, false);
        guard.login(ADDRESS, false);
        now.set(60_000);
        guard.login(ADDRESS, false);
        assertFalse(guard.locked(ADDRESS));

        for (int i = 0; i < 10_000; i++) {
            guard.login(InetAddress.getByAddress(new byte[] {10, 0, (byte) (i >> 8), (byte) i}), false);
        }
        now.set(200_000);
        guard.login(InetAddress.getByAddress(new byte[] {10, 1, 0, 0}), false);
        assertEquals(1, guard.tracked());
    }

    @Test
    void ipv6AddressesInOneNetworkShareTheirLock() throws Exception {
        LoginGuard guard = new LoginGuard(() -> 0);
        InetAddress first = InetAddress.getByName("2001:db8:1:2::1");
        InetAddress sameNetwork = InetAddress.getByName("2001:db8:1:2:ffff::9");
        InetAddress otherNetwork = InetAddress.getByName("2001:db8:1:3::1");

        guard.login(first, false);
        guard.login(sameNetwork, false);
        guard.login(InetAddress.getByName("2001:db8:1:2:abcd::1"), false);

        assertTrue(guard.locked(first));
        assertTrue(guard.locked(sameNetwork));
        assertFalse(guard.locked(otherNetwork));
    }

    @Test
    void concurrentFailuresCannotExceedTheLimit() throws Exception {
        int attempts = 16;
        LoginGuard guard = new LoginGuard(() -> 0);
        CountDownLatch ready = new CountDownLatch(attempts);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(attempts);
        try {
            List<Future<LoginGuard.LoginResult>> results = new ArrayList<>();
            for (int i = 0; i < attempts; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    assertTrue(start.await(5, TimeUnit.SECONDS));
                    return guard.login(ADDRESS, false);
                }));
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            int failures = 0;
            int locked = 0;
            for (Future<LoginGuard.LoginResult> result : results) {
                switch (result.get(5, TimeUnit.SECONDS)) {
                    case FAILURE -> failures++;
                    case LOCKED -> locked++;
                    case SUCCESS -> throw new AssertionError("Failed login succeeded");
                }
            }
            assertEquals(3, failures);
            assertEquals(attempts - 3, locked);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
