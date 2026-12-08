package kete.convergence.world;

/** Exact 45-degree world-space orbit geometry; centreline measured from approved sprite alpha. */
public final class OrbitalArc {
    public static final float HALF_ANGLE = (float)Math.toRadians(22.5);
    public static final float ASPECT = 724f / 2172f;
    private static final float[] CENTRE = {0.547257f, 0.547257f, 0.308530f, 0.330627f, 0.351993f, 0.371028f, 0.390599f, 0.408833f, 0.428268f, 0.446883f, 0.464976f, 0.476450f, 0.493966f, 0.501690f, 0.517048f, 0.519102f, 0.532537f, 0.548256f, 0.555483f, 0.560885f, 0.564306f, 0.577019f, 0.586653f, 0.591362f, 0.599501f, 0.597752f, 0.589654f, 0.592329f, 0.606192f, 0.601865f, 0.607770f, 0.620981f, 0.617929f, 0.610364f, 0.609728f, 0.621066f, 0.613970f, 0.607461f, 0.610143f, 0.602118f, 0.579718f, 0.581134f, 0.583750f, 0.578018f, 0.571050f, 0.563582f, 0.549707f, 0.543437f, 0.531304f, 0.522333f, 0.504045f, 0.492368f, 0.482213f, 0.470420f, 0.449735f, 0.433917f, 0.416631f, 0.399000f, 0.381898f, 0.366647f, 0.347002f, 0.327308f, 0.307153f, 0.307153f, 0.307153f};
    private static final float[] GAS_LOW = {1.000000f, 1.000000f, 1.000000f, 0.331950f, 0.344398f, 0.358230f, 0.373444f, 0.390041f, 0.402490f, 0.419087f, 0.432918f, 0.431535f, 0.452282f, 0.453665f, 0.467497f, 0.461964f, 0.478562f, 0.492393f, 0.488243f, 0.499308f, 0.504841f, 0.507607f, 0.524205f, 0.520055f, 0.521438f, 0.520055f, 0.514523f, 0.522822f, 0.531120f, 0.521438f, 0.515906f, 0.533887f, 0.533887f, 0.524205f, 0.525588f, 0.544952f, 0.539419f, 0.531120f, 0.538036f, 0.535270f, 0.510373f, 0.510373f, 0.507607f, 0.515906f, 0.500692f, 0.499308f, 0.492393f, 0.489627f, 0.488243f, 0.478562f, 0.456432f, 0.452282f, 0.446750f, 0.432918f, 0.420470f, 0.409405f, 0.395574f, 0.378976f, 0.363762f, 0.358230f, 0.341632f, 0.329184f, 1.000000f, 1.000000f, 1.000000f};
    private static final float[] GAS_HIGH = {0.000000f, 0.000000f, 0.000000f, 0.334716f, 0.359613f, 0.383126f, 0.413555f, 0.430152f, 0.456432f, 0.482711f, 0.496542f, 0.522822f, 0.533887f, 0.554633f, 0.573997f, 0.571231f, 0.583679f, 0.601660f, 0.622407f, 0.627939f, 0.623790f, 0.648686f, 0.655602f, 0.661134f, 0.669433f, 0.674965f, 0.666667f, 0.661134f, 0.686030f, 0.683264f, 0.702628f, 0.712310f, 0.709544f, 0.694329f, 0.692946f, 0.701245f, 0.694329f, 0.686030f, 0.690180f, 0.674965f, 0.645920f, 0.656985f, 0.651452f, 0.643154f, 0.641770f, 0.632089f, 0.607192f, 0.596127f, 0.575380f, 0.572614f, 0.557400f, 0.531120f, 0.520055f, 0.515906f, 0.481328f, 0.464730f, 0.439834f, 0.426003f, 0.401107f, 0.374827f, 0.354080f, 0.331950f, 0.000000f, 0.000000f, 0.000000f};
    private OrbitalArc() {}
    public static float width(float radius) { return 2f * radius * (float)Math.sin(HALF_ANGLE); }
    public static float centre(float u) {
        float index = Math.max(0f, Math.min(1f, u)) * (CENTRE.length - 1);
        int a = (int)index, b = Math.min(CENTRE.length - 1, a + 1);
        return CENTRE[a] + (CENTRE[b] - CENTRE[a]) * (index - a);
    }
    /** Dense gas footprint; transparent margins and space inside the orbit have no effects. */
    public static boolean hasGas(float u, float v) {
        if (u < 0f || u > 1f || v < 0f || v > 1f) return false;
        float index = u * (GAS_LOW.length - 1);
        int a = (int)index, b = Math.min(GAS_LOW.length - 1, a + 1);
        if (GAS_LOW[a] > GAS_HIGH[a] || GAS_LOW[b] > GAS_HIGH[b]) return false;
        float t = index - a;
        float low = GAS_LOW[a] + (GAS_LOW[b] - GAS_LOW[a]) * t;
        float high = GAS_HIGH[a] + (GAS_HIGH[b] - GAS_HIGH[a]) * t;
        return v >= low && v <= high;
    }

    public static float x(float u, float v, float radius) {
        float r = radius + (v - centre(u)) * width(radius) * ASPECT;
        return r * (float)Math.sin((u - 0.5f) * 2f * HALF_ANGLE);
    }
    public static float y(float u, float v, float radius) {
        float r = radius + (v - centre(u)) * width(radius) * ASPECT;
        return r * (float)Math.cos((u - 0.5f) * 2f * HALF_ANGLE) - radius;
    }
    public static float distance(float starX, float starY, float midAngle, float radius, float px, float py) {
        double direction = Math.atan2(py - starY, px - starX);
        double delta = Math.atan2(Math.sin(direction - midAngle), Math.cos(direction - midAngle));
        double nearest = midAngle + Math.max(-HALF_ANGLE, Math.min(HALF_ANGLE, delta));
        return (float)Math.hypot(px - starX - radius * Math.cos(nearest), py - starY - radius * Math.sin(nearest));
    }
}
