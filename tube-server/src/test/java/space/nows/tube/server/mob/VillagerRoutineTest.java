package space.nows.tube.server.mob;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityPose;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.entity.metadata.villager.VillagerMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;

@EnvTest
class VillagerRoutineTest {

    private Instance instance(Env env, long time) {
        Instance instance = env.createFlatInstance();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                instance.loadChunk(x, z).join();
            }
        }
        instance.setTime(time);
        return instance;
    }

    private Creature spawn(Instance instance, Pos at) {
        Creature villager = new Creature(CreatureKinds.of(EntityType.VILLAGER).orElseThrow());
        CreatureKinds.spawn(villager, instance, at).join();
        return villager;
    }

    @Test
    void unemployedVillagerClaimsNearbyWorkstationAndGoesToWork(Env env) {
        Instance instance = instance(env, 5000);
        instance.setBlock(5, 40, 0, Block.fromKey("minecraft:composter"));
        Creature villager = spawn(instance, new Pos(0, 40, 0));

        for (int i = 0; i < 300; i++) {
            env.tick();
        }

        VillagerMeta meta = (VillagerMeta) villager.getEntityMeta();
        assertEquals(VillagerProfession.FARMER, meta.getVillagerData().profession());
        assertTrue(villager.getPosition().distance(new Pos(5.5, 41, 0.5)) < 3,
                () -> "villager did not work at its composter: " + villager.getPosition());
    }

    @Test
    void villagerSeeksBedAndSleepsAtNight(Env env) {
        Instance instance = instance(env, 13000);
        instance.setBlock(5, 40, 0, Block.fromKey("minecraft:red_bed"));
        Creature villager = spawn(instance, new Pos(0, 40, 0));

        for (int i = 0; i < 400 && villager.getEntityMeta().getPose() != EntityPose.SLEEPING; i++) {
            env.tick();
        }

        assertEquals(EntityPose.SLEEPING, villager.getEntityMeta().getPose());
        assertTrue(villager.getPosition().distance(new Pos(5.5, 41, 0.5)) < 3,
                () -> "villager did not return to its bed: " + villager.getPosition());
    }

    @Test
    void villagersGatherAtNearbyBell(Env env) {
        Instance instance = instance(env, 9500);
        instance.setBlock(5, 40, 0, Block.fromKey("minecraft:bell"));
        Creature villager = spawn(instance, new Pos(0, 40, 0));

        for (int i = 0; i < 300; i++) {
            env.tick();
        }

        assertTrue(villager.getPosition().distance(new Pos(5.5, 41, 0.5)) < 3,
                () -> "villager did not gather at the bell: " + villager.getPosition());
    }
}
