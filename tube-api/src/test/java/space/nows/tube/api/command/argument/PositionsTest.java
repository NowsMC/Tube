package space.nows.tube.api.command.argument;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;
import space.nows.tube.api.command.CommandFailure;
import space.nows.tube.api.command.CommandInput;
import space.nows.tube.api.world.Location;
import space.nows.tube.api.world.World;

class PositionsTest {

    private static final World WORLD = (World) Proxy.newProxyInstance(
            World.class.getClassLoader(), new Class<?>[]{World.class}, (proxy, method, args) -> null);

    @Test
    void rejectsNonFiniteAndOutOfRangeCoordinates() {
        for (String coordinate : List.of("NaN", "Infinity", "-Infinity", "1e309", "30000001")) {
            assertThrows(CommandFailure.class, () -> read(coordinate, 0));
        }
    }

    @Test
    void rejectsRelativeCoordinatesThatOverflowTheWorldRange() {
        assertThrows(CommandFailure.class, () -> read("~1", 30_000_000));
    }

    private static Location read(String x, double originX) {
        return Positions.read(new CommandInput(List.of(x, "0", "0"), "teleport"),
                new Location(WORLD, originX, 0, 0));
    }
}
