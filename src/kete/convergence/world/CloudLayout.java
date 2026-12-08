package kete.convergence.world;

import java.util.Random;

/** Stable radius bands keep 2–3 storms separate while retaining random layouts. */
public final class CloudLayout {
    private CloudLayout() {}
    public static int count(Random random, int min, int max) { return min + random.nextInt(max-min+1); }
    public static float radius(float starRadius, int index, Random random) {
        return Math.max(10000f,starRadius+5000f)+index*4000f+random.nextFloat()*1600f;
    }
    public static boolean mayChase(boolean fleetInside, boolean targetInside, boolean visible) {
        return fleetInside && targetInside && visible;
    }
}
