package kete.convergence;

import com.fs.starfarer.api.Global;
import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Other mods' reskins of hulls the Convergence has stages for, from
 * data/config/convergence/reskins.csv (merged across mods). A row is used only
 * if its hull exists in this game, so those mods stay optional.
 */
public final class ReskinTable {
    private static final Logger log = Global.getLogger(ReskinTable.class);
    public static final String PATH = "data/config/convergence/reskins.csv";

    public static final class Reskin {
        public final String hullId;
        public final String baseHullId;
        public final String factionId;
        public final String modId;

        Reskin(String hullId, String baseHullId, String factionId, String modId) {
            this.hullId = hullId;
            this.baseHullId = baseHullId;
            this.factionId = factionId;
            this.modId = modId;
        }
    }

    private static final List<Reskin> active = new ArrayList<>();

    private ReskinTable() {}

    /** Call after StageHullTable.load(). */
    public static void load() throws Exception {
        active.clear();
        JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod("reskin_hull_id", PATH, ConvIds.MOD_ID);
        int skipped = 0;
        for (int i = 0; i < rows.length(); i++) {
            JSONObject r = rows.getJSONObject(i);
            String id = r.optString("reskin_hull_id", "").trim();
            String base = r.optString("base_hull_id", "").trim();
            if (id.isEmpty() || base.isEmpty()) continue;
            if (!hullExists(id)) {
                skipped++;  // its mod isn't installed
                continue;
            }
            if (!StageHullTable.registerAlias(id, base)) continue;
            active.add(new Reskin(id, base, r.optString("faction_id", "").trim(), r.optString("mod_id", "").trim()));
        }
        log.info("Convergence: " + active.size() + " reskin(s) from other mods eligible, " + skipped + " not installed");
    }

    private static boolean hullExists(String id) {
        try {
            return Global.getSettings().getHullSpec(id) != null;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public static List<Reskin> active() {
        return Collections.unmodifiableList(active);
    }
}
