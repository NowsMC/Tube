package space.nows.tube.api.entity.mob;

import java.util.Arrays;
import java.util.Optional;

public enum VillagerProfession {
    NONE("none"),
    ARMORER("armorer"),
    BUTCHER("butcher"),
    CARTOGRAPHER("cartographer"),
    CLERIC("cleric"),
    FARMER("farmer"),
    FISHERMAN("fisherman"),
    FLETCHER("fletcher"),
    LEATHERWORKER("leatherworker"),
    LIBRARIAN("librarian"),
    MASON("mason"),
    NITWIT("nitwit"),
    SHEPHERD("shepherd"),
    TOOLSMITH("toolsmith"),
    WEAPONSMITH("weaponsmith");

    private final String key;

    VillagerProfession(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Optional<VillagerProfession> fromKey(String key) {
        String normalized = key.startsWith("minecraft:") ? key.substring("minecraft:".length()) : key;
        return Arrays.stream(values()).filter(profession -> profession.key.equals(normalized)).findFirst();
    }
}
