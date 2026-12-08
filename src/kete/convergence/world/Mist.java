package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.CampaignTerrainAPI;
import com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin;
import com.fs.starfarer.api.impl.campaign.terrain.BaseTiledTerrain;

import java.util.Random;

/**
 * A short-lived nebula that a salvage ambush emerges from. Real nebula terrain (as vanilla builds from its PNG maps):
 * fleets inside are hard to see, and a battle fought in it has nebula clouds on the battlefield. Roughly round, with a
 * ragged edge; it is removed again after a few days.
 */
public final class Mist {
    /** Vanilla nebula tiles are 400 units across. */
    private static final float TILE = 400f;

    /** Saved with the fleet manager: the cloud and the day it clears. */
    public static final class Cloud {
        SectorEntityToken nebula;
        final LocationAPI where;
        final long made;
        final float days;
        SectorEntityToken visual;
        boolean debug;
        boolean habitat;
        CampaignFleetAPI ambusher;
        Long battleEnded;
        float fadeStartOpacity = 1f;

        float opacity() {
            float age = Global.getSector().getClock().getElapsedDaysSince(made);
            if (battleEnded != null) {
                float elapsed = Global.getSector().getClock().getElapsedDaysSince(battleEnded);
                return fadeStartOpacity * Math.max(0f, 1f - elapsed); // one campaign day
            }
            // Also fade unattended clouds over their final day instead of popping away.
            return Math.min(Math.min(1f, age / 0.25f), Math.max(0f, days - age));
        }

        private static final String TRACKING = "conv_ambush_mist_tracking";

        private void tracking(boolean enabled) {
            if (ambusher == null) return;
            if (enabled) {
                ambusher.getStats().getSensorStrengthMod().modifyMult(TRACKING, 20f);
                ambusher.getStats().getSensorRangeMod().modifyFlat(TRACKING, 10000f);
            } else {
                ambusher.getStats().getSensorStrengthMod().unmodify(TRACKING);
                ambusher.getStats().getSensorRangeMod().unmodify(TRACKING);
            }
        }

        void endBattle() {
            if (battleEnded != null) return;
            tracking(false);
            fadeStartOpacity = opacity();
            battleEnded = Global.getSector().getClock().getTimestamp();
        }

        void update() {
            tracking(battleEnded == null && !due());
            // Upgrade only this saved ambush cloud, leaving natural nebulae untouched.
            if (nebula instanceof CampaignTerrainAPI) {
                Object plugin = ((CampaignTerrainAPI) nebula).getPlugin();
                if (!(plugin instanceof MistTerrain) && plugin instanceof NebulaTerrainPlugin && where != null) {
                    SectorEntityToken replacement = where.addTerrain("conv_mist_terrain",
                            ((NebulaTerrainPlugin) plugin).getParams());
                    replacement.getLocation().set(nebula.getLocation());
                    where.removeEntity(nebula);
                    nebula = replacement;
                    plugin = ((CampaignTerrainAPI) nebula).getPlugin();
                }
                MistStorm preview = MistStorm.of(visual);
                boolean crescentPreview = debug && preview != null && preview.getSpriteIndex() == 7;
                if (plugin instanceof MistTerrain) ((MistTerrain) plugin).setOpacity(crescentPreview ? 0f : opacity());
            }
            MistStorm storm = MistStorm.of(visual);
            if (storm != null) storm.setOpacity(opacity());
        }

        Cloud(SectorEntityToken nebula, LocationAPI where, long made, float days) {
            this.nebula = nebula;
            this.where = where;
            this.made = made;
            this.days = days;
        }

        boolean due() {
            if (battleEnded != null) return Global.getSector().getClock().getElapsedDaysSince(battleEnded) >= 1f;
            return Global.getSector().getClock().getElapsedDaysSince(made) >= days;
        }

        void clear() {
            tracking(false);
            if (where != null && nebula != null) where.removeEntity(nebula);
            if (where != null && visual != null) where.removeEntity(visual);
        }
    }

    private Mist() {}

    /** Adds a cloud of about this radius centred on (x, y), clearing after the given number of days. Null in hyperspace. */
    static Cloud add(LocationAPI loc, float x, float y, float radius, float days, Random rng) {
        if (loc == null || loc.isHyperspace() || radius <= 0f) return null;
        int n = Math.max(3, (int) Math.ceil(2f * radius / TILE) + 1);
        if (n % 2 == 0) n++;
        float c = (n - 1) / 2f, r = radius / TILE;
        StringBuilder tiles = new StringBuilder(n * n);
        for (int ty = 0; ty < n; ty++) {
            for (int tx = 0; tx < n; tx++) {
                float d = (float) Math.hypot(tx - c, ty - c);
                tiles.append(d <= r * (0.75f + 0.4f * rng.nextFloat()) ? "x" : " ");
            }
        }
        SectorEntityToken nebula = loc.addTerrain("conv_mist_terrain",
                new BaseTiledTerrain.TileParams(tiles.toString(), n, n, "terrain", "nebula", 4, 4, null));
        nebula.getLocation().set(x, y);
        Cloud cloud = new Cloud(nebula, loc, Global.getSector().getClock().getTimestamp(), days);
        cloud.visual = loc.addCustomEntity(null, null, "conv_mist_storm", "neutral");
        cloud.visual.getLocation().set(x, y);
        MistStorm storm = MistStorm.of(cloud.visual);
        if (storm != null) storm.setup(radius, rng);
        if (storm != null) storm.ensureMapTerrain();
        return cloud;
    }
}
