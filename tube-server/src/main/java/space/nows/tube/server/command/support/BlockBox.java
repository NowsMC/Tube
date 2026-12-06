package space.nows.tube.server.command.support;

import space.nows.tube.api.command.CommandFailure;
import space.nows.tube.api.command.argument.Positions;

public record BlockBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

    public static final int EDIT_LIMIT = 32768;

    public static BlockBox between(Positions.BlockPosition a, Positions.BlockPosition b) {
        return new BlockBox(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.min(a.z(), b.z()),
                Math.max(a.x(), b.x()), Math.max(a.y(), b.y()), Math.max(a.z(), b.z()));
    }

    public long volume() {
        return Math.multiplyExact(
                Math.multiplyExact(size(minX, maxX), size(minY, maxY)),
                size(minZ, maxZ));
    }

    public void checkEditable() {
        long volume;
        try {
            volume = volume();
        } catch (ArithmeticException exception) {
            throw new CommandFailure("Too many blocks in the specified area (maximum " + EDIT_LIMIT + ")");
        }
        if (volume > EDIT_LIMIT) {
            throw new CommandFailure("Too many blocks in the specified area (maximum " + EDIT_LIMIT + ", specified " + volume + ")");
        }
    }

    private static long size(int min, int max) {
        return (long) max - min + 1;
    }

    public boolean onEdge(int x, int y, int z) {
        return x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ;
    }
}
