package space.nows.tube.server.mob.kind.monster.skeleton;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.potion.Potion;
import space.nows.tube.server.gameplay.Archery;
import space.nows.tube.server.gameplay.SweptArrow;
import space.nows.tube.server.mob.Creature;
import space.nows.tube.server.mob.brain.combat.Volley;
import space.nows.tube.server.world.effect.SoundPlayer;

public final class SkeletonVolley implements Volley {

    private static final double ARROW_SPEED = 1.6;
    private static final double LIFT_PER_REACH = 0.2;
    private static final int BASE_INACCURACY = 14;
    private static final int INACCURACY_PER_DIFFICULTY = 4;

    private final Potion effect;

    public SkeletonVolley(Potion effect) {
        this.effect = effect;
    }

    @Override
    public void fire(Creature shooter, LivingEntity target, float power) {
        int difficulty = MinecraftServer.getDifficulty().ordinal();
        Pos from = shooter.getPosition().add(0, shooter.getEyeHeight() - 0.1, 0);
        Pos aim = target.getPosition().add(0, target.getBoundingBox().height() / 3.0, 0);
        SweptArrow arrow = new SweptArrow(shooter);
        int damageRoll = shooter.random().nextInt(damageRollCount(difficulty));
        arrow.setTag(Archery.ARROW_DAMAGE, damage(difficulty, damageRoll));
        if (effect != null) {
            arrow.setTag(Archery.ARROW_EFFECT, effect);
        }
        double inaccuracy = BASE_INACCURACY - difficulty * INACCURACY_PER_DIFFICULTY;
        double reach = Math.hypot(aim.x() - from.x(), aim.z() - from.z());
        arrow.launch(shooter.getInstance(), from, new Vec(aim.x() - from.x(), aim.y() - from.y() + reach * LIFT_PER_REACH, aim.z() - from.z()), ARROW_SPEED, inaccuracy);
        float pitch = 1f / (shooter.random().nextFloat() * 0.4f + 0.8f);
        SoundPlayer.play(shooter, "minecraft:entity.skeleton.shoot", Sound.Source.HOSTILE, 1f, pitch);
    }

    static double damage(int difficulty, int roll) {
        return (minimumDamageHalfHearts(difficulty) + roll) / 2.0;
    }

    private static int damageRollCount(int difficulty) {
        return maximumDamageHalfHearts(difficulty) - minimumDamageHalfHearts(difficulty) + 1;
    }

    private static int minimumDamageHalfHearts(int difficulty) {
        return switch (difficulty) {
            case 2 -> 6;
            case 3 -> 8;
            default -> 4;
        };
    }

    private static int maximumDamageHalfHearts(int difficulty) {
        return switch (difficulty) {
            case 2 -> 11;
            case 3 -> 16;
            default -> 8;
        };
    }
}
