package dev.gyromancy.spell;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import org.junit.jupiter.api.Test;

class CircleTrackerTest {
    /** Feeds circles and returns {clockwise casts, counterclockwise casts}. */
    private static int[] draw(CircleTracker t, double turns, double radius, int stepsPerTurn, double shake, long seed) {
        int[] casts = new int[2];
        Random random = new Random(seed);
        double start = random.nextDouble() * 6.28, px = Math.cos(start) * radius, py = Math.sin(start) * radius * 0.7;
        int steps = (int) Math.round(Math.abs(turns) * stepsPerTurn);
        for (int i = 1; i <= steps; i++) {
            double a = start + Math.signum(turns) * 2 * Math.PI * i / stepsPerTurn;
            double x = Math.cos(a) * radius + random.nextGaussian() * shake, y = Math.sin(a) * radius * 0.7 + random.nextGaussian() * shake;
            int r = t.move(x - px, y - py);
            px = x;
            py = y;
            if (r > 0) casts[0]++;
            if (r < 0) casts[1]++;
        }
        return casts;
    }

    @Test
    void circlesOfAnySizeAndSpeedCastOnce() {
        for (int seed = 0; seed < 200; seed++)
            for (double radius : new double[] {40, 100, 300})
                for (int steps : new int[] {14, 40, 160}) {
                    int[] right = draw(new CircleTracker(), 1.25, radius, steps, 0.5, seed);
                    int[] left = draw(new CircleTracker(), -1.25, radius, steps, 0.5, seed);
                    assertEquals("1,0 0,1", right[0] + "," + right[1] + " " + left[0] + "," + left[1],
                            "seed " + seed + " radius " + radius + " steps " + steps);
                }
    }

    @Test
    void aHookAtTheStartDoesNotSpoilTheCircle() {
        for (int seed = 0; seed < 200; seed++) {
            CircleTracker t = new CircleTracker();
            draw(t, -0.2, 60, 40, 0.5, seed);
            int[] casts = draw(t, 1.35, 100, 40, 0.5, seed);
            assertEquals("1,0", casts[0] + "," + casts[1], "seed " + seed);
        }
    }

    @Test
    void keepCirclingKeepsCasting() {
        assertEquals(5, draw(new CircleTracker(), 5.3, 100, 40, 0.5, 1)[0]);
    }

    @Test
    void changingDirectionStartsANewCircle() {
        CircleTracker t = new CircleTracker();
        draw(t, 0.8, 100, 40, 0, 1);
        int[] casts = draw(t, -1.4, 100, 40, 0, 1);
        assertEquals(0, casts[0]);
        assertEquals(1, casts[1]);
    }

    @Test
    void straightAndShakyMovesNeverCast() {
        Random random = new Random(4);
        CircleTracker line = new CircleTracker(), zigzag = new CircleTracker();
        int casts = 0;
        for (int i = 0; i < 2000; i++) {
            casts += Math.abs(line.move(9 + random.nextGaussian(), random.nextGaussian()));
            casts += Math.abs(zigzag.move((i / 20 % 2 == 0 ? 10 : -10), random.nextGaussian()));
        }
        assertEquals(0, casts);
    }
}
