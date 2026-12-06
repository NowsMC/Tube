package space.nows.tube.server.command.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import space.nows.tube.api.command.CommandFailure;

class BlockBoxTest {

    @Test
    void volumeWidensCoordinatesBeforeSubtracting() {
        BlockBox box = new BlockBox(Integer.MIN_VALUE, 0, 0, Integer.MAX_VALUE, 0, 0);

        assertEquals(4_294_967_296L, box.volume());
        assertThrows(CommandFailure.class, box::checkEditable);
    }

    @Test
    void rejectsVolumesThatOverflowLong() {
        BlockBox box = new BlockBox(
                Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);

        assertThrows(CommandFailure.class, box::checkEditable);
    }

    @Test
    void singleBlockAtIntegerMaxHasVolumeOne() {
        BlockBox box = new BlockBox(
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);

        assertEquals(1, box.volume());
    }
}
