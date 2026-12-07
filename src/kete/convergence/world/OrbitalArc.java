package kete.convergence.world;

/** Exact 45-degree world-space orbit geometry; centreline measured from approved sprite alpha. */
public final class OrbitalArc {
    public static final float HALF_ANGLE = (float)Math.toRadians(22.5);
    public static final float ASPECT = 724f / 2172f;
    private static final float[] CENTRE = {0.547257f, 0.547257f, 0.308530f, 0.330627f, 0.351993f, 0.371028f, 0.390599f, 0.408833f, 0.428268f, 0.446883f, 0.464976f, 0.476450f, 0.493966f, 0.501690f, 0.517048f, 0.519102f, 0.532537f, 0.548256f, 0.555483f, 0.560885f, 0.564306f, 0.577019f, 0.586653f, 0.591362f, 0.599501f, 0.597752f, 0.589654f, 0.592329f, 0.606192f, 0.601865f, 0.607770f, 0.620981f, 0.617929f, 0.610364f, 0.609728f, 0.621066f, 0.613970f, 0.607461f, 0.610143f, 0.602118f, 0.579718f, 0.581134f, 0.583750f, 0.578018f, 0.571050f, 0.563582f, 0.549707f, 0.543437f, 0.531304f, 0.522333f, 0.504045f, 0.492368f, 0.482213f, 0.470420f, 0.449735f, 0.433917f, 0.416631f, 0.399000f, 0.381898f, 0.366647f, 0.347002f, 0.327308f, 0.307153f, 0.307153f, 0.307153f};
    private OrbitalArc() {}
    public static float width(float radius) { return 2f * radius * (float)Math.sin(HALF_ANGLE); }
    public static float centre(float u) {
        float index = Math.max(0f, Math.min(1f, u)) * (CENTRE.length - 1);
        int a = (int)index, b = Math.min(CENTRE.length - 1, a + 1);
        return CENTRE[a] + (CENTRE[b] - CENTRE[a]) * (index - a);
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
