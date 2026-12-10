package space.nows.tube.server.mob.kind.villager;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.EntityPose;
import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.entity.metadata.villager.VillagerMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import space.nows.tube.api.entity.mob.brain.Behavior;
import space.nows.tube.api.entity.mob.brain.Control;
import space.nows.tube.server.mob.Creature;

import java.util.Map;

final class VillagerRoutine extends Behavior {

    private static final int SEARCH_RADIUS = 12;
    private static final int SEARCH_HEIGHT = 4;
    private static final int SEARCH_RETRY_TICKS = 200;
    private static final int PATH_RETRY_TICKS = 40;
    private static final double ARRIVAL_DISTANCE_SQUARED = 2.25;
    private static final Map<String, VillagerProfession> WORKSTATIONS = Map.ofEntries(
            Map.entry("blast_furnace", VillagerProfession.ARMORER),
            Map.entry("smoker", VillagerProfession.BUTCHER),
            Map.entry("cartography_table", VillagerProfession.CARTOGRAPHER),
            Map.entry("brewing_stand", VillagerProfession.CLERIC),
            Map.entry("composter", VillagerProfession.FARMER),
            Map.entry("barrel", VillagerProfession.FISHERMAN),
            Map.entry("fletching_table", VillagerProfession.FLETCHER),
            Map.entry("loom", VillagerProfession.SHEPHERD),
            Map.entry("cauldron", VillagerProfession.LEATHERWORKER),
            Map.entry("lectern", VillagerProfession.LIBRARIAN),
            Map.entry("stonecutter", VillagerProfession.MASON),
            Map.entry("smithing_table", VillagerProfession.TOOLSMITH),
            Map.entry("grindstone", VillagerProfession.WEAPONSMITH));

    private final Creature creature;
    private Schedule schedule;
    private Point site;
    private long nextSearchAt;
    private long nextPathAt;

    VillagerRoutine(Creature creature) {
        super(Control.MOVE);
        this.creature = creature;
    }

    @Override
    public boolean canStart() {
        Instance instance = creature.getInstance();
        if (instance == null) {
            return false;
        }
        Schedule current = schedule(instance.getTime());
        if (current != schedule) {
            schedule = current;
            site = null;
            nextSearchAt = 0;
        }
        if (!current.needsSite()) {
            return false;
        }
        if (site != null && isSite(instance, site, current)) {
            return true;
        }
        site = null;
        if (creature.getAliveTicks() < nextSearchAt) {
            return false;
        }
        site = findSite(instance, current);
        nextSearchAt = creature.getAliveTicks() + SEARCH_RETRY_TICKS;
        VillagerMeta meta = villagerMeta();
        if (site != null && current == Schedule.WORK && meta != null && profession() == VillagerProfession.NONE) {
            VillagerProfession claimed = WORKSTATIONS.get(instance.getBlock(site).key().value());
            meta.setVillagerData(meta.getVillagerData().withProfession(claimed));
        }
        return site != null;
    }

    @Override
    public boolean canContinue() {
        Instance instance = creature.getInstance();
        return instance != null && schedule == schedule(instance.getTime()) && site != null
                && isSite(instance, site, schedule);
    }

    @Override
    public void start() {
        nextPathAt = creature.getAliveTicks();
        routeToSite();
    }

    @Override
    public void stop() {
        creature.navigation().stop();
        setPose(EntityPose.STANDING);
    }

    @Override
    public void tick() {
        Instance instance = creature.getInstance();
        if (instance == null) {
            return;
        }
        if (atSite()) {
            creature.navigation().stop();
            if (schedule == Schedule.WORK) {
                long time = instance.getTime();
                creature.merchantData().restock(Math.floorDiv(time, 24000L), time);
            }
            setPose(schedule == Schedule.SLEEP ? EntityPose.SLEEPING : EntityPose.STANDING);
            return;
        }
        setPose(EntityPose.STANDING);
        if (creature.navigation().isDone() && creature.getAliveTicks() >= nextPathAt) {
            routeToSite();
        }
    }

    private void routeToSite() {
        Point target = new Vec(site.blockX() + 0.5, site.blockY() + 1, site.blockZ() + 0.5);
        creature.navigation().moveTo(target, 0.5);
        nextPathAt = creature.getAliveTicks() + PATH_RETRY_TICKS;
    }

    private boolean atSite() {
        Point target = new Vec(site.blockX() + 0.5, site.blockY() + 1, site.blockZ() + 0.5);
        return creature.getPosition().distanceSquared(target) <= ARRIVAL_DISTANCE_SQUARED;
    }

    private void setPose(EntityPose pose) {
        creature.getEntityMeta().setPose(pose);
    }

    private Point findSite(Instance instance, Schedule current) {
        Point origin = creature.getPosition();
        Point best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int y = origin.blockY() - SEARCH_HEIGHT; y <= origin.blockY() + SEARCH_HEIGHT; y++) {
            if (y < instance.getCachedDimensionType().minY() || y >= instance.getCachedDimensionType().maxY()) {
                continue;
            }
            for (int x = origin.blockX() - SEARCH_RADIUS; x <= origin.blockX() + SEARCH_RADIUS; x++) {
                for (int z = origin.blockZ() - SEARCH_RADIUS; z <= origin.blockZ() + SEARCH_RADIUS; z++) {
                    if (!instance.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }
                    Point candidate = new Vec(x, y, z);
                    if (!isSite(instance, candidate, current)) {
                        continue;
                    }
                    double distance = origin.distanceSquared(candidate);
                    if (distance < bestDistance) {
                        best = candidate;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    private boolean isSite(Instance instance, Point at, Schedule current) {
        String block = instance.getBlock(at).key().value();
        return switch (current) {
            case SLEEP, HOME -> block.endsWith("_bed");
            case MEET -> block.equals("bell");
            case WORK -> isWorkstation(block);
            case IDLE -> false;
        };
    }

    private boolean isWorkstation(String block) {
        VillagerProfession profession = profession();
        if (profession == VillagerProfession.NONE) {
            return WORKSTATIONS.containsKey(block);
        }
        return WORKSTATIONS.get(block) == profession;
    }

    private VillagerProfession profession() {
        VillagerMeta meta = villagerMeta();
        return meta == null ? VillagerProfession.NONE : meta.getVillagerData().profession();
    }

    private VillagerMeta villagerMeta() {
        return creature.getEntityMeta() instanceof VillagerMeta meta ? meta : null;
    }

    private static Schedule schedule(long time) {
        long dayTime = Math.floorMod(time, 24000L);
        if (dayTime < 2000 || dayTime >= 23000) {
            return Schedule.IDLE;
        }
        if (dayTime < 9000) {
            return Schedule.WORK;
        }
        if (dayTime < 11000) {
            return Schedule.MEET;
        }
        if (dayTime < 12000) {
            return Schedule.HOME;
        }
        return Schedule.SLEEP;
    }

    private enum Schedule {
        IDLE,
        WORK,
        MEET,
        HOME,
        SLEEP;

        private boolean needsSite() {
            return this != IDLE;
        }
    }
}
