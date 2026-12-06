package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.impl.campaign.ids.Terrain;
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
        final SectorEntityToken nebula;
        final LocationAPI where;
        final long made;
        final float days;

        Cloud(SectorEntityToken nebula, LocationAPI where, long made, float days) {
            this.nebula = nebula;
            this.where = where;
            this.made = made;
            this.days = days;
        }

        boolean due() {
            return Global.getSector().getClock().getElapsedDaysSince(made) >= days;
        }

        void clear() {
            if (where != null && nebula != null) where.removeEntity(nebula);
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
        SectorEntityToken nebula = loc.addTerrain(Terrain.NEBULA,
                new BaseTiledTerrain.TileParams(tiles.toString(), n, n, "terrain", "nebula", 4, 4, null));
        nebula.getLocation().set(x, y);
        return new Cloud(nebula, loc, Global.getSector().getClock().getTimestamp(), days);
    }
}
