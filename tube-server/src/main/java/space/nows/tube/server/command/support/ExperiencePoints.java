package space.nows.tube.server.command.support;

import space.nows.tube.api.entity.player.Player;

public final class ExperiencePoints {

    private static final int MAX_LEVEL_WITH_INT_TOTAL = 21_864;

    private ExperiencePoints() {
    }

    public static int toNextLevel(int level) {
        if (level >= 30) {
            return 9 * level - 158;
        }
        if (level >= 15) {
            return 5 * level - 38;
        }
        return 2 * level + 7;
    }

    public static int total(Player player) {
        int level = player.level();
        if (level >= MAX_LEVEL_WITH_INT_TOTAL) {
            return Integer.MAX_VALUE;
        }
        long points = totalAtLevel(level) + Math.round(player.experienceProgress() * toNextLevel(level));
        return (int) Math.min(points, Integer.MAX_VALUE);
    }

    public static void setTotal(Player player, int points) {
        int remaining = Math.max(0, points);
        int level = 0;
        while (remaining >= toNextLevel(level)) {
            remaining -= toNextLevel(level);
            level++;
        }
        player.setLevel(level);
        player.setExperienceProgress((float) remaining / toNextLevel(level));
    }

    private static long totalAtLevel(int level) {
        if (level < 15) {
            return (long) level * (level + 6L);
        }
        if (level < 30) {
            long levels = level - 15L;
            return 315 + 5L * (level + 14L) * levels / 2 - 38L * levels;
        }
        long levels = level - 30L;
        return 1395 + 9L * (level + 29L) * levels / 2 - 158L * levels;
    }
}
