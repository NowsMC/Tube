package space.nows.tube.server.entity;

import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.entity.metadata.villager.VillagerMeta;
import space.nows.tube.api.entity.mob.Villager;
import space.nows.tube.api.entity.mob.VillagerType;
import space.nows.tube.server.mob.Creature;
import space.nows.tube.server.world.WorldService;

public final class MinestomVillager extends MinestomMerchant implements Villager {

    public MinestomVillager(Creature creature, WorldService worlds) {
        super(creature, worlds);
    }

    @Override
    public space.nows.tube.api.entity.mob.VillagerProfession profession() {
        String key = villagerData().profession().key().value();
        return space.nows.tube.api.entity.mob.VillagerProfession.fromKey(key)
                .orElseThrow(() -> new IllegalStateException("Unsupported villager profession: " + key));
    }

    @Override
    public void setProfession(space.nows.tube.api.entity.mob.VillagerProfession profession) {
        java.util.Objects.requireNonNull(profession, "profession");
        boolean changed = profession() != profession;
        VillagerProfession value = VillagerProfession.fromKey("minecraft:" + profession.key());
        if (value == null) {
            throw new IllegalArgumentException("Unknown villager profession: " + profession.key());
        }
        villagerData(villagerData().withProfession(value));
        if (changed) {
            creature.merchantData().resetGeneratedOffers();
        }
        worlds.merchantTrades().refresh(creature);
    }

    @Override
    public VillagerType villagerType() {
        String key = villagerData().type().key().value();
        return VillagerType.fromKey(key)
                .orElseThrow(() -> new IllegalStateException("Unsupported villager type: " + key));
    }

    @Override
    public void setVillagerType(VillagerType type) {
        java.util.Objects.requireNonNull(type, "type");
        net.minestom.server.entity.VillagerType value = java.util.Arrays.stream(net.minestom.server.entity.VillagerType.values())
                .filter(candidate -> candidate.name().equalsIgnoreCase(type.key()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown villager type: " + type.key()));
        villagerData(villagerData().withType(value));
    }

    @Override
    public void setLevel(int level) {
        super.setLevel(level);
        villagerData(villagerData().withLevel(level(level)));
        worlds.merchantTrades().refresh(creature);
    }

    @Override
    public void setExperience(int experience) {
        super.setExperience(experience);
        villagerData(villagerData().withLevel(level(level())));
    }

    private static VillagerMeta.Level level(int level) {
        return switch (level) {
            case 1 -> VillagerMeta.Level.NOVICE;
            case 2 -> VillagerMeta.Level.APPRENTICE;
            case 3 -> VillagerMeta.Level.JOURNEYMAN;
            case 4 -> VillagerMeta.Level.EXPERT;
            case 5 -> VillagerMeta.Level.MASTER;
            default -> throw new IllegalArgumentException("Villager level must be between one and five");
        };
    }

    private VillagerMeta.VillagerData villagerData() {
        return ((VillagerMeta) creature.getEntityMeta()).getVillagerData();
    }

    private void villagerData(VillagerMeta.VillagerData data) {
        ((VillagerMeta) creature.getEntityMeta()).setVillagerData(data);
    }
}
