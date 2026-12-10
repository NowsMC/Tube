package space.nows.tube.api.entity.mob;

import java.util.Arrays;
import java.util.Optional;

public enum VillagerType {
    DESERT("desert"),
    JUNGLE("jungle"),
    PLAINS("plains"),
    SAVANNA("savanna"),
    SNOW("snow"),
    SWAMP("swamp"),
    TAIGA("taiga");

    private final String key;

    VillagerType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Optional<VillagerType> fromKey(String key) {
        String normalized = key.startsWith("minecraft:") ? key.substring("minecraft:".length()) : key;
        return Arrays.stream(values()).filter(type -> type.key.equals(normalized)).findFirst();
    }
}
