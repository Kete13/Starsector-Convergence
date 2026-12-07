package kete.convergence.world;

import com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin;
import java.awt.Color;

/** Vanilla nebula mechanics with campaign/map visuals tied to the storm fade. */
public class MistTerrain extends NebulaTerrainPlugin {
    private float opacity;
    public void setOpacity(float value) { opacity = Math.max(0f, Math.min(1f, value)); }
    @Override public Color getRenderColor() {
        Color c = super.getRenderColor();
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(c.getAlpha() * opacity));
    }
}
