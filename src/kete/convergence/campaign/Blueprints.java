package kete.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import kete.convergence.ConvIds;
import kete.convergence.StageHullTable;
import kete.convergence.AssimilationStage;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps Convergence and Severed hulls out of everyone else's hands. A skin inherits its base hull's tags, so a Taken
 * Lasher carried the Lasher's blueprint tags (base_bp, lowtech_bp, ...) and any faction knowing those knew it too:
 * it turned up in pirate custom production, faction markets and blueprint drops. The blueprint tags are stripped from
 * these hull specs at startup, and every faction but the Convergence forgets them on each load (factions' known ships
 * are saved, so existing saves need it).
 */
public final class Blueprints {
    private static final Logger log = Global.getLogger(Blueprints.class);

    private Blueprints() {}

    /** Convergence stage hulls and Severed hulls, with their d-modded versions. */
    public static boolean isConvergence(String hullId) {
        return hullId != null && (StageHullTable.stageOf(hullId) != AssimilationStage.ORIGINAL || StageHullTable.isHybrid(hullId));
    }

    /** Removes every blueprint tag (anything ending in _bp) from the Convergence and Severed hull specs. */
    public static void stripTags() {
        int hulls = 0, tags = 0;
        for (ShipHullSpecAPI spec : Global.getSettings().getAllShipHullSpecs()) {
            if (!isConvergence(spec.getHullId())) continue;
            List<String> drop = new ArrayList<>();
            for (String t : spec.getTags()) if (t != null && t.endsWith("_bp")) drop.add(t);
            if (drop.isEmpty()) continue;
            for (String t : drop) spec.getTags().remove(t);
            hulls++;
            tags += drop.size();
        }
        log.info("Convergence: removed " + tags + " blueprint tag(s) from " + hulls + " Convergence hull(s)");
    }

    /** Every faction except the Convergence forgets the Convergence and Severed hulls. */
    public static void forget() {
        int removed = 0;
        for (FactionAPI f : Global.getSector().getAllFactions()) {
            if (ConvIds.FACTION.equals(f.getId())) continue;
            for (String id : new ArrayList<>(f.getKnownShips())) {
                if (!isConvergence(id)) continue;
                f.removeKnownShip(id);
                f.removePriorityShip(id);
                f.removeUseWhenImportingShip(id);
                removed++;
            }
        }
        if (removed > 0) log.info("Convergence: " + removed + " Convergence hull(s) removed from other factions' known ships");
    }
}
