package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;

/** Finds the Galatia Academy station and marks it so the Academy's rules.csv option can find it. */
public final class Academy {
    public static final String ENTITY_ID = "station_galatia_academy";
    /** Memory flag on the Academy entity; rules.csv checks "$conv_academy". */
    public static final String MEM_FLAG = "$conv_academy";

    private Academy() {}

    public static SectorEntityToken find() {
        SectorEntityToken e = Global.getSector().getEntityById(ENTITY_ID);
        if (e != null) return e;
        // fallback if the id changes: the station named "Galatia Academy"
        for (StarSystemAPI sys : Global.getSector().getStarSystems()) {
            if (!sys.getBaseName().toLowerCase().contains("galatia")) continue;
            for (SectorEntityToken t : sys.getAllEntities()) {
                if (t.getName() != null && t.getName().toLowerCase().contains("academy")) return t;
            }
        }
        return null;
    }

    public static void mark() {
        SectorEntityToken e = find();
        if (e != null) {
            e.getMemoryWithoutUpdate().set(MEM_FLAG, true);
        } else {
            Global.getLogger(Academy.class).warn("Convergence: Galatia Academy not found; its research option won't appear");
            kete.convergence.Guard.notice("no-academy", "The Convergence: the Galatia Academy couldn't be found in this Sector, so "
                    + "its Convergence research can't be started. Details are in starsector.log.");
        }
    }
}
