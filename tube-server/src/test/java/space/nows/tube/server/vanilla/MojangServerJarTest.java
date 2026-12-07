package space.nows.tube.server.vanilla;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MojangServerJarTest {

    @Test
    void requestsHaveFiniteTimeouts() {
        assertTrue(MojangServerJar.request("https://example.com").timeout().isPresent());
    }
}
