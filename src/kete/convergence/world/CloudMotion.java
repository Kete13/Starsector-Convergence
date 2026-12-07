package kete.convergence.world;

/** Small, smooth displacements shared by cloud gas and its internal illumination. */
public final class CloudMotion {
    private CloudMotion() {}
    public static float x(float u, float v, double t, int mode) {
        float ripple = mode == 1 || mode == 3 ? (float)(0.012 * Math.sin(v * 11 + t * 0.45)
                + 0.006 * Math.sin(u * 17 - v * 7 - t * 0.28)) : 0f;
        return ripple + (mode == 2 || mode == 3 ? (float)(0.015 * Math.sin(t * 0.16 + v * 2)) : 0f);
    }
    public static float y(float u, float v, double t, int mode) {
        float ripple = mode == 1 || mode == 3 ? (float)(0.009 * Math.sin(u * 13 - t * 0.36)
                + 0.005 * Math.sin(v * 19 + u * 5 + t * 0.21)) : 0f;
        return ripple + (mode == 2 || mode == 3 ? (float)(0.012 * Math.cos(t * 0.13 + u * 2)) : 0f);
    }
}
