package kete.convergence.world;

/** Circular world-space orbit geometry; centrelines and dense footprints measured from approved sprite alpha. */
public final class OrbitalArc {
    public static final float HALF_ANGLE = (float)Math.toRadians(22.5);
    public static final float ASPECT = 724f / 2172f;
    private static final float[] CENTRE = {0.547257f, 0.547257f, 0.308530f, 0.330627f, 0.351993f, 0.371028f, 0.390599f, 0.408833f, 0.428268f, 0.446883f, 0.464976f, 0.476450f, 0.493966f, 0.501690f, 0.517048f, 0.519102f, 0.532537f, 0.548256f, 0.555483f, 0.560885f, 0.564306f, 0.577019f, 0.586653f, 0.591362f, 0.599501f, 0.597752f, 0.589654f, 0.592329f, 0.606192f, 0.601865f, 0.607770f, 0.620981f, 0.617929f, 0.610364f, 0.609728f, 0.621066f, 0.613970f, 0.607461f, 0.610143f, 0.602118f, 0.579718f, 0.581134f, 0.583750f, 0.578018f, 0.571050f, 0.563582f, 0.549707f, 0.543437f, 0.531304f, 0.522333f, 0.504045f, 0.492368f, 0.482213f, 0.470420f, 0.449735f, 0.433917f, 0.416631f, 0.399000f, 0.381898f, 0.366647f, 0.347002f, 0.327308f, 0.307153f, 0.307153f, 0.307153f};
    private static final float[] GAS_LOW = {1.000000f, 1.000000f, 1.000000f, 0.331950f, 0.344398f, 0.358230f, 0.373444f, 0.390041f, 0.402490f, 0.419087f, 0.432918f, 0.431535f, 0.452282f, 0.453665f, 0.467497f, 0.461964f, 0.478562f, 0.492393f, 0.488243f, 0.499308f, 0.504841f, 0.507607f, 0.524205f, 0.520055f, 0.521438f, 0.520055f, 0.514523f, 0.522822f, 0.531120f, 0.521438f, 0.515906f, 0.533887f, 0.533887f, 0.524205f, 0.525588f, 0.544952f, 0.539419f, 0.531120f, 0.538036f, 0.535270f, 0.510373f, 0.510373f, 0.507607f, 0.515906f, 0.500692f, 0.499308f, 0.492393f, 0.489627f, 0.488243f, 0.478562f, 0.456432f, 0.452282f, 0.446750f, 0.432918f, 0.420470f, 0.409405f, 0.395574f, 0.378976f, 0.363762f, 0.358230f, 0.341632f, 0.329184f, 1.000000f, 1.000000f, 1.000000f};
    private static final float[] GAS_HIGH = {0.000000f, 0.000000f, 0.000000f, 0.334716f, 0.359613f, 0.383126f, 0.413555f, 0.430152f, 0.456432f, 0.482711f, 0.496542f, 0.522822f, 0.533887f, 0.554633f, 0.573997f, 0.571231f, 0.583679f, 0.601660f, 0.622407f, 0.627939f, 0.623790f, 0.648686f, 0.655602f, 0.661134f, 0.669433f, 0.674965f, 0.666667f, 0.661134f, 0.686030f, 0.683264f, 0.702628f, 0.712310f, 0.709544f, 0.694329f, 0.692946f, 0.701245f, 0.694329f, 0.686030f, 0.690180f, 0.674965f, 0.645920f, 0.656985f, 0.651452f, 0.643154f, 0.641770f, 0.632089f, 0.607192f, 0.596127f, 0.575380f, 0.572614f, 0.557400f, 0.531120f, 0.520055f, 0.515906f, 0.481328f, 0.464730f, 0.439834f, 0.426003f, 0.401107f, 0.374827f, 0.354080f, 0.331950f, 0.000000f, 0.000000f, 0.000000f};
    private static final float[] BOWED_CENTRE = {0.405665f, 0.307192f, 0.329593f, 0.357092f, 0.378788f, 0.397267f, 0.415715f, 0.431758f, 0.442089f, 0.461806f, 0.487165f, 0.490288f, 0.506923f, 0.517706f, 0.548278f, 0.593634f, 0.579580f, 0.524666f, 0.565764f, 0.570688f, 0.560045f, 0.597922f, 0.614596f, 0.624170f, 0.607052f, 0.637450f, 0.633069f, 0.588312f, 0.613925f, 0.667773f, 0.686031f, 0.690534f, 0.699512f, 0.726420f, 0.748033f, 0.712783f, 0.651630f, 0.648385f, 0.577108f, 0.572728f, 0.585702f, 0.598074f, 0.638002f, 0.625472f, 0.626890f, 0.623218f, 0.609996f, 0.638629f, 0.639545f, 0.668757f, 0.645212f, 0.602933f, 0.505308f, 0.492100f, 0.487037f, 0.467446f, 0.450796f, 0.438573f, 0.406727f, 0.397625f, 0.380851f, 0.353693f, 0.325681f, 0.295466f, 0.388395f};
    private static final float[] BOWED_LOW = {1.000000f, 1.000000f, 1.000000f, 0.352884f, 0.372434f, 0.386119f, 0.404692f, 0.418377f, 0.414467f, 0.434995f, 0.453568f, 0.449658f, 0.468231f, 0.459433f, 0.493646f, 0.511241f, 0.471163f, 0.402737f, 0.467253f, 0.492669f, 0.435973f, 0.465298f, 0.529814f, 0.533724f, 0.491691f, 0.565005f, 0.468231f, 0.344086f, 0.404692f, 0.434995f, 0.525904f, 0.558162f, 0.521994f, 0.543500f, 0.570870f, 0.547410f, 0.594330f, 0.373412f, 0.400782f, 0.405670f, 0.475073f, 0.495601f, 0.529814f, 0.536657f, 0.545455f, 0.509286f, 0.369501f, 0.455523f, 0.444770f, 0.506354f, 0.461388f, 0.484848f, 0.434995f, 0.426197f, 0.428152f, 0.416422f, 0.419355f, 0.395894f, 0.395894f, 0.389052f, 0.372434f, 0.347019f, 0.324536f, 1.000000f, 1.000000f};
    private static final float[] BOWED_HIGH = {0.000000f, 0.000000f, 0.000000f, 0.361681f, 0.385142f, 0.406647f, 0.429130f, 0.443793f, 0.459433f, 0.488759f, 0.534702f, 0.529814f, 0.545455f, 0.568915f, 0.635386f, 0.684262f, 0.712610f, 0.637341f, 0.652981f, 0.635386f, 0.653959f, 0.701857f, 0.731183f, 0.715543f, 0.699902f, 0.765396f, 0.735093f, 0.792766f, 0.845552f, 0.867058f, 0.888563f, 0.816227f, 0.842620f, 0.884653f, 0.924731f, 0.915934f, 0.707722f, 0.746823f, 0.716520f, 0.709677f, 0.693060f, 0.728250f, 0.753666f, 0.715543f, 0.714565f, 0.719453f, 0.791789f, 0.822092f, 0.838710f, 0.868035f, 0.901271f, 0.916911f, 0.823069f, 0.537634f, 0.547410f, 0.521017f, 0.478983f, 0.487781f, 0.417400f, 0.406647f, 0.389052f, 0.359726f, 0.325513f, 0.000000f, 0.000000f};
    /**
     * The measured centrelines are noisy (one sample per sprite column) and their end samples fall in the sprites'
     * transparent margins, so bending the arc to them raw makes the cloud kink and jitter as it animates. Each is
     * smoothed once: margin samples (no gas in that column) take the nearest measured value, a 5-sample median
     * removes spikes, and a gaussian of SMOOTH_SIGMA samples evens the rest. Rendering, the gas footprint and
     * effect placement all read these, so they stay in step.
     */
    static final float SMOOTH_SIGMA = 2f;
    private static final float[] S_CENTRE = smooth(CENTRE, measured(GAS_LOW, GAS_HIGH), SMOOTH_SIGMA);
    private static final float[] S_BOWED = smooth(BOWED_CENTRE, measured(BOWED_LOW, BOWED_HIGH), SMOOTH_SIGMA);

    /** Columns that had gas to measure (low <= high); the rest are margin. */
    static boolean[] measured(float[] low, float[] high) {
        boolean[] ok = new boolean[low.length];
        for (int i = 0; i < low.length; i++) ok[i] = low[i] <= high[i];
        return ok;
    }

    /** Margin fill, 5-sample median, then a gaussian of sigma samples (edges clamped). */
    static float[] smooth(float[] raw, boolean[] measured, float sigma) {
        int n = raw.length;
        float[] v = new float[n];
        for (int i = 0; i < n; i++) {
            int best = -1;
            for (int j = 0; j < n; j++) {
                if ((measured == null || measured[j]) && (best < 0 || Math.abs(j - i) < Math.abs(best - i))) best = j;
            }
            v[i] = best < 0 ? raw[i] : raw[best];
        }
        float[] med = new float[n];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 2), b = Math.min(n - 1, i + 2);
            float[] w = java.util.Arrays.copyOfRange(v, a, b + 1);
            java.util.Arrays.sort(w);
            med[i] = w.length % 2 == 1 ? w[w.length / 2] : (w[w.length / 2 - 1] + w[w.length / 2]) / 2f;
        }
        float[] out = new float[n];
        int r = (int) Math.ceil(3 * sigma);
        for (int i = 0; i < n; i++) {
            float sum = 0f, wsum = 0f;
            for (int k = -r; k <= r; k++) {
                int j = Math.min(n - 1, Math.max(0, i + k));
                float g = (float) Math.exp(-k * k / (2f * sigma * sigma));
                sum += g * med[j];
                wsum += g;
            }
            out[i] = sum / wsum;
        }
        return out;
    }

    public static float halfAngle(int image) { return image == 10 ? (float)Math.toRadians(11) : image >= 8 ? (float)Math.toRadians(image == 9 ? 30 : 32.5) : HALF_ANGLE; }
    public static float aspect(int image) { return image >= 8 ? 1024f / 1536f : ASPECT; }
    public static float width(float radius, int image) { return 2f * radius * (float)Math.sin(halfAngle(image)); }
    public static float centre(float u, int image) { return image >= 9 ? OrbitalProfiles.centre(u,image) : sample(image == 8 ? S_BOWED : S_CENTRE, u); }
    private static float sample(float[] values, float u) {
        float index = Math.max(0f, Math.min(1f, u)) * (values.length - 1);
        int a = (int)index, b = Math.min(values.length - 1, a + 1);
        return values[a] + (values[b] - values[a]) * (index - a);
    }
    public static boolean hasGas(float u, float v, int image) {
        if (image >= 9) return OrbitalProfiles.hasGas(u,v,image);
        if (image != 8) return hasGas(u, v);
        if (u < 0f || u > 1f || v < 0f || v > 1f) return false;
        return v >= sample(BOWED_LOW,u) && v <= sample(BOWED_HIGH,u);
    }
    public static float x(float u, float v, float radius, int image) {
        float r = radius + (v - centre(u,image)) * width(radius,image) * aspect(image);
        return r * (float)Math.sin((u - 0.5f) * 2f * halfAngle(image));
    }
    /** x and y together into out[0], out[1]: one centreline sample and one sine and cosine. */
    public static void xy(float u, float v, float radius, int image, float[] out) {
        float r = radius + (v - centre(u,image)) * width(radius,image) * aspect(image);
        double a = (u - 0.5f) * 2f * halfAngle(image);
        out[0] = r * (float)Math.sin(a);
        out[1] = r * (float)Math.cos(a) - radius;
    }
    public static float y(float u, float v, float radius, int image) {
        float r = radius + (v - centre(u,image)) * width(radius,image) * aspect(image);
        return r * (float)Math.cos((u - 0.5f) * 2f * halfAngle(image)) - radius;
    }
    private OrbitalArc() {}
    public static float width(float radius) { return 2f * radius * (float)Math.sin(HALF_ANGLE); }
    public static float centre(float u) {
        return sample(S_CENTRE, u);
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
        return distance(starX,starY,midAngle,radius,px,py,7);
    }
    public static float distance(float starX, float starY, float midAngle, float radius, float px, float py, int image) {
        double direction = Math.atan2(py - starY, px - starX);
        double delta = Math.atan2(Math.sin(direction - midAngle), Math.cos(direction - midAngle));
        double nearest = midAngle + Math.max(-halfAngle(image), Math.min(halfAngle(image), delta));
        return (float)Math.hypot(px - starX - radius * Math.cos(nearest), py - starY - radius * Math.sin(nearest));
    }
}
