package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomCampaignEntityAPI;
import com.fs.starfarer.api.campaign.JumpPointAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.ids.Entities;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Once a Convergence fleet has been identified and met in a Convergence system, a warning beacon appears
 * in hyperspace by that system, exactly like the game's own Remnant beacons (RemnantThemeGenerator.addBeacon):
 * same entity, name, placement, colours and danger tag, with the level set by the system's challenge rating
 * (1 low, 2 medium, 3 high). One per system; the system's memory remembers it was raised.
 */
public final class WarningBeacons {
    private static final Logger log = Global.getLogger(WarningBeacons.class);
    static final String MEM_RAISED = "$conv_warning_beacon";
    /** Tag on our beacons, so they can be found again. */
    public static final String TAG = "conv_warning_beacon";
    /** Beacon memory flags, like vanilla's $remnantDestroyed / $remnantSuppressed / $remnantResurgent. */
    public static final String[] LEVEL_FLAGS = {"$convergenceLow", "$convergenceMedium", "$convergenceHigh"};
    /** Older saves: beacons raised before they matched vanilla had this id prefix. */
    private static final String OLD_ID_PREFIX = "conv_warning_";
    /** Furthest from the system's hyperspace anchor a beacon goes. */
    static final float MAX_RADIUS = 1400f;

    private WarningBeacons() {}

    /** Raises the beacon for this location if it is a rated Convergence system that has none yet. */
    public static void ensure(LocationAPI loc) {
        if (!(loc instanceof StarSystemAPI)) return;
        StarSystemAPI sys = (StarSystemAPI) loc;
        int rating = ConvergenceFleetManager.ratingOf(sys);
        if (rating <= 0 || sys.getMemoryWithoutUpdate().getBoolean(MEM_RAISED)) return;
        try {
            if (add(sys, rating) == null) return;
            sys.getMemoryWithoutUpdate().set(MEM_RAISED, true);
            Global.getSector().getCampaignUI().addMessage(
                    "A warning beacon has lit in hyperspace by " + sys.getName() + ". Threat level: " + levelName(rating) + ".",
                    Misc.getNegativeHighlightColor());
            log.info("Convergence: warning beacon (" + levelName(rating) + ") raised at " + sys.getName());
        } catch (RuntimeException ex) {
            log.warn("Convergence: couldn't raise a warning beacon at " + sys.getName(), ex);
        }
    }

    static String levelName(int rating) {
        return rating >= 3 ? "high" : rating == 2 ? "medium" : "low";
    }

    /** The vanilla beacon for a system, at the danger level of its rating. Mirrors RemnantThemeGenerator.addBeacon. */
    static CustomCampaignEntityAPI add(StarSystemAPI system, int rating) {
        SectorEntityToken anchor = system.getHyperspaceAnchor();
        if (anchor == null) return null;
        Random rng = new Random();

        // the jump point into this system nearest the anchor, but at least 600 out
        float minRange = 600f;
        float closestRange = Float.MAX_VALUE;
        JumpPointAPI closestPoint = null;
        for (Object o : Global.getSector().getHyperspace().getEntities(JumpPointAPI.class)) {
            JumpPointAPI point = (JumpPointAPI) o;
            if (point.getDestinations().isEmpty()) continue;
            SectorEntityToken dest = point.getDestinations().get(0).getDestination();
            if (dest == null || dest.getContainingLocation() != system) continue;
            float dist = Misc.getDistance(anchor.getLocation(), point.getLocation());
            if (dist < minRange + point.getRadius()) continue;
            if (dist < closestRange) {
                closestPoint = point;
                closestRange = dist;
            }
        }

        CustomCampaignEntityAPI beacon = Global.getSector().getHyperspace().addCustomEntity(
                null, null, Entities.WARNING_BEACON, Factions.NEUTRAL);
        beacon.addTag(TAG);
        // the game's generic beacon tag too, for anything that looks beacons up by tag (rules, other mods)
        beacon.addTag(Tags.WARNING_BEACON);
        int level = Math.max(1, Math.min(3, rating));
        beacon.getMemoryWithoutUpdate().set(LEVEL_FLAGS[level - 1], true);
        beacon.addTag(level == 3 ? Tags.BEACON_HIGH : level == 2 ? Tags.BEACON_MEDIUM : Tags.BEACON_LOW);

        if (closestPoint == null) {
            float orbitDays = minRange / (10f + rng.nextFloat() * 5f);
            beacon.setCircularOrbitPointingDown(anchor, rng.nextFloat() * 360f, minRange, orbitDays);
        } else {
            float angleOffset = 20f + rng.nextFloat() * 20f;
            float angle = Misc.getAngleInDegrees(anchor.getLocation(), closestPoint.getLocation()) + angleOffset;
            // vanilla uses the jump point's distance; capped so mods that tie a hyperspace beacon to the system
            // within 1500 of its anchor (Captains, Crews & Consciousness' autonomous fleets) still find it
            float radius = Math.min(closestRange, MAX_RADIUS);
            if (closestPoint.getOrbit() != null) {
                beacon.setOrbit(Global.getFactory().createCircularOrbitPointingDown(
                        anchor, angle, radius, closestPoint.getOrbit().getOrbitalPeriod()));
            } else {
                Vector2f loc = Misc.getUnitVectorAtDegreeAngle(angle);
                loc.scale(radius);
                Vector2f.add(loc, anchor.getLocation(), loc);
                beacon.getLocation().set(loc);
            }
        }

        // vanilla colours: low yellow, medium orange, high red-orange
        Color glow = new Color(255, 200, 0, 255), ping = new Color(255, 200, 0, 255);
        if (level == 2) {
            glow = new Color(250, 155, 0, 255);
            ping = new Color(250, 155, 0, 255);
        } else if (level == 3) {
            glow = new Color(250, 55, 0, 255);
            ping = new Color(250, 125, 0, 255);
        }
        Misc.setWarningBeaconColors(beacon, glow, ping);
        return beacon;
    }

    /**
     * Older saves: beacons raised before they matched vanilla (custom name, fixed red colour, no danger
     * level) are replaced by the vanilla kind at the system's rating. Safe to call on every load.
     */
    public static void upgradeOld() {
        if (Global.getSector() == null || Global.getSector().getHyperspace() == null) return;
        List<SectorEntityToken> old = new ArrayList<>();
        for (CustomCampaignEntityAPI e : Global.getSector().getHyperspace().getCustomEntities()) {
            // raised before they matched vanilla: custom id, and our tag missing or added without a danger level
            if (e.getId() != null && e.getId().startsWith(OLD_ID_PREFIX)) old.add(e);
        }
        for (SectorEntityToken e : old) {
            String sysId = e.getId().substring(OLD_ID_PREFIX.length());
            StarSystemAPI sys = null;
            for (StarSystemAPI s : Global.getSector().getStarSystems()) {
                if (sysId.equals(s.getId())) {
                    sys = s;
                    break;
                }
            }
            Global.getSector().getHyperspace().removeEntity(e);
            int rating = sys == null ? 0 : ConvergenceFleetManager.ratingOf(sys);
            if (sys != null && rating > 0 && add(sys, rating) != null) {
                log.info("Convergence: replaced the warning beacon at " + sys.getName() + " (" + levelName(rating) + ")");
            }
        }
    }

    /**
     * A system's rating changed after its beacon went up: the beacon near its hyperspace anchor is replaced by one at
     * the new level. Nothing happens if no beacon was raised yet.
     */
    public static void relevel(StarSystemAPI sys, int rating) {
        if (sys == null || rating <= 0 || !sys.getMemoryWithoutUpdate().getBoolean(MEM_RAISED)) return;
        SectorEntityToken anchor = sys.getHyperspaceAnchor();
        if (anchor == null || Global.getSector().getHyperspace() == null) return;
        List<SectorEntityToken> mine = new ArrayList<>();
        for (CustomCampaignEntityAPI e : Global.getSector().getHyperspace().getCustomEntities()) {
            if (e.hasTag(TAG) && Misc.getDistance(e, anchor) <= MAX_RADIUS * 1.5f) mine.add(e);
        }
        for (SectorEntityToken e : mine) Global.getSector().getHyperspace().removeEntity(e);
        if (add(sys, rating) != null) log.info("Convergence: warning beacon at " + sys.getName() + " is now " + levelName(rating));
    }
}
