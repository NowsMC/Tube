package space.nows.tube.api.entity.mob;

public interface Villager extends Merchant {

    VillagerProfession profession();

    void setProfession(VillagerProfession profession);

    VillagerType villagerType();

    void setVillagerType(VillagerType type);
}
