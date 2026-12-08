package kete.convergence.world;

/** Width envelope for a lightning channel or a thinner, tapering fork. */
public final class LightningShape {
    private LightningShape() {}
    public static float width(float position, boolean fork) {
        float t=Math.max(0f,Math.min(1f,position));
        if(fork)return 0.015f+0.535f*(float)Math.pow(1f-t,0.8);
        return 0.015f+0.985f*(float)Math.pow(Math.max(0,Math.sin(Math.PI*t)),0.65);
    }
}
