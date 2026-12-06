package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomCampaignEntityAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.ids.Entities;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;

import java.awt.Color;
import java.util.Random;

/**
 * Once a Convergence fleet has been identified and met in a Convergence system, the game's own warning
 * beacon appears in hyperspace by that system's star, so the player (and anyone arriving) knows. One per system.
 * The beacon is an ordinary saved entity; the system's memory remembers it was raised.
 */
public final class WarningBeacons {
    private static final Logger log = Global.getLogger(WarningBeacons.class);
    static final String MEM_RAISED = "$conv_warning_beacon";
    static final float MIN_RADIUS = 550f, MAX_RADIUS = 800f;
    private static final Color GLOW = new Color(255, 70, 60, 255), PING = new Color(255, 90, 70, 255);

    private WarningBeacons() {}

    /** Raises the beacon for this location if it is a rated Convergence system that has none yet. */
    public static void ensure(LocationAPI loc) {
        if (!(loc instanceof StarSystemAPI)) return;
        StarSystemAPI sys = (StarSystemAPI) loc;
        if (ConvergenceFleetManager.ratingOf(sys) <= 0 || sys.getMemoryWithoutUpdate().getBoolean(MEM_RAISED)) return;
        SectorEntityToken anchor = sys.getHyperspaceAnchor();
        if (anchor == null) return;
        try {
            Random rng = new Random();
            CustomCampaignEntityAPI beacon = Global.getSector().getHyperspace().addCustomEntity(
                    "conv_warning_" + sys.getId(), "Convergence warning beacon", Entities.WARNING_BEACON, Factions.NEUTRAL);
            double angle = Math.toRadians(rng.nextFloat() * 360f);
            float radius = MIN_RADIUS + rng.nextFloat() * (MAX_RADIUS - MIN_RADIUS);
            beacon.setFixedLocation(anchor.getLocation().x + (float) Math.cos(angle) * radius,
                    anchor.getLocation().y + (float) Math.sin(angle) * radius);
            Misc.setWarningBeaconColors(beacon, GLOW, PING);
            // the game's own danger tags, which other mods (Fleet Command's autonomous fleets) read: rating 1 low, 2 medium, 3 high
            int rating = ConvergenceFleetManager.ratingOf(sys);
            beacon.addTag(com.fs.starfarer.api.impl.campaign.ids.Tags.WARNING_BEACON);
            beacon.addTag(rating >= 3 ? com.fs.starfarer.api.impl.campaign.ids.Tags.BEACON_HIGH
                    : rating == 2 ? com.fs.starfarer.api.impl.campaign.ids.Tags.BEACON_MEDIUM
                    : com.fs.starfarer.api.impl.campaign.ids.Tags.BEACON_LOW);
            sys.getMemoryWithoutUpdate().set(MEM_RAISED, true);
            Global.getSector().getCampaignUI().addMessage(
                    "A warning beacon has lit in hyperspace by " + sys.getName() + ". The Convergence is there.",
                    Misc.getNegativeHighlightColor());
            log.info("Convergence: warning beacon raised at " + sys.getName());
        } catch (RuntimeException ex) {
            log.warn("Convergence: couldn't raise a warning beacon at " + sys.getName(), ex);
        }
    }
}
