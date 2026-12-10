package space.nows.tube.server.mob.kind.monster.skeleton;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SkeletonVolleyTest {

    @Test
    void arrowDamageMatchesDifficultyRanges() {
        assertEquals(2.0, SkeletonVolley.damage(1, 0));
        assertEquals(4.0, SkeletonVolley.damage(1, 4));
        assertEquals(3.0, SkeletonVolley.damage(2, 0));
        assertEquals(5.5, SkeletonVolley.damage(2, 5));
        assertEquals(4.0, SkeletonVolley.damage(3, 0));
        assertEquals(8.0, SkeletonVolley.damage(3, 8));
    }
}
