package kete.convergence.world;

/** Pure encounter timing rules, also used by campaign/debug clouds. */
public final class CloudWindow {
    private CloudWindow() {}
    public static boolean trigger(boolean near, boolean armed, float elapsed, float cooldown) {
        return near && armed && elapsed >= cooldown;
    }
    public static boolean spawn(boolean triggered, float elapsed, float cutoff, int spawned,
                                int maxFleets, boolean near, float nextSpawn) {
        return triggered && elapsed < cutoff && spawned < maxFleets && near && elapsed >= nextSpawn;
    }
}
