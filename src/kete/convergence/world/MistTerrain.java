package kete.convergence.world;

import com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin;
import java.awt.Color;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.util.Misc;

/** Vanilla nebula mechanics with campaign/map visuals tied to the storm fade. */
public class MistTerrain extends NebulaTerrainPlugin {
    private float opacity;
    public void setOpacity(float value) { opacity = Math.max(0f, Math.min(1f, value)); }
    @Override public void applyEffect(SectorEntityToken entity, float days) {
        // called for every fleet in the cloud every frame: on any failure, fall back to the plain vanilla nebula
        try {
            if (convergedEffect(entity)) return;
        } catch (RuntimeException ex) {
            kete.convergence.Guard.run("cloud sight", () -> { throw ex; }); // logged and counted
        }
        super.applyEffect(entity, days);
    }

    /** Convergence fleets' own cloud effect; false for anyone else, who gets the vanilla nebula. */
    private boolean convergedEffect(SectorEntityToken entity) {
        if (entity instanceof CampaignFleetAPI && CloudAffinity.isConverged((CampaignFleetAPI)entity)) {
            CampaignFleetAPI fleet = (CampaignFleetAPI)entity;
            CloudAffinity.ignoreCloudSensors(fleet);
            // Converged fleets still feel the drag, but can see through their own clouds.
            fleet.getStats().addTemporaryModMult(0.1f, getModId() + "_2", "Inside nebula",
                    Misc.getBurnMultForTerrain(fleet), fleet.getStats().getFleetwideMaxBurnMod());
            fleet.getStats().removeTemporaryMod(getModId() + "_1");
            fleet.getStats().getDetectedRangeMod().unmodify(getModId() + "_1");
            return true;
        }
        return false;
    }
    @Override public Color getRenderColor() {
        Color c = super.getRenderColor();
        if (c == null) return null;
        try {
            return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, Math.round(c.getAlpha() * opacity))));
        } catch (RuntimeException ex) {
            return c; // never break terrain rendering over the fade
        }
    }
}
