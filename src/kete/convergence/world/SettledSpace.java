package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.util.Misc;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * How far a place is from settled space: the distance in light years to the
 * nearest star system that has a non-hidden market of size 3 or more.
 * The list of settled systems is rebuilt at most once a day.
 */
public final class SettledSpace {
    private static final int MIN_MARKET_SIZE = 3;
    private static List<SectorEntityToken> anchors = new ArrayList<>();
    private static Set<LocationAPI> settled = new LinkedHashSet<>();
    private static long builtAt = -1;

    private SettledSpace() {}

    private static void refresh() {
        long now = Global.getSector().getClock().getTimestamp();
        if (builtAt >= 0 && Global.getSector().getClock().getElapsedDaysSince(builtAt) < 1f) return;
        builtAt = now;
        List<SectorEntityToken> a = new ArrayList<>();
        Set<LocationAPI> s = new LinkedHashSet<>();
        for (MarketAPI m : Global.getSector().getEconomy().getMarketsCopy()) {
            if (m.isHidden() || m.isPlanetConditionMarketOnly() || m.getSize() < MIN_MARKET_SIZE) continue;
            StarSystemAPI sys = m.getStarSystem();
            if (sys == null || sys.getHyperspaceAnchor() == null || s.contains(sys)) continue;
            s.add(sys);
            a.add(sys.getHyperspaceAnchor());
        }
        anchors = a;
        settled = s;
    }

    /** Forces a rebuild next time (e.g. after loading a save). */
    public static void invalidate() {
        builtAt = -1;
    }

    /** True if the location itself contains settled markets. */
    public static boolean isSettled(LocationAPI loc) {
        refresh();
        return settled.contains(loc);
    }

    /**
     * Distance in light years from the given entity to the nearest settled system.
     * Works for entities in a star system (uses the system's hyperspace anchor)
     * and in hyperspace. Returns a large number if nothing is settled.
     */
    public static float distanceLY(SectorEntityToken from) {
        refresh();
        SectorEntityToken ref = from;
        LocationAPI loc = from.getContainingLocation();
        if (loc instanceof StarSystemAPI && ((StarSystemAPI) loc).getHyperspaceAnchor() != null) {
            ref = ((StarSystemAPI) loc).getHyperspaceAnchor();
        }
        float best = Float.MAX_VALUE;
        for (SectorEntityToken a : anchors) {
            float d = Misc.getDistanceLY(ref, a);
            if (d < best) best = d;
        }
        return best;
    }

    /**
     * 0 below minDistanceLY, rising to 1 at fullDistanceLY. In test mode any
     * unsettled location counts as fully remote.
     */
    public static float remoteness(SectorEntityToken from) {
        LocationAPI loc = from.getContainingLocation();
        if (loc != null && isSettled(loc)) return 0f;
        if (SpawnConfig.testMode) return 1f;
        float d = distanceLY(from);
        if (d < SpawnConfig.minDistanceLY) return 0f;
        float span = Math.max(0.01f, SpawnConfig.fullDistanceLY - SpawnConfig.minDistanceLY);
        return Math.min(1f, 0.25f + 0.75f * (d - SpawnConfig.minDistanceLY) / span);
    }
}
